package com.example.data.verification

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.VerificationHistoryDao
import com.example.data.database.VerificationStateDao
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerificationConcurrencyTest {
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

    private fun baseSubmit(
        svc: VerificationTransitionService,
        contentId: String,
        contentType: String = "hadith",
        revision: Int = 1,
        hash: String = "hash1",
        from: VerificationStatus = VerificationStatus.NOT_VERIFIED,
        to: VerificationStatus = VerificationStatus.PENDING_REVIEW,
        key: String? = null,
        transitionId: String = "T02"
    ): VerificationTransitionService.TransitionOutcome {
        return runBlocking {
            svc.submitDecision(
                contentId = contentId,
                contentType = contentType,
                contentRevision = revision,
                contentHash = hash,
                fromStatus = from,
                toStatus = to,
                reviewerRole = "owner",
                evidenceRefs = null,
                reason = "Started",
                isHumanGenerated = true,
                applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
                verificationScope = null,
                transitionId = transitionId,
                idempotencyKey = key
            )
        }
    }

    @Test
    fun simultaneousIdenticalSubmissionsProduceOneHistory() {
        val svc = service()
        val contentId = "conc_identical_1"
        val key = "conc-key-identical"
        val executor = Executors.newFixedThreadPool(2)
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(2)
        val results = arrayOfNulls<VerificationTransitionService.TransitionOutcome>(2)

        for (i in 0..1) {
            executor.submit {
                startLatch.await()
                results[i] = baseSubmit(svc, contentId, key = key)
                doneLatch.countDown()
            }
        }
        startLatch.countDown()
        assertTrue(doneLatch.await(30, TimeUnit.SECONDS))
        executor.shutdown()

        // Both should be Success (one original, one idempotent original)
        assertTrue(results[0] is VerificationTransitionService.TransitionOutcome.Success)
        assertTrue(results[1] is VerificationTransitionService.TransitionOutcome.Success)

        // Only one history event
        val history = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        assertEquals(1, history.size)

        // State reflects PENDING_REVIEW
        val state = runBlocking { stateDao().getState("hadith:$contentId") }
        assertEquals("PENDING_REVIEW", state!!.verificationStatus)
    }

    @Test
    fun simultaneousConflictingSubmissionsSameKey() {
        val svc = service()
        val contentId = "conc_conflict_1"
        val key = "conc-key-conflict"
        val executor = Executors.newFixedThreadPool(2)
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(2)
        val results = arrayOfNulls<VerificationTransitionService.TransitionOutcome>(2)

        // Thread 0: payload A (revision 1)
        executor.submit {
            startLatch.await()
            results[0] = runBlocking {
                svc.submitDecision(
                    contentId = contentId, contentType = "hadith",
                    contentRevision = 1, contentHash = "hash1",
                    fromStatus = VerificationStatus.NOT_VERIFIED, toStatus = VerificationStatus.PENDING_REVIEW,
                    reviewerRole = "owner", evidenceRefs = null, reason = "A",
                    isHumanGenerated = true, applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
                    verificationScope = null, transitionId = "T02", idempotencyKey = key
                )
            }
            doneLatch.countDown()
        }
        // Thread 1: payload B (revision 2) - conflicting
        executor.submit {
            startLatch.await()
            results[1] = runBlocking {
                svc.submitDecision(
                    contentId = contentId, contentType = "hadith",
                    contentRevision = 2, contentHash = "hash2",
                    fromStatus = VerificationStatus.NOT_VERIFIED, toStatus = VerificationStatus.PENDING_REVIEW,
                    reviewerRole = "owner", evidenceRefs = null, reason = "B",
                    isHumanGenerated = true, applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
                    verificationScope = null, transitionId = "T02", idempotencyKey = key
                )
            }
            doneLatch.countDown()
        }
        startLatch.countDown()
        assertTrue(doneLatch.await(30, TimeUnit.SECONDS))
        executor.shutdown()

        // One Success, one Rejected (conflict) OR both could be Success+Rejected in some order
        val successes = results.count { it is VerificationTransitionService.TransitionOutcome.Success }
        val rejects = results.count { it is VerificationTransitionService.TransitionOutcome.Rejected }
        assertTrue("Expected 1 success and 1 reject, got success=$successes reject=$rejects",
            successes == 1 && rejects == 1)

        // The reject (if conflict) should mention conflict, but may be stale-state due to
        // SQLite serialization. Either way, only one history event.
        val history = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        assertEquals(1, history.size)
    }

    @Test
    fun competingStateTransitionsDoNotOverwrite() {
        val svc = service()
        val contentId = "conc_compete_1"
        val executor = Executors.newFixedThreadPool(2)
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(2)
        val results = arrayOfNulls<VerificationTransitionService.TransitionOutcome>(2)

        for (i in 0..1) {
            executor.submit {
                startLatch.await()
                results[i] = baseSubmit(svc, contentId, key = "key-$i")
                doneLatch.countDown()
            }
        }
        startLatch.countDown()
        assertTrue(doneLatch.await(30, TimeUnit.SECONDS))
        executor.shutdown()

        // Exactly one Success
        val successes = results.count { it is VerificationTransitionService.TransitionOutcome.Success }
        assertEquals(1, successes)

        // Only one history event
        val history = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        assertEquals(1, history.size)

        // State consistent with history
        val state = runBlocking { stateDao().getState("hadith:$contentId") }
        assertEquals(history.first().toStatus, state!!.verificationStatus)
        assertEquals(history.first().eventId, state.latestEventId)
    }

    @Test
    fun differentKeysTargetingSameState() {
        val svc = service()
        val contentId = "conc_diffkeys_1"
        val executor = Executors.newFixedThreadPool(2)
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(2)
        val results = arrayOfNulls<VerificationTransitionService.TransitionOutcome>(2)

        // Thread 0: key K1
        executor.submit {
            startLatch.await()
            results[0] = baseSubmit(svc, contentId, key = "K1")
            doneLatch.countDown()
        }
        // Thread 1: key K2
        executor.submit {
            startLatch.await()
            results[1] = baseSubmit(svc, contentId, key = "K2")
            doneLatch.countDown()
        }
        startLatch.countDown()
        assertTrue(doneLatch.await(30, TimeUnit.SECONDS))
        executor.shutdown()

        val successes = results.count { it is VerificationTransitionService.TransitionOutcome.Success }
        assertEquals(1, successes)

        val history = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        assertEquals(1, history.size)
    }

    @Test
    fun retryAfterCompetingTransactionReturnsOriginal() {
        val svc = service()
        val contentId = "conc_retry_1"
        // First submission succeeds
        val first = baseSubmit(svc, contentId, key = "retry-key")
        assertTrue(first is VerificationTransitionService.TransitionOutcome.Success)
        val firstEvent = (first as VerificationTransitionService.TransitionOutcome.Success).event

        // Competing transition (different key, same content) - should be rejected
        val compete = baseSubmit(svc, contentId, key = "compete-key")
        assertTrue(compete is VerificationTransitionService.TransitionOutcome.Rejected ||
            compete is VerificationTransitionService.TransitionOutcome.Error)

        // Retry original key -> returns original
        val retry = baseSubmit(svc, contentId, key = "retry-key")
        assertTrue(retry is VerificationTransitionService.TransitionOutcome.Success)
        val retryEvent = (retry as VerificationTransitionService.TransitionOutcome.Success).event
        assertEquals(firstEvent.eventId, retryEvent.eventId)

        // Still one history event (the original)
        val history = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        assertEquals(1, history.size)
    }

    @Test
    fun serviceRecreationFollowedByRetry() {
        val contentId = "conc_recreate_1"
        val key = "recreate-key"

        // First service instance
        val svc1 = service()
        val first = baseSubmit(svc1, contentId, key = key)
        assertTrue(first is VerificationTransitionService.TransitionOutcome.Success)
        val firstEvent = (first as VerificationTransitionService.TransitionOutcome.Success).event

        // New service instance (simulates app restart)
        val svc2 = service()
        val retry = baseSubmit(svc2, contentId, key = key)
        assertTrue(retry is VerificationTransitionService.TransitionOutcome.Success)
        val retryEvent = (retry as VerificationTransitionService.TransitionOutcome.Success).event
        assertEquals(firstEvent.eventId, retryEvent.eventId)

        val history = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        assertEquals(1, history.size)
    }

    @Test
    fun databaseConsistencyAfterConcurrency() {
        val svc = service()
        val contentId = "conc_consistency_1"
        val executor = Executors.newFixedThreadPool(4)
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(4)

        for (i in 0..3) {
            executor.submit {
                startLatch.await()
                baseSubmit(svc, contentId, key = "k-$i")
                doneLatch.countDown()
            }
        }
        startLatch.countDown()
        assertTrue(doneLatch.await(30, TimeUnit.SECONDS))
        executor.shutdown()

        val history = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        val state = runBlocking { stateDao().getState("hadith:$contentId") }

        // Exactly one history event (only first transition succeeds; rest rejected)
        assertEquals(1, history.size)

        // State consistent with history
        assertEquals(history.first().toStatus, state!!.verificationStatus)
        assertEquals(history.first().eventId, state.latestEventId)
        assertEquals(history.first().contentRevision, state.contentRevision)
        assertEquals(history.first().contentHash, state.contentHash)
    }

    @Test
    fun failedTransactionLeavesNoIdempotencyRecord() {
        val svc = service()
        val contentId = "conc_failed_idem_1"
        val key = "failed-idem-key"

        // Attempt invalid transition with idempotency key -> rejected, no write
        val result = runBlocking {
            svc.submitDecision(
                contentId = contentId, contentType = "hadith",
                contentRevision = 1, contentHash = "hash1",
                fromStatus = VerificationStatus.NOT_VERIFIED, toStatus = VerificationStatus.VERIFIED,
                reviewerRole = "owner", evidenceRefs = null, reason = null,
                isHumanGenerated = true, applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
                verificationScope = null, transitionId = "T03", idempotencyKey = key
            )
        }
        assertTrue(result is VerificationTransitionService.TransitionOutcome.Rejected)

        // No history record with this key
        val existing = runBlocking { historyDao().getEventByIdempotencyKey(key) }
        assertEquals(null, existing)

        // Retry with valid transition + same key -> should succeed (not conflict)
        val retry = runBlocking {
            svc.submitDecision(
                contentId = contentId, contentType = "hadith",
                contentRevision = 1, contentHash = "hash1",
                fromStatus = VerificationStatus.NOT_VERIFIED, toStatus = VerificationStatus.PENDING_REVIEW,
                reviewerRole = "owner", evidenceRefs = null, reason = "Started",
                isHumanGenerated = true, applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
                verificationScope = null, transitionId = "T02", idempotencyKey = key
            )
        }
        assertTrue(retry is VerificationTransitionService.TransitionOutcome.Success)
    }

    @Test
    fun retryAfterFailedSubmissionIsSafe() {
        val svc = service()
        val contentId = "conc_retry_failed_1"

        // Failed attempt (invalid transition)
        val failed = runBlocking {
            svc.submitDecision(
                contentId = contentId, contentType = "hadith",
                contentRevision = 1, contentHash = "hash1",
                fromStatus = VerificationStatus.NOT_VERIFIED, toStatus = VerificationStatus.VERIFIED,
                reviewerRole = "owner", evidenceRefs = null, reason = null,
                isHumanGenerated = true, applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
                verificationScope = null, transitionId = "T03"
            )
        }
        assertTrue(failed is VerificationTransitionService.TransitionOutcome.Rejected)

        // No state/history created
        val histBefore = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        assertTrue(histBefore.isEmpty())
        val stateBefore = runBlocking { stateDao().getState("hadith:$contentId") }
        assertEquals(null, stateBefore)

        // Valid retry succeeds
        val ok = runBlocking {
            svc.submitDecision(
                contentId = contentId, contentType = "hadith",
                contentRevision = 1, contentHash = "hash1",
                fromStatus = VerificationStatus.NOT_VERIFIED, toStatus = VerificationStatus.PENDING_REVIEW,
                reviewerRole = "owner", evidenceRefs = null, reason = "Started",
                isHumanGenerated = true, applicableDimensions = setOf(VerificationDimension.ARABIC_TEXT),
                verificationScope = null, transitionId = "T02"
            )
        }
        assertTrue(ok is VerificationTransitionService.TransitionOutcome.Success)

        val histAfter = runBlocking { historyDao().getEventsForContent(contentId, "hadith") }
        assertEquals(1, histAfter.size)
    }
}
