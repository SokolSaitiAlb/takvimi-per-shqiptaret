package com.example.data.verification

/**
 * Deterministic transition evaluator for verification status changes.
 *
 * This is the SINGLE source of truth for transition logic.
 * No transition logic should be duplicated in repositories, ViewModels, or UI.
 */
object VerificationTransitionEvaluator {

    /**
     * Result of a transition evaluation.
     */
    data class TransitionResult(
        val allowed: Boolean,
        val classification: String, // PERMITTED, PROHIBITED, CONDITIONAL, NO_OP
        val reason: String,
        val requiredEvidence: List<String> = emptyList(),
        val requiredActor: String = "",
        val requiresNewReviewCycle: Boolean = false
    )

    /**
     * Evaluate whether a transition from [fromStatus] to [toStatus] is allowed.
     *
     * @param fromStatus Current verification status
     * @param toStatus Requested new status
     * @param scope Current verification scope (dimension-level states)
     * @param applicableDimensions Set of applicable mandatory dimensions for this content type
     * @param hasQualifiedReviewer Whether a qualified reviewer is assigned
     * @param hasEvidence Whether required evidence is present
     * @param reason Optional reason (required for some transitions)
     * @param isHumanGenerated Whether the transition is initiated by a human
     * @return TransitionResult with classification and requirements
     */
    fun evaluate(
        fromStatus: VerificationStatus,
        toStatus: VerificationStatus,
        scope: VerificationScope?,
        applicableDimensions: Set<VerificationDimension>,
        hasQualifiedReviewer: Boolean = false,
        hasEvidence: Boolean = false,
        reason: String? = null,
        isHumanGenerated: Boolean = true
    ): TransitionResult {
        // NO_OP: same state
        if (fromStatus == toStatus) {
            return TransitionResult(
                allowed = true,
                classification = "NO_OP",
                reason = "Source and target are the same state. No change occurs."
            )
        }

        return when (fromStatus) {
            VerificationStatus.NOT_VERIFIED -> evaluateFromNotVerified(toStatus, scope, applicableDimensions, hasQualifiedReviewer, hasEvidence, reason, isHumanGenerated)
            VerificationStatus.PENDING_REVIEW -> evaluateFromPendingReview(toStatus, scope, applicableDimensions, hasQualifiedReviewer, hasEvidence, reason, isHumanGenerated)
            VerificationStatus.VERIFIED -> evaluateFromVerified(toStatus, scope, applicableDimensions, hasQualifiedReviewer, hasEvidence, reason, isHumanGenerated)
            VerificationStatus.DISPUTED -> evaluateFromDisputed(toStatus, scope, applicableDimensions, hasQualifiedReviewer, hasEvidence, reason, isHumanGenerated)
            VerificationStatus.REJECTED -> evaluateFromRejected(toStatus, scope, applicableDimensions, hasQualifiedReviewer, hasEvidence, reason, isHumanGenerated)
            VerificationStatus.DEFERRED -> evaluateFromDeferred(toStatus, scope, applicableDimensions, hasQualifiedReviewer, hasEvidence, reason, isHumanGenerated)
        }
    }

    private fun evaluateFromNotVerified(
        toStatus: VerificationStatus,
        scope: VerificationScope?,
        applicableDimensions: Set<VerificationDimension>,
        hasQualifiedReviewer: Boolean,
        hasEvidence: Boolean,
        reason: String?,
        isHumanGenerated: Boolean
    ): TransitionResult {
        return when (toStatus) {
            VerificationStatus.PENDING_REVIEW -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Review formally started. Reviewer assignment and scope required.",
                requiredEvidence = listOf("reviewer_assignment", "review_scope", "assignment_date"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = true
            )
            VerificationStatus.DEFERRED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Review deliberately postponed. Deferral reason and target date required.",
                requiredEvidence = listOf("deferral_reason", "target_date", "deferrer_id"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            VerificationStatus.VERIFIED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot verify without formal review. Must go through PENDING_REVIEW first.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.DISPUTED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot dispute unreviewed content.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.REJECTED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot reject unreviewed content.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            else -> TransitionResult(allowed = false, classification = "PROHIBITED", reason = "Invalid transition")
        }
    }

    private fun evaluateFromPendingReview(
        toStatus: VerificationStatus,
        scope: VerificationScope?,
        applicableDimensions: Set<VerificationDimension>,
        hasQualifiedReviewer: Boolean,
        hasEvidence: Boolean,
        reason: String?,
        isHumanGenerated: Boolean
    ): TransitionResult {
        return when (toStatus) {
            VerificationStatus.NOT_VERIFIED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Review cancelled. Unassignment reason required.",
                requiredEvidence = listOf("unassignment_reason"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            VerificationStatus.VERIFIED -> {
                val allVerified = scope != null && applicableDimensions.all { dim ->
                    scope.dimensions[dim] == DimensionState.VERIFIED
                } && applicableDimensions.none { dim ->
                    scope.dimensions[dim] == DimensionState.FAILED || scope.dimensions[dim] == DimensionState.DISPUTED
                }
                if (allVerified && hasQualifiedReviewer && hasEvidence) {
                    TransitionResult(
                        allowed = true,
                        classification = "CONDITIONAL",
                        reason = "All applicable mandatory dimensions verified with evidence. Reviewer explicitly sets status.",
                        requiredEvidence = listOf("reviewer_id", "review_date", "evidence_reference", "verification_scope"),
                        requiredActor = "qualified reviewer",
                        requiresNewReviewCycle = false
                    )
                } else {
                    TransitionResult(
                        allowed = false,
                        classification = "CONDITIONAL",
                        reason = "Not all applicable mandatory dimensions are VERIFIED, or missing reviewer/evidence.",
                        requiredEvidence = listOf("reviewer_id", "review_date", "evidence_reference", "verification_scope"),
                        requiredActor = "qualified reviewer",
                        requiresNewReviewCycle = false
                    )
                }
            }
            VerificationStatus.DISPUTED -> TransitionResult(
                allowed = true,
                classification = "CONDITIONAL",
                reason = "Documented disagreement or conflicting evidence exists.",
                requiredEvidence = listOf("dispute_description", "conflicting_evidence_references", "dispute_date"),
                requiredActor = "qualified reviewer",
                requiresNewReviewCycle = false
            )
            VerificationStatus.REJECTED -> TransitionResult(
                allowed = true,
                classification = "CONDITIONAL",
                reason = "Review completed and verification claim failed criteria.",
                requiredEvidence = listOf("reviewer_id", "review_date", "rejection_reason", "failed_dimensions"),
                requiredActor = "qualified reviewer",
                requiresNewReviewCycle = false
            )
            VerificationStatus.DEFERRED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Review deliberately postponed. Deferral reason and target date required.",
                requiredEvidence = listOf("deferral_reason", "target_date", "deferrer_id"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            else -> TransitionResult(allowed = false, classification = "PROHIBITED", reason = "Invalid transition")
        }
    }

    private fun evaluateFromVerified(
        toStatus: VerificationStatus,
        scope: VerificationScope?,
        applicableDimensions: Set<VerificationDimension>,
        hasQualifiedReviewer: Boolean,
        hasEvidence: Boolean,
        reason: String?,
        isHumanGenerated: Boolean
    ): TransitionResult {
        return when (toStatus) {
            VerificationStatus.NOT_VERIFIED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot silently revert verification. Must go through DISPUTED first.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.PENDING_REVIEW -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot re-enter review without first disputing.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.DISPUTED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "New contradictory evidence exists. Previous verification preserved in history.",
                requiredEvidence = listOf("dispute_description", "new_evidence_references", "dispute_date"),
                requiredActor = "qualified reviewer or owner",
                requiresNewReviewCycle = false
            )
            VerificationStatus.REJECTED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot reject without first disputing.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.DEFERRED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Review postponed. Deferral reason and target date required.",
                requiredEvidence = listOf("deferral_reason", "target_date", "deferrer_id"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            else -> TransitionResult(allowed = false, classification = "PROHIBITED", reason = "Invalid transition")
        }
    }

    private fun evaluateFromDisputed(
        toStatus: VerificationStatus,
        scope: VerificationScope?,
        applicableDimensions: Set<VerificationDimension>,
        hasQualifiedReviewer: Boolean,
        hasEvidence: Boolean,
        reason: String?,
        isHumanGenerated: Boolean
    ): TransitionResult {
        return when (toStatus) {
            VerificationStatus.NOT_VERIFIED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Dispute resolved as not verified. Resolution reason required.",
                requiredEvidence = listOf("resolution_reason"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            VerificationStatus.PENDING_REVIEW -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Dispute leads to re-review. Re-assignment reason required.",
                requiredEvidence = listOf("reassignment_reason"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = true
            )
            VerificationStatus.VERIFIED -> {
                val allVerified = scope != null && applicableDimensions.all { dim ->
                    scope.dimensions[dim] == DimensionState.VERIFIED
                }
                if (allVerified && hasQualifiedReviewer && hasEvidence) {
                    TransitionResult(
                        allowed = true,
                        classification = "CONDITIONAL",
                        reason = "Dispute resolved in favor. Resolution evidence required.",
                        requiredEvidence = listOf("resolution_evidence", "reviewer_id", "review_date"),
                        requiredActor = "qualified reviewer",
                        requiresNewReviewCycle = false
                    )
                } else {
                    TransitionResult(
                        allowed = false,
                        classification = "CONDITIONAL",
                        reason = "Not all applicable mandatory dimensions are VERIFIED, or missing reviewer/evidence.",
                        requiredEvidence = listOf("resolution_evidence", "reviewer_id", "review_date"),
                        requiredActor = "qualified reviewer",
                        requiresNewReviewCycle = false
                    )
                }
            }
            VerificationStatus.REJECTED -> TransitionResult(
                allowed = true,
                classification = "CONDITIONAL",
                reason = "Dispute resolved against. Resolution evidence and rejection reason required.",
                requiredEvidence = listOf("resolution_evidence", "rejection_reason"),
                requiredActor = "qualified reviewer",
                requiresNewReviewCycle = false
            )
            VerificationStatus.DEFERRED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Review postponed. Deferral reason and target date required.",
                requiredEvidence = listOf("deferral_reason", "target_date", "deferrer_id"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            else -> TransitionResult(allowed = false, classification = "PROHIBITED", reason = "Invalid transition")
        }
    }

    private fun evaluateFromRejected(
        toStatus: VerificationStatus,
        scope: VerificationScope?,
        applicableDimensions: Set<VerificationDimension>,
        hasQualifiedReviewer: Boolean,
        hasEvidence: Boolean,
        reason: String?,
        isHumanGenerated: Boolean
    ): TransitionResult {
        return when (toStatus) {
            VerificationStatus.NOT_VERIFIED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Reset. Reset reason required.",
                requiredEvidence = listOf("reset_reason"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            VerificationStatus.PENDING_REVIEW -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Re-review started. Re-assignment reason and new evidence (if any) required.",
                requiredEvidence = listOf("reassignment_reason", "new_evidence"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = true
            )
            VerificationStatus.VERIFIED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot verify without formal review. Must go through PENDING_REVIEW first.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.DISPUTED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot dispute rejected content. Must re-enter review first.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.DEFERRED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Review postponed. Deferral reason and target date required.",
                requiredEvidence = listOf("deferral_reason", "target_date", "deferrer_id"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            else -> TransitionResult(allowed = false, classification = "PROHIBITED", reason = "Invalid transition")
        }
    }

    private fun evaluateFromDeferred(
        toStatus: VerificationStatus,
        scope: VerificationScope?,
        applicableDimensions: Set<VerificationDimension>,
        hasQualifiedReviewer: Boolean,
        hasEvidence: Boolean,
        reason: String?,
        isHumanGenerated: Boolean
    ): TransitionResult {
        return when (toStatus) {
            VerificationStatus.NOT_VERIFIED -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Deferral cancelled. Cancellation reason required.",
                requiredEvidence = listOf("cancellation_reason"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = false
            )
            VerificationStatus.PENDING_REVIEW -> TransitionResult(
                allowed = true,
                classification = "PERMITTED",
                reason = "Review started. Start reason required.",
                requiredEvidence = listOf("start_reason"),
                requiredActor = "owner or admin",
                requiresNewReviewCycle = true
            )
            VerificationStatus.VERIFIED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot verify without formal review. Must go through PENDING_REVIEW first.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.DISPUTED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot dispute deferred content. Must re-enter review first.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            VerificationStatus.REJECTED -> TransitionResult(
                allowed = false,
                classification = "PROHIBITED",
                reason = "Cannot reject deferred content. Must re-enter review first.",
                requiredEvidence = emptyList(),
                requiredActor = "",
                requiresNewReviewCycle = false
            )
            else -> TransitionResult(allowed = false, classification = "PROHIBITED", reason = "Invalid transition")
        }
    }
}