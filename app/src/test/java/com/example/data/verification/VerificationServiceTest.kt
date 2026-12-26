package com.example.data.verification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.VerificationHistoryDao
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerificationServiceTest {
    @Before
    fun resetDatabaseBefore() {
        com.example.data.database.AppDatabase.resetForTesting(
            androidx.test.core.app.ApplicationProvider.getApplicationContext()
        )
    }

    @After
    fun resetDatabaseAfter() {
        com.example.data.database.AppDatabase.resetForTesting(
            androidx.test.core.app.ApplicationProvider.getApplicationContext()
        )
    }


    private fun db() = AppDatabase.getDatabase(ApplicationProvider.getApplicationContext<Context>())
    private fun historyDao() = db().verificationHistoryDao()
    private fun stateDao() = db().verificationStateDao()

    @Test
    fun submitDecisionCreatesHistoryEvent() = runBlocking {
        val service = VerificationTransitionService(historyDao(), stateDao(), db())
        val contentId = "test_service_1"
        val contentType = "hadith"

        val decision = VerificationDecision(
            contentIdentity = ContentIdentity(contentType, contentId, 1, "hash1"),
            verificationStatus = VerificationStatus.PENDING_REVIEW,
            verificationScope = null
        )

        val result = service.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.PENDING_REVIEW,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = "Initial review started",
            isHumanGenerated = true,
            applicableDimensions = setOf(
                VerificationDimension.ARABIC_TEXT,
                VerificationDimension.TRANSLATION
            ),
            verificationScope = null,
            transitionId = "T02"
        )

        assertTrue(result is VerificationTransitionService.TransitionOutcome.Success)
        val status = service.getCurrentStatus(contentId, contentType)
        assertEquals(VerificationStatus.PENDING_REVIEW, status)
    }

    @Test
    fun submitDecisionRejectsInvalidTransition() = runBlocking {
        val service = VerificationTransitionService(historyDao(), stateDao(), db())
        val contentId = "test_service_2"
        val contentType = "hadith"

        val result = service.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.VERIFIED,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = null,
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T03"
        )

        assertTrue(result is VerificationTransitionService.TransitionOutcome.Rejected)
    }

    @Test
    fun submitDecisionRejectsStaleState() = runBlocking {
        val service = VerificationTransitionService(historyDao(), stateDao(), db())
        val contentId = "test_service_3"
        val contentType = "hadith"

        // First: NOT_VERIFIED -> PENDING_REVIEW
        service.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.PENDING_REVIEW,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = "Started",
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T02"
        )

        // Second: try PENDING_REVIEW -> VERIFIED but with wrong fromStatus
        val result = service.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED, // wrong — should be PENDING_REVIEW
            toStatus = VerificationStatus.VERIFIED,
            reviewerRole = "qualified_reviewer",
            evidenceRefs = listOf("evidence_1"),
            reason = null,
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = VerificationScope(mapOf(VerificationDimension.ARABIC_TEXT to DimensionState.VERIFIED)),
            transitionId = "T09"
        )

        assertTrue(result is VerificationTransitionService.TransitionOutcome.Rejected)
    }

    @Test
    fun submitDecisionRejectsStaleRevision() = runBlocking {
        val service = VerificationTransitionService(historyDao(), stateDao(), db())
        val contentId = "test_service_4"
        val contentType = "hadith"

        // First: NOT_VERIFIED -> PENDING_REVIEW with revision 1
        service.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.PENDING_REVIEW,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = "Started",
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T02"
        )

        // Second: try with revision 2 (stale)
        val result = service.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 2, // stale — content changed
            contentHash = "hash2",
            fromStatus = VerificationStatus.PENDING_REVIEW,
            toStatus = VerificationStatus.VERIFIED,
            reviewerRole = "qualified_reviewer",
            evidenceRefs = listOf("evidence_1"),
            reason = null,
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = VerificationScope(mapOf(VerificationDimension.ARABIC_TEXT to DimensionState.VERIFIED)),
            transitionId = "T09"
        )

        assertTrue(result is VerificationTransitionService.TransitionOutcome.Rejected)
    }

    @Test
    fun getCurrentStatusReturnsNotVerifiedForNewContent() = runBlocking {
        val service = VerificationTransitionService(historyDao(), stateDao(), db())
        val status = service.getCurrentStatus("nonexistent_content", "hadith")
        assertEquals(VerificationStatus.NOT_VERIFIED, status)
    }

    @Test
    fun getCurrentScopeReturnsNullForNewContent() = runBlocking {
        val service = VerificationTransitionService(historyDao(), stateDao(), db())
        val scope = service.getCurrentScope("nonexistent_content_2", "hadith")
        assertEquals(null, scope)
    }

    @Test
    fun submitDecisionUpdatesCurrentStateTable() = runBlocking {
        val service = VerificationTransitionService(historyDao(), stateDao(), db())
        val contentId = "test_state_update"
        val contentType = "hadith"

        val result = service.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.PENDING_REVIEW,
            reviewerRole = "owner",
            evidenceRefs = null,
            reason = "Started",
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T02"
        )

        assertTrue(result is VerificationTransitionService.TransitionOutcome.Success)

        // Verify state table was updated
        val state = service.getCurrentStatus(contentId, contentType)
        assertEquals(VerificationStatus.PENDING_REVIEW, state)

        // Verify history table was updated
        val history = service.getVerificationHistory(contentId, contentType)
        assertTrue(history.isNotEmpty())
        assertEquals(VerificationStatus.PENDING_REVIEW, history.first().toStatus)
    }
}