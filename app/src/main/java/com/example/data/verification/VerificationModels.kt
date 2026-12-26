package com.example.data.verification

/**
 * Verification status for religious content.
 *
 * This represents the PROJECT's review state, NOT the source-reported authenticity grade.
 * Source-reported grades (e.g., "Sahih") are stored in the `authenticity` field.
 *
 * NONE of these statuses constitute a religious judgment, fatwa, or scholarly certification.
 * They are workflow states that track the project's review process.
 */
enum class VerificationStatus(val value: String) {
    NOT_VERIFIED("NOT_VERIFIED"),
    PENDING_REVIEW("PENDING_REVIEW"),
    VERIFIED("VERIFIED"),
    DISPUTED("DISPUTED"),
    REJECTED("REJECTED"),
    DEFERRED("DEFERRED");

    companion object {
        fun fromString(value: String): VerificationStatus =
            entries.find { it.value == value } ?: NOT_VERIFIED
    }
}

/**
 * Verification dimension codes.
 */
enum class VerificationDimension(val code: String) {
    ARABIC_TEXT("arabic_text"),
    TRANSLATION("translation"),
    SOURCE_REF("source_ref"),
    GRADE_ACCURACY("grade_accuracy"),
    CORRESPONDENCE("correspondence"),
    INTERPRETATION("interpretation");

    companion object {
        fun fromCode(code: String): VerificationDimension? =
            entries.find { it.code == code }
    }
}

/**
 * Dimension-level verification state.
 */
enum class DimensionState(val value: String) {
    NOT_APPLICABLE("NOT_APPLICABLE"),
    NOT_REVIEWED("NOT_REVIEWED"),
    VERIFIED("VERIFIED"),
    FAILED("FAILED"),
    DISPUTED("DISPUTED");

    companion object {
        fun fromString(value: String): DimensionState =
            entries.find { it.value == value } ?: NOT_REVIEWED
    }
}

/**
 * Content identity with revision tracking.
 *
 * A content item is identified by (contentType, contentId).
 * A specific revision is identified by (contentType, contentId, contentRevision, contentHash).
 */
data class ContentIdentity(
    val contentType: String,
    val contentId: String,
    val contentRevision: Int = 1,
    val contentHash: String = ""
) {
    fun compositeKey(): String = "$contentType:$contentId"

    fun revisionKey(): String = "$contentType:$contentId:$contentRevision:$contentHash"

    fun isValid(): Boolean = contentType.isNotBlank() && contentId.isNotBlank()
}

/**
 * Verification scope: dimension-level states for a content item.
 *
 * Stored as a comma-separated "dimension:state" string (e.g., "arabic_text:VERIFIED,translation:NOT_REVIEWED").
 * Null means no review has started.
 */
data class VerificationScope(
    val dimensions: Map<VerificationDimension, DimensionState>
) {
    fun toScopeString(): String =
        dimensions.entries.joinToString(",") { "${it.key.code}:${it.value.value}" }

    fun isFullyVerified(applicableDimensions: Set<VerificationDimension>): Boolean =
        applicableDimensions.all { dim ->
            dimensions[dim] == DimensionState.VERIFIED
        } && applicableDimensions.none { dim ->
            dimensions[dim] == DimensionState.FAILED || dimensions[dim] == DimensionState.DISPUTED
        }

    fun hasPartialProgress(): Boolean =
        dimensions.values.any { it == DimensionState.VERIFIED }

    companion object {
        fun fromScopeString(scope: String?): VerificationScope? {
            if (scope.isNullOrBlank()) return null
            val map = mutableMapOf<VerificationDimension, DimensionState>()
            for (part in scope.split(",")) {
                val tokens = part.trim().split(":")
                if (tokens.size != 2) return null // malformed
                val dim = VerificationDimension.fromCode(tokens[0].trim()) ?: return null // unknown dimension
                val state = DimensionState.fromString(tokens[1].trim())
                map[dim] = state
            }
            return VerificationScope(map)
        }

        fun empty(): VerificationScope = VerificationScope(emptyMap())
    }
}

/**
 * Verification decision (current state).
 */
data class VerificationDecision(
    val contentIdentity: ContentIdentity,
    val verificationStatus: VerificationStatus = VerificationStatus.NOT_VERIFIED,
    val verificationScope: VerificationScope? = null,
    val authenticityTechnicalOrigin: String? = null,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun isValid(): Boolean = contentIdentity.isValid()
}

/**
 * Verification event (append-only history record).
 */
data class VerificationEvent(
    val eventId: String,
    val contentIdentity: ContentIdentity,
    val fromStatus: VerificationStatus,
    val toStatus: VerificationStatus,
    val timestamp: Long,
    val reviewerRole: String,
    val verificationScope: VerificationScope?,
    val evidenceRefs: List<String>?,
    val reason: String?,
    val transitionId: String,
    val isHumanGenerated: Boolean,
    val supersedesEventId: String?
) {
    fun isValid(): Boolean =
        eventId.isNotBlank() && contentIdentity.isValid() && transitionId.isNotBlank()
}