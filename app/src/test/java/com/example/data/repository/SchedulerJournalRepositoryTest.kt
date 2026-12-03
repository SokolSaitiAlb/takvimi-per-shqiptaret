package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.SchedulerJournalEntry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SchedulerJournalRepositoryTest {
    @Test
    fun `idempotent journal insert returns false on duplicate key`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SchedulerJournalRepository(context)
        val entry = SchedulerJournalEntry(
            eventId = "e1",
            occurrenceKey = "e1:2026-03-15:D-1",
            registrationState = "INTENT_WRITTEN",
            deliveryOutcome = "NEVER_ATTEMPTED",
            deliveryEligibility = "ELIGIBLE",
            fireObservation = "NOT_OBSERVED",
            retryStatus = "NONE",
            idempotencyKey = "idem-1",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        assertTrue(repo.recordJournalEntry(entry))
        assertFalse(repo.recordJournalEntry(entry))
        val loaded = repo.getJournalEntry("e1:2026-03-15:D-1")
        assertNotNull(loaded)
        assertEquals("INTENT_WRITTEN", loaded!!.registrationState)
    }

    @Test
    fun `dedupe key insert is idempotent`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SchedulerJournalRepository(context)
        assertTrue(repo.recordDedupeKey("dk-1", false))
        assertFalse(repo.recordDedupeKey("dk-1", false))
        val loaded = repo.getDedupeKey("dk-1")
        assertNotNull(loaded)
        assertEquals(false, loaded!!.publicationUncertain)
    }
}