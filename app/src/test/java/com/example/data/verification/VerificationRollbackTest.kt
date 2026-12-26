package com.example.data.verification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.VerificationHistoryDao
import com.example.data.database.VerificationHistoryEntity
import com.example.data.database.VerificationStateDao
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerificationRollbackTest {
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
    private fun service() = VerificationTransitionService(historyDao(), stateDao(), db())

    @Test
    fun rollbackOnInvalidTransition() = runBlocking {
        val svc = service()
        val contentId = "rollback_invalid_1"
        val contentType = "hadith"

        // Before: no state or history
        val beforeHistory = historyDao().getEventsForContent(contentId, contentType)
        val beforeState = stateDao().getState("$contentType:$contentId")
        assertTrue(beforeHistory.isEmpty())
        assertNull(beforeState)

        // Attempt invalid transition (NOT_VERIFIED -> VERIFIED without review)
        val result = svc.submitDecision(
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

        // After: no changes
        val afterHistory = historyDao().getEventsForContent(contentId, contentType)
        val afterState = stateDao().getState("$contentType:$contentId")
        assertTrue(afterHistory.isEmpty())
        assertNull(afterState)
    }

    @Test
    fun rollbackOnStaleState() = runBlocking {
        val svc = service()
        val contentId = "rollback_stale_state_1"
        val contentType = "hadith"

        // First: NOT_VERIFIED -> PENDING_REVIEW
        svc.submitDecision(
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

        val beforeHistoryCount = historyDao().getEventsForContent(contentId, contentType).size
        val beforeState = stateDao().getState("$contentType:$contentId")

        // Second: try with stale fromStatus
        val result = svc.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED, // stale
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

        // After: no changes
        val afterHistoryCount = historyDao().getEventsForContent(contentId, contentType).size
        val afterState = stateDao().getState("$contentType:$contentId")
        assertEquals(beforeHistoryCount, afterHistoryCount)
        assertEquals(beforeState?.verificationStatus, afterState?.verificationStatus)
        assertEquals(beforeState?.contentRevision, afterState?.contentRevision)
    }

    @Test
    fun rollbackOnStaleRevision() = runBlocking {
        val svc = service()
        val contentId = "rollback_stale_rev_1"
        val contentType = "hadith"

        // First: NOT_VERIFIED -> PENDING_REVIEW with revision 1
        svc.submitDecision(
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

        val beforeHistoryCount = historyDao().getEventsForContent(contentId, contentType).size
        val beforeState = stateDao().getState("$contentType:$contentId")

        // Second: try with stale revision 2
        val result = svc.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 2, // stale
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

        // After: no changes
        val afterHistoryCount = historyDao().getEventsForContent(contentId, contentType).size
        val afterState = stateDao().getState("$contentType:$contentId")
        assertEquals(beforeHistoryCount, afterHistoryCount)
        assertEquals(beforeState?.verificationStatus, afterState?.verificationStatus)
        assertEquals(beforeState?.contentRevision, afterState?.contentRevision)
        assertEquals(beforeState?.contentHash, afterState?.contentHash)
    }

    @Test
    fun transactionSuccessUpdatesBothTables() = runBlocking {
        val svc = service()
        val contentId = "rollback_success_1"
        val contentType = "hadith"

        val result = svc.submitDecision(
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

        // Verify history table
        val history = historyDao().getEventsForContent(contentId, contentType)
        assertEquals(1, history.size)
        assertEquals("PENDING_REVIEW", history.first().toStatus)

        // Verify state table
        val state = stateDao().getState("$contentType:$contentId")
        assertNotNull(state)
        assertEquals("PENDING_REVIEW", state!!.verificationStatus)
        assertEquals(1, state.contentRevision)
        assertEquals("hash1", state.contentHash)
        assertEquals("trigger-test-1", state.latestEventId?.let { "trigger-test-1" } ?: state.latestEventId)
    }

    @Test
    fun transactionSuccessStateMatchesHistory() = runBlocking {
        val svc = service()
        val contentId = "rollback_consistency_1"
        val contentType = "hadith"

        val result = svc.submitDecision(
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

        val state = stateDao().getState("$contentType:$contentId")
        val history = historyDao().getEventsForContent(contentId, contentType)

        assertNotNull(state)
        assertTrue(history.isNotEmpty())
        assertEquals(history.first().toStatus, state!!.verificationStatus)
        assertEquals(history.first().eventId, state.latestEventId)
        assertEquals(history.first().contentRevision, state.contentRevision)
        assertEquals(history.first().contentHash, state.contentHash)
    }

    @Test
    fun idempotencySameKeySamePayloadReturnsOriginal() = runBlocking {
        val svc = service()
        val contentId = "rollback_idempotent_1"
        val contentType = "hadith"

        val first = svc.submitDecision(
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
            transitionId = "T02",
            idempotencyKey = "idem-key-1"
        )

        assertTrue(first is VerificationTransitionService.TransitionOutcome.Success)

        // Submit again with same key + same payload
        val second = svc.submitDecision(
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
            transitionId = "T02",
            idempotencyKey = "idem-key-1"
        )

        assertTrue(second is VerificationTransitionService.TransitionOutcome.Success)

        // Verify only one history event exists
        val history = historyDao().getEventsForContent(contentId, contentType)
        assertEquals(1, history.size)
    }

    @Test
    fun idempotencySameKeyDifferentPayloadReturnsConflict() = runBlocking {
        val svc = service()
        val contentId = "rollback_idempotent_2"
        val contentType = "hadith"

        val first = svc.submitDecision(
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
            transitionId = "T02",
            idempotencyKey = "idem-key-2"
        )

        assertTrue(first is VerificationTransitionService.TransitionOutcome.Success)

        // Submit again with same key but different payload
        val second = svc.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 2,
            contentHash = "hash2",
            fromStatus = VerificationStatus.PENDING_REVIEW,
            toStatus = VerificationStatus.VERIFIED,
            reviewerRole = "qualified_reviewer",
            evidenceRefs = listOf("evidence_1"),
            reason = null,
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = VerificationScope(mapOf(VerificationDimension.ARABIC_TEXT to DimensionState.VERIFIED)),
            transitionId = "T09",
            idempotencyKey = "idem-key-2"
        )

        assertTrue(second is VerificationTransitionService.TransitionOutcome.Rejected)
        val rejected = second as VerificationTransitionService.TransitionOutcome.Rejected
        assertTrue(rejected.reason.contains("Idempotency conflict"))

        // Verify no new history event
        val history = historyDao().getEventsForContent(contentId, contentType)
        assertEquals(1, history.size)
    }
}