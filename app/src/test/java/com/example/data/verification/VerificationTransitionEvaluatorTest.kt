package com.example.data.verification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerificationTransitionEvaluatorTest {

    private val emptyScope = VerificationScope(emptyMap())
    private val allDims = setOf(
        VerificationDimension.ARABIC_TEXT,
        VerificationDimension.TRANSLATION,
        VerificationDimension.SOURCE_REF,
        VerificationDimension.GRADE_ACCURACY,
        VerificationDimension.CORRESPONDENCE
    )
    private val fullVerifiedScope = VerificationScope(
        VerificationDimension.entries.associateWith { DimensionState.VERIFIED }
    )

    // T01: NOT_VERIFIED -> NOT_VERIFIED (NO_OP)
    @Test
    fun t01_notVerifiedToNotVerified_isNoOp() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.NOT_VERIFIED, VerificationStatus.NOT_VERIFIED,
            null, allDims
        )
        assertEquals("NO_OP", result.classification)
        assertTrue(result.allowed)
    }

    // T02: NOT_VERIFIED -> PENDING_REVIEW (PERMITTED)
    @Test
    fun t02_notVerifiedToPendingReview_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.NOT_VERIFIED, VerificationStatus.PENDING_REVIEW,
            null, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T03: NOT_VERIFIED -> VERIFIED (PROHIBITED)
    @Test
    fun t03_notVerifiedToVerified_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.NOT_VERIFIED, VerificationStatus.VERIFIED,
            null, allDims, hasQualifiedReviewer = true, hasEvidence = true
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T04: NOT_VERIFIED -> DISPUTED (PROHIBITED)
    @Test
    fun t04_notVerifiedToDisputed_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.NOT_VERIFIED, VerificationStatus.DISPUTED,
            null, allDims
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T05: NOT_VERIFIED -> REJECTED (PROHIBITED)
    @Test
    fun t05_notVerifiedToRejected_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.NOT_VERIFIED, VerificationStatus.REJECTED,
            null, allDims
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T06: NOT_VERIFIED -> DEFERRED (PERMITTED)
    @Test
    fun t06_notVerifiedToDeferred_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.NOT_VERIFIED, VerificationStatus.DEFERRED,
            null, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T07: PENDING_REVIEW -> NOT_VERIFIED (PERMITTED)
    @Test
    fun t07_pendingReviewToNotVerified_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.NOT_VERIFIED,
            emptyScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T08: PENDING_REVIEW -> PENDING_REVIEW (NO_OP)
    @Test
    fun t08_pendingReviewToPendingReview_isNoOp() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.PENDING_REVIEW,
            emptyScope, allDims
        )
        assertEquals("NO_OP", result.classification)
        assertTrue(result.allowed)
    }

    // T09: PENDING_REVIEW -> VERIFIED (CONDITIONAL, all verified)
    @Test
    fun t09_pendingReviewToVerified_allVerified_isConditional() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED,
            fullVerifiedScope, allDims, hasQualifiedReviewer = true, hasEvidence = true
        )
        assertEquals("CONDITIONAL", result.classification)
        assertTrue(result.allowed)
    }

    // T09b: PENDING_REVIEW -> VERIFIED (CONDITIONAL, not all verified)
    @Test
    fun t09b_pendingReviewToVerified_notAllVerified_isConditionalNotAllowed() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED,
            emptyScope, allDims, hasQualifiedReviewer = true, hasEvidence = true
        )
        assertEquals("CONDITIONAL", result.classification)
        assertFalse(result.allowed)
    }

    // T10: PENDING_REVIEW -> DISPUTED (CONDITIONAL)
    @Test
    fun t10_pendingReviewToDisputed_isConditional() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.DISPUTED,
            emptyScope, allDims
        )
        assertEquals("CONDITIONAL", result.classification)
    }

    // T11: PENDING_REVIEW -> REJECTED (CONDITIONAL)
    @Test
    fun t11_pendingReviewToRejected_isConditional() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.REJECTED,
            emptyScope, allDims
        )
        assertEquals("CONDITIONAL", result.classification)
    }

    // T12: PENDING_REVIEW -> DEFERRED (PERMITTED)
    @Test
    fun t12_pendingReviewToDeferred_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.DEFERRED,
            emptyScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T13: VERIFIED -> NOT_VERIFIED (PROHIBITED)
    @Test
    fun t13_verifiedToNotVerified_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.VERIFIED, VerificationStatus.NOT_VERIFIED,
            fullVerifiedScope, allDims
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T14: VERIFIED -> PENDING_REVIEW (PROHIBITED)
    @Test
    fun t14_verifiedToPendingReview_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.VERIFIED, VerificationStatus.PENDING_REVIEW,
            fullVerifiedScope, allDims
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T15: VERIFIED -> VERIFIED (NO_OP)
    @Test
    fun t15_verifiedToVerified_isNoOp() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.VERIFIED, VerificationStatus.VERIFIED,
            fullVerifiedScope, allDims
        )
        assertEquals("NO_OP", result.classification)
        assertTrue(result.allowed)
    }

    // T16: VERIFIED -> DISPUTED (PERMITTED)
    @Test
    fun t16_verifiedToDisputed_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.VERIFIED, VerificationStatus.DISPUTED,
            fullVerifiedScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T17: VERIFIED -> REJECTED (PROHIBITED)
    @Test
    fun t17_verifiedToRejected_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.VERIFIED, VerificationStatus.REJECTED,
            fullVerifiedScope, allDims
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T18: VERIFIED -> DEFERRED (PERMITTED)
    @Test
    fun t18_verifiedToDeferred_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.VERIFIED, VerificationStatus.DEFERRED,
            fullVerifiedScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T19: DISPUTED -> NOT_VERIFIED (PERMITTED)
    @Test
    fun t19_disputedToNotVerified_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DISPUTED, VerificationStatus.NOT_VERIFIED,
            fullVerifiedScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T20: DISPUTED -> PENDING_REVIEW (PERMITTED)
    @Test
    fun t20_disputedToPendingReview_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DISPUTED, VerificationStatus.PENDING_REVIEW,
            fullVerifiedScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T21: DISPUTED -> VERIFIED (CONDITIONAL)
    @Test
    fun t21_disputedToVerified_isConditional() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DISPUTED, VerificationStatus.VERIFIED,
            fullVerifiedScope, allDims, hasQualifiedReviewer = true, hasEvidence = true
        )
        assertEquals("CONDITIONAL", result.classification)
    }

    // T22: DISPUTED -> DISPUTED (NO_OP)
    @Test
    fun t22_disputedToDisputed_isNoOp() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DISPUTED, VerificationStatus.DISPUTED,
            fullVerifiedScope, allDims
        )
        assertEquals("NO_OP", result.classification)
        assertTrue(result.allowed)
    }

    // T23: DISPUTED -> REJECTED (CONDITIONAL) — CORRECTED from PERMITTED
    @Test
    fun t23_disputedToRejected_isConditional() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DISPUTED, VerificationStatus.REJECTED,
            fullVerifiedScope, allDims
        )
        assertEquals("CONDITIONAL", result.classification)
    }

    // T24: DISPUTED -> DEFERRED (PERMITTED)
    @Test
    fun t24_disputedToDeferred_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DISPUTED, VerificationStatus.DEFERRED,
            fullVerifiedScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T25: REJECTED -> NOT_VERIFIED (PERMITTED)
    @Test
    fun t25_rejectedToNotVerified_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.REJECTED, VerificationStatus.NOT_VERIFIED,
            emptyScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T26: REJECTED -> PENDING_REVIEW (PERMITTED)
    @Test
    fun t26_rejectedToPendingReview_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.REJECTED, VerificationStatus.PENDING_REVIEW,
            emptyScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T27: REJECTED -> VERIFIED (PROHIBITED)
    @Test
    fun t27_rejectedToVerified_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.REJECTED, VerificationStatus.VERIFIED,
            emptyScope, allDims, hasQualifiedReviewer = true, hasEvidence = true
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T28: REJECTED -> DISPUTED (PROHIBITED)
    @Test
    fun t28_rejectedToDisputed_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.REJECTED, VerificationStatus.DISPUTED,
            emptyScope, allDims
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T29: REJECTED -> REJECTED (NO_OP)
    @Test
    fun t29_rejectedToRejected_isNoOp() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.REJECTED, VerificationStatus.REJECTED,
            emptyScope, allDims
        )
        assertEquals("NO_OP", result.classification)
        assertTrue(result.allowed)
    }

    // T30: REJECTED -> DEFERRED (PERMITTED)
    @Test
    fun t30_rejectedToDeferred_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.REJECTED, VerificationStatus.DEFERRED,
            emptyScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T31: DEFERRED -> NOT_VERIFIED (PERMITTED)
    @Test
    fun t31_deferredToNotVerified_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DEFERRED, VerificationStatus.NOT_VERIFIED,
            emptyScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T32: DEFERRED -> PENDING_REVIEW (PERMITTED)
    @Test
    fun t32_deferredToPendingReview_isPermitted() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DEFERRED, VerificationStatus.PENDING_REVIEW,
            emptyScope, allDims
        )
        assertEquals("PERMITTED", result.classification)
        assertTrue(result.allowed)
    }

    // T33: DEFERRED -> VERIFIED (PROHIBITED)
    @Test
    fun t33_deferredToVerified_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DEFERRED, VerificationStatus.VERIFIED,
            emptyScope, allDims, hasQualifiedReviewer = true, hasEvidence = true
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T34: DEFERRED -> DISPUTED (PROHIBITED)
    @Test
    fun t34_deferredToDisputed_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DEFERRED, VerificationStatus.DISPUTED,
            emptyScope, allDims
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T35: DEFERRED -> REJECTED (PROHIBITED)
    @Test
    fun t35_deferredToRejected_isProhibited() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DEFERRED, VerificationStatus.REJECTED,
            emptyScope, allDims
        )
        assertEquals("PROHIBITED", result.classification)
        assertFalse(result.allowed)
    }

    // T36: DEFERRED -> DEFERRED (NO_OP)
    @Test
    fun t36_deferredToDeferred_isNoOp() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.DEFERRED, VerificationStatus.DEFERRED,
            emptyScope, allDims
        )
        assertEquals("NO_OP", result.classification)
        assertTrue(result.allowed)
    }

    // Additional: V (VERIFIED) cannot be achieved with hasQualifiedReviewer=false
    @Test
    fun verifiedRequiresQualifiedReviewer() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED,
            fullVerifiedScope, allDims, hasQualifiedReviewer = false, hasEvidence = true
        )
        assertEquals("CONDITIONAL", result.classification)
        assertFalse(result.allowed)
    }

    @Test
    fun verifiedRequiresEvidence() {
        val result = VerificationTransitionEvaluator.evaluate(
            VerificationStatus.PENDING_REVIEW, VerificationStatus.VERIFIED,
            fullVerifiedScope, allDims, hasQualifiedReviewer = true, hasEvidence = false
        )
        assertEquals("CONDITIONAL", result.classification)
        assertFalse(result.allowed)
    }

    @Test
    fun verificationScopeParsing() {
        val scope = VerificationScope.fromScopeString("arabic_text:VERIFIED,translation:NOT_REVIEWED")
        assertTrue(scope != null)
        assertEquals(DimensionState.VERIFIED, scope!!.dimensions[VerificationDimension.ARABIC_TEXT])
        assertEquals(DimensionState.NOT_REVIEWED, scope.dimensions[VerificationDimension.TRANSLATION])
    }

    @Test
    fun verificationScopeMalformedReturnsNull() {
        val scope = VerificationScope.fromScopeString("arabic_text:VERIFIED,translation")
        assertEquals(null, scope)
    }

    @Test
    fun verificationScopeNullReturnsNull() {
        val scope = VerificationScope.fromScopeString(null)
        assertEquals(null, scope)
    }

    @Test
    fun isFullyVerifiedRequiresAllMandatory() {
        val scope = VerificationScope(mapOf(
            VerificationDimension.ARABIC_TEXT to DimensionState.VERIFIED,
            VerificationDimension.TRANSLATION to DimensionState.NOT_REVIEWED
        ))
        assertFalse(scope.isFullyVerified(setOf(VerificationDimension.ARABIC_TEXT, VerificationDimension.TRANSLATION)))
    }

    @Test
    fun isFullyVerifiedWithAllVerified() {
        val scope = VerificationScope(mapOf(
            VerificationDimension.ARABIC_TEXT to DimensionState.VERIFIED,
            VerificationDimension.TRANSLATION to DimensionState.VERIFIED
        ))
        assertTrue(scope.isFullyVerified(setOf(VerificationDimension.ARABIC_TEXT, VerificationDimension.TRANSLATION)))
    }
}