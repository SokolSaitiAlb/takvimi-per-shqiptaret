package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.SchedulerRetryStateEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RetryExecutionServiceTest {
    @Test
    fun `unconfigured policy blocks retry`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val journal = SchedulerJournalRepository(context)
        val service = RetryExecutionService(context)
        val occ = "occ-unconfigured"
        journal.upsertRetryState(
            SchedulerRetryStateEntry(occurrenceKey = occ, eventId = "e", retryStatus = "ELIGIBLE", approvedMaxAttempts = null)
        )
        val result = service.executeRetryIfEligible(occ)
        assertEquals("BLOCKED_PRODUCT_DECISION_REQUIRED", result)
        val state = journal.getRetryState(occ)
        assertEquals("BLOCKED_UNCONFIGURED", state!!.retryStatus)
    }

    @Test
    fun `configured policy reserves attempt`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val journal = SchedulerJournalRepository(context)
        val service = RetryExecutionService(context)
        val occ = "occ-configured"
        journal.upsertRetryState(
            SchedulerRetryStateEntry(occurrenceKey = occ, eventId = "e", retryStatus = "ELIGIBLE", approvedMaxAttempts = 4, attemptCount = 0)
        )
        val result = service.executeRetryIfEligible(occ)
        assertTrue(result.startsWith("RESERVED:"))
        val state = journal.getRetryState(occ)
        assertEquals(1, state!!.attemptCount)
        assertEquals("EXECUTING", state.retryStatus)
    }

    @Test
    fun `exhausted when count reaches max`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val journal = SchedulerJournalRepository(context)
        val service = RetryExecutionService(context)
        val occ = "occ-exhausted"
        journal.upsertRetryState(
            SchedulerRetryStateEntry(occurrenceKey = occ, eventId = "e", retryStatus = "ELIGIBLE", approvedMaxAttempts = 2, attemptCount = 2)
        )
        val result = service.executeRetryIfEligible(occ)
        assertEquals("EXHAUSTED", result)
        val state = journal.getRetryState(occ)
        assertEquals("EXHAUSTED", state!!.retryStatus)
    }
}