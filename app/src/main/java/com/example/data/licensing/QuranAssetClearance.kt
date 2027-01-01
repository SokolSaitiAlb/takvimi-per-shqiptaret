package com.example.data.licensing

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

data class QuranAssetAttribution(
    val required: String = "UNKNOWN",
    val verified: Boolean = false,
    val texts: List<String> = emptyList(),
    val evidenceRef: String? = null
)

data class QuranAssetRecord(
    val resourceId: String,
    val groupId: String,
    val category: String,
    val assetPath: String,
    val quarantinePath: String,
    val sha256: String,
    val sizeBytes: Long,
    val provenanceStatus: String,
    val clearanceStatus: String,
    val distributionDecision: String,
    val rightsHolder: String,
    val rightsHolderVerification: String,
    val sourceProvider: String,
    val evidenceRefs: List<String>,
    val conditions: List<String>,
    val attribution: QuranAssetAttribution
) {
    /**
     * A resource is distributable only when every gate is explicitly satisfied.
     * Unknown, missing, or HOLD/NOT_CLEARED records fail closed.
     */
    val isExplicitlyCleared: Boolean
        get() = clearanceStatus == CLEARED_STATUS &&
            distributionDecision == ALLOWED_DECISION &&
            sha256.matches(SHA256_REGEX) &&
            sizeBytes > 0L &&
            evidenceRefs.any { it.isNotBlank() } &&
            rightsHolder.isNotBlank() &&
            !rightsHolder.equals("UNKNOWN", ignoreCase = true) &&
            !provenanceStatus.equals("UNRESOLVED", ignoreCase = true) &&
            !provenanceStatus.startsWith("UNRESOLVED_", ignoreCase = true)

    companion object {
        const val CLEARED_STATUS = "CLEARED"
        const val ALLOWED_DECISION = "ALLOWED_IN_PACKAGE"
        private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")
    }
}

/**
 * Fail-closed resource-level clearance gate for packaged Quran/QUL assets.
 *
 * The registry is packaged at [REGISTRY_ASSET_PATH]. A missing, unreadable, malformed, or
 * non-FAIL_CLOSED registry denies every Quran asset. Even when the registry is valid, an
 * asset is readable/distributable only if its record explicitly carries CLEARED status
 * and ALLOWED_IN_PACKAGE decision plus verifiable provenance/size/hash.
 */
class QuranAssetClearanceRegistry private constructor(
    private val records: Map<String, QuranAssetRecord>,
    val loadError: String?,
    private val validRegistry: Boolean
) {
    fun allRecords(): List<QuranAssetRecord> = records.values.toList()

    fun recordFor(assetPath: String?): QuranAssetRecord? {
        val normalized = normalizePath(assetPath) ?: return null
        return records[normalized]
    }

    fun isDistributable(assetPath: String?): Boolean {
        if (!validRegistry) return false
        val record = recordFor(assetPath) ?: return false
        return record.isExplicitlyCleared
    }

    /**
     * Reads an asset only when it is explicitly cleared AND its packaged bytes match the
     * registry size and SHA-256. Returns null on any failure (fail closed).
     */
    fun readAllowedBytes(context: Context, assetPath: String): ByteArray? {
        val normalized = normalizePath(assetPath) ?: return null
        val record = records[normalized] ?: return null
        if (!validRegistry || !record.isExplicitlyCleared) return null
        return try {
            val bytes = context.assets.open(normalized).use { it.readBytes() }
            if (bytes.size.toLong() != record.sizeBytes) return null
            if (!sha256Hex(bytes).equals(record.sha256, ignoreCase = true)) return null
            bytes
        } catch (_: Exception) {
            null
        }
    }

    fun readAllowedText(context: Context, assetPath: String): String? {
        return readAllowedBytes(context, assetPath)?.toString(Charsets.UTF_8)
    }

    fun blockedReason(assetPath: String?): String {
        if (!validRegistry) {
            return loadError ?: "Quran asset clearance registry unavailable; failing closed."
        }
        val record = recordFor(assetPath)
        return when {
            record == null -> "Asset is not present in the clearance registry; failing closed."
            record.isExplicitlyCleared -> "Asset cleared for distribution."
            else -> "Asset ${record.resourceId} is ${record.clearanceStatus} " +
                "(${record.distributionDecision}); blocked from distribution."
        }
    }

    fun hasClearedAssets(): Boolean {
        if (!validRegistry) return false
        return records.values.any { it.isExplicitlyCleared }
    }

    companion object {
        const val REGISTRY_ASSET_PATH = "licensing/quran_resource_clearance_registry.json"
        const val SCHEMA_VERSION = 1
        const val REQUIRED_POLICY = "FAIL_CLOSED"

        fun load(context: Context): QuranAssetClearanceRegistry {
            return try {
                val text = context.assets.open(REGISTRY_ASSET_PATH)
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                parse(text)
            } catch (t: Throwable) {
                invalid("Missing or unreadable clearance registry: ${t.javaClass.simpleName}")
            }
        }

        fun parse(jsonText: String?): QuranAssetClearanceRegistry {
            if (jsonText.isNullOrBlank()) return invalid("Empty clearance registry")
            return try {
                val root = JSONObject(jsonText)
                if (root.optInt("schemaVersion", -1) != SCHEMA_VERSION) {
                    return invalid("Unsupported clearance registry schemaVersion")
                }
                if (root.optString("policy", "") != REQUIRED_POLICY) {
                    return invalid("Clearance registry policy must be $REQUIRED_POLICY")
                }
                val array = root.optJSONArray("resources")
                    ?: return invalid("Missing resources array in clearance registry")
                val map = LinkedHashMap<String, QuranAssetRecord>()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i)
                        ?: return invalid("Malformed resource entry at index $i")
                    val assetPath = normalizePath(obj.optString("assetPath", ""))
                        ?: return invalid("Missing assetPath at index $i")
                    if (map.containsKey(assetPath)) {
                        return invalid("Duplicate assetPath in clearance registry: $assetPath")
                    }
                    val sha256 = obj.optString("sha256", "").trim()
                    if (!sha256.matches(Regex("^[0-9a-fA-F]{64}$"))) {
                        return invalid("Invalid sha256 for $assetPath")
                    }
                    val sizeBytes = obj.optLong("sizeBytes", -1L)
                    if (sizeBytes <= 0L) {
                        return invalid("Invalid sizeBytes for $assetPath")
                    }
                    val attributionObj = obj.optJSONObject("attribution")
                    val attribution = QuranAssetAttribution(
                        required = attributionObj?.optString("required", "UNKNOWN") ?: "UNKNOWN",
                        verified = attributionObj?.optBoolean("verified", false) ?: false,
                        texts = readStringList(attributionObj?.optJSONArray("texts")),
                        evidenceRef = attributionObj?.optString("evidenceRef", "")
                            ?.takeIf { it.isNotBlank() && it != "null" }
                    )
                    val record = QuranAssetRecord(
                        resourceId = obj.optString("resourceId", "").trim(),
                        groupId = obj.optString("groupId", "").trim(),
                        category = obj.optString("category", "").trim(),
                        assetPath = assetPath,
                        quarantinePath = obj.optString("quarantinePath", "").trim(),
                        sha256 = sha256,
                        sizeBytes = sizeBytes,
                        provenanceStatus = obj.optString("provenanceStatus", "").trim(),
                        clearanceStatus = obj.optString("clearanceStatus", "").trim(),
                        distributionDecision = obj.optString("distributionDecision", "").trim(),
                        rightsHolder = obj.optString("rightsHolder", "").trim(),
                        rightsHolderVerification = obj.optString("rightsHolderVerification", "").trim(),
                        sourceProvider = obj.optString("sourceProvider", "").trim(),
                        evidenceRefs = readStringList(obj.optJSONArray("evidenceRefs")),
                        conditions = readStringList(obj.optJSONArray("conditions")),
                        attribution = attribution
                    )
                    if (record.resourceId.isBlank() ||
                        record.groupId.isBlank() ||
                        record.clearanceStatus.isBlank() ||
                        record.distributionDecision.isBlank() ||
                        record.provenanceStatus.isBlank()
                    ) {
                        return invalid("Incomplete clearance record for $assetPath")
                    }
                    map[assetPath] = record
                }
                QuranAssetClearanceRegistry(map, null, true)
            } catch (t: Throwable) {
                invalid("Malformed clearance registry: ${t.message ?: t.javaClass.simpleName}")
            }
        }

        private fun invalid(reason: String): QuranAssetClearanceRegistry {
            return QuranAssetClearanceRegistry(emptyMap(), reason, false)
        }

        private fun normalizePath(path: String?): String? {
            return path
                ?.replace('\\', '/')
                ?.trim()
                ?.trimStart('/')
                ?.takeIf { it.isNotBlank() }
        }

        private fun readStringList(array: JSONArray?): List<String> {
            if (array == null) return emptyList()
            val result = ArrayList<String>(array.length())
            for (i in 0 until array.length()) {
                val value = array.optString(i, "").trim()
                if (value.isNotEmpty()) result.add(value)
            }
            return result
        }

        internal fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            val out = StringBuilder(digest.size * 2)
            for (b in digest) {
                val v = b.toInt() and 0xFF
                if (v < 0x10) out.append('0')
                out.append(Integer.toHexString(v))
            }
            return out.toString()
        }
    }
}

object QuranContentPolicy {
    const val UNAVAILABLE_MESSAGE =
        "Përmbajtja e Kuranit nuk është e disponueshme: licenca e burimeve të Kuranit " +
            "nuk është konfirmuar (NOT CLEARED)."
    const val TAFSIR_UNAVAILABLE_MESSAGE =
        "Tafsir nuk është i disponueshëm: licenca e burimit nuk është konfirmuar (NOT CLEARED)."
}
