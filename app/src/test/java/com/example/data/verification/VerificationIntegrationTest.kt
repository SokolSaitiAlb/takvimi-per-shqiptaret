package com.example.data.verification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.VerificationHistoryDao
import com.example.data.database.VerificationStateDao
import com.example.data.repository.VerificationRepository
import com.example.data.repository.VerificationRepositoryImpl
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
class VerificationIntegrationTest {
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
    private fun repo() = VerificationRepositoryImpl(historyDao(), stateDao(), db())
    private fun service() = VerificationTransitionService(historyDao(), stateDao(), db())

    // A. Dependency and initialization
    @Test
    fun dependencyGraphResolves() {
        // Verify that AppDatabase provides both DAOs
        val database = db()
        assertNotNull(database.verificationHistoryDao())
        assertNotNull(database.verificationStateDao())
        // Verify repository can be created
        val repository = repo()
        assertNotNull(repository)
        // Verify service can be created
        val svc = service()
        assertNotNull(svc)
    }

    @Test
    fun noDuplicateServiceInstances() {
        // Verify that creating multiple instances doesn't break anything
        val svc1 = service()
        val svc2 = service()
        assertNotNull(svc1)
        assertNotNull(svc2)
        // Both should work independently
        assertTrue(svc1 !== svc2) // Different instances (not singleton, which is fine for tests)
    }

    // B. Request submission
    @Test
    fun validRequestProducesExpectedPersistedState() = runBlocking {
        val svc = service()
        val contentId = "integ_submit_1"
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
            reason = "Started review",
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T02"
        )

        assertTrue(result is VerificationTransitionService.TransitionOutcome.Success)

        // Verify persisted state
        val state = svc.getCurrentStatus(contentId, contentType)
        assertEquals(VerificationStatus.PENDING_REVIEW, state)

        // Verify history event
        val history = svc.getVerificationHistory(contentId, contentType)
        assertTrue(history.isNotEmpty())
        assertEquals(VerificationStatus.PENDING_REVIEW, history.first().toStatus)
    }

    @Test
    fun historyEventRecordedCorrectly() = runBlocking {
        val svc = service()
        val contentId = "integ_history_1"
        val contentType = "hadith"

        svc.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.NOT_VERIFIED,
            toStatus = VerificationStatus.PENDING_REVIEW,
            reviewerRole = "owner",
            evidenceRefs = listOf("ref1", "ref2"),
            reason = "Started review",
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = null,
            transitionId = "T02"
        )

        val history = svc.getVerificationHistory(contentId, contentType)
        assertTrue(history.isNotEmpty())
        assertEquals("T02", history.first().transitionId)
        assertEquals("owner", history.first().reviewerRole)
        assertEquals(listOf("ref1", "ref2"), history.first().evidenceRefs)
        assertEquals("Started review", history.first().reason)
        assertTrue(history.first().isHumanGenerated)
    }

    @Test
    fun stateAndHistoryTransactionallyConsistent() = runBlocking {
        val svc = service()
        val contentId = "integ_consistency_1"
        val contentType = "hadith"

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

        val state = svc.getCurrentStatus(contentId, contentType)
        val history = svc.getVerificationHistory(contentId, contentType)

        assertEquals(VerificationStatus.PENDING_REVIEW, state)
        assertTrue(history.isNotEmpty())
        assertEquals(state, history.first().toStatus)
    }

    // C. Idempotency and retries
    @Test
    fun repeatedRequestSameKeyNoDuplicate() = runBlocking {
        val svc = service()
        val contentId = "integ_idempotent_1"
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
            idempotencyKey = "key-integ-1"
        )

        assertTrue(first is VerificationTransitionService.TransitionOutcome.Success)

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
            idempotencyKey = "key-integ-1"
        )

        assertTrue(second is VerificationTransitionService.TransitionOutcome.Success)

        // Only one history event
        val history = svc.getVerificationHistory(contentId, contentType)
        assertEquals(1, history.size)
    }

    @Test
    fun sameKeyDifferentPayloadConflict() = runBlocking {
        val svc = service()
        val contentId = "integ_idempotent_2"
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
            idempotencyKey = "key-integ-2"
        )

        assertTrue(first is VerificationTransitionService.TransitionOutcome.Success)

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
            idempotencyKey = "key-integ-2"
        )

        assertTrue(second is VerificationTransitionService.TransitionOutcome.Rejected)
        val rejected = second as VerificationTransitionService.TransitionOutcome.Rejected
        assertTrue(rejected.reason.contains("Idempotency conflict"))
    }

    @Test
    fun differentKeysRemainIndependent() = runBlocking {
        val svc = service()
        val contentId = "integ_idempotent_3"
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
            idempotencyKey = "key-a"
        )

        assertTrue(first is VerificationTransitionService.TransitionOutcome.Success)

        // Complete the first review
        svc.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = 1,
            contentHash = "hash1",
            fromStatus = VerificationStatus.PENDING_REVIEW,
            toStatus = VerificationStatus.VERIFIED,
            reviewerRole = "qualified_reviewer",
            evidenceRefs = listOf("evidence_1"),
            reason = null,
            isHumanGenerated = true,
            applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
            verificationScope = VerificationScope(mapOf(VerificationDimension.ARABIC_TEXT to DimensionState.VERIFIED)),
            transitionId = "T09",
            idempotencyKey = "key-b"
        )

        // Only 2 history events (one per key)
        val history = svc.getVerificationHistory(contentId, contentType)
        assertEquals(2, history.size)
    }

    // D. Failure handling
    @Test
    fun invalidTransitionRejected() = runBlocking {
        val svc = service()
        val contentId = "integ_failure_1"
        val contentType = "hadith"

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

        // Verify no state or history created
        val state = svc.getCurrentStatus(contentId, contentType)
        assertEquals(VerificationStatus.NOT_VERIFIED, state)
        val history = svc.getVerificationHistory(contentId, contentType)
        assertTrue(history.isEmpty())
    }

    @Test
    fun staleStateRejected() = runBlocking {
        val svc = service()
        val contentId = "integ_failure_2"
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

        // Verify state unchanged
        val state = svc.getCurrentStatus(contentId, contentType)
        assertEquals(VerificationStatus.PENDING_REVIEW, state)
    }

    @Test
    fun staleRevisionRejected() = runBlocking {
        val svc = service()
        val contentId = "integ_failure_3"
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

        // Second: try with stale revision 2
        val result = svc.submitDecision(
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
            transitionId = "T09"
        )

        assertTrue(result is VerificationTransitionService.TransitionOutcome.Rejected)

        // Verify state unchanged
        val state = svc.getCurrentStatus(contentId, contentType)
        assertEquals(VerificationStatus.PENDING_REVIEW, state)
    }

    // E. Persistence and lifecycle
    @Test
    fun stateSurvivesServiceRecreation() = runBlocking {
        val contentId = "integ_lifecycle_1"
        val contentType = "hadith"

        // First service instance
        val svc1 = service()
        svc1.submitDecision(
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

        // Second service instance (simulates app restart)
        val svc2 = service()
        val state = svc2.getCurrentStatus(contentId, contentType)
        assertEquals(VerificationStatus.PENDING_REVIEW, state)

        val history = svc2.getVerificationHistory(contentId, contentType)
        assertTrue(history.isNotEmpty())
    }

    @Test
    fun newContentDefaultsToNotVerified() = runBlocking {
        val svc = service()
        val state = svc.getCurrentStatus("nonexistent_integ", "hadith")
        assertEquals(VerificationStatus.NOT_VERIFIED, state)
        val scope = svc.getCurrentScope("nonexistent_integ", "hadith")
        assertNull(scope)
    }

    @Test
    fun stateHistoryConsistencyAfterTransition() = runBlocking {
        val svc = service()
        val contentId = "integ_consistency_2"
        val contentType = "hadith"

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

        val state = svc.getCurrentStatus(contentId, contentType)
        val history = svc.getVerificationHistory(contentId, contentType)

        assertEquals(VerificationStatus.PENDING_REVIEW, state)
        assertTrue(history.isNotEmpty())
        assertEquals(state, history.first().toStatus)
    }
}