package com.example.data.timezone

import android.content.Context
import java.io.ByteArrayOutputStream
import java.time.ZoneId
import java.util.zip.Inflater

/**
 * Offline coordinate-to-IANA timezone resolver backed by the bundled timezone
 * boundary polygons in `assets/timezone/timezone_boundaries.tzbin`.
 *
 * The asset is generated offline from the timezone-boundary-builder release 2026f
 * (ODbL-1.0, see the bundled NOTICE.txt) and decoded here without any third-party
 * geometry library.
 *
 * The asset is read once, lazily, and the decoded zone index is cached for the
 * lifetime of the process. A lookup first rejects zones by bounding box and then
 * runs a point-in-polygon test only on the remaining candidates.
 *
 * Resolution never falls back to a country code: an unresolvable position returns
 * `null` so the caller keeps its existing, canonical fallback.
 */
class BundledTimezoneResolver(
    context: Context,
    private val assetPath: String = DEFAULT_ASSET_PATH
) : TimezoneResolver {

    companion object {
        const val DEFAULT_ASSET_PATH = "timezone/timezone_boundaries.tzbin"

        /**
         * The decoded asset is process wide: it is read once and shared by every
         * resolver instance, so the ~1 MB boundary data is never loaded twice.
         */
        @Volatile
        private var sharedIndex: ZoneIndex? = null

        @Volatile
        private var sharedIndexPath: String? = null
    }

    private val appContext = context.applicationContext

    override fun resolve(latitude: Double, longitude: Double): ZoneId? {
        if (!isValidLatitude(latitude) || !isValidLongitude(longitude)) return null

        // +180° and -180° are the same meridian. The source polygons are split at the
        // antimeridian, so the eastern end is normalized to the western representation
        // to keep the result independent of which representation the caller used.
        val normalizedLongitude = if (longitude == 180.0) -180.0 else longitude

        val zoneIndex = zoneIndex()
        val zone = zoneIndex.findZone(latitude, normalizedLongitude) ?: return null
        return runCatching { ZoneId.of(zone) }.getOrNull()
    }

    private fun zoneIndex(): ZoneIndex {
        val cached = sharedIndex
        if (cached != null && sharedIndexPath == assetPath) return cached
        return synchronized(this) {
            val current = sharedIndex
            if (current != null && sharedIndexPath == assetPath) {
                current
            } else {
                loadIndex().also {
                    sharedIndex = it
                    sharedIndexPath = assetPath
                }
            }
        }
    }

    private fun loadIndex(): ZoneIndex {
        val bytes = appContext.assets.open(assetPath).use { input ->
            inflateIfNeeded(input.readBytes())
        }
        return ZoneIndex.parse(bytes)
    }

    /**
     * The generator writes the raw asset, which the platform stores uncompressed in
     * the APK assets. A gzip-wrapped payload is accepted as well so the asset can be
     * shipped compressed when the size budget requires it.
     */
    private fun inflateIfNeeded(bytes: ByteArray): ByteArray {
        if (bytes.size > 2 && bytes[0] == 0x1F.toByte() && bytes[1] == 0x8B.toByte()) {
            val inflater = Inflater()
            try {
                inflater.setInput(bytes)
                val output = ByteArrayOutputStream(bytes.size * 2)
                val buffer = ByteArray(64 * 1024)
                while (!inflater.finished()) {
                    val produced = inflater.inflate(buffer)
                    if (produced == 0 && inflater.needsInput()) break
                    output.write(buffer, 0, produced)
                }
                return output.toByteArray()
            } finally {
                inflater.end()
            }
        }
        return bytes
    }
}

internal fun isValidLatitude(latitude: Double): Boolean =
    !latitude.isNaN() && !latitude.isInfinite() && latitude in -90.0..90.0

internal fun isValidLongitude(longitude: Double): Boolean =
    !longitude.isNaN() && !longitude.isInfinite() && longitude in -180.0..180.0
