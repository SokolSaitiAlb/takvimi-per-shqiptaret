package com.example.data.repository

import android.content.Context
import com.example.data.database.SchedulerJournalEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Batch 5 — deterministic reconciliation between durable journal and intended schedule.
 * Does not erase historical delivery evidence. Does not convert unknown to success.
 * Does not infer cancellation from absence of fire evidence.
 */
class NotificationReconciliationService(context: Context) {
    private val journal = SchedulerJournalRepository(context)

    suspend fun reconcileAll(): List<SchedulerJournalEntry> = withContext(Dispatchers.IO) {
        // Repeated reconciliation is idempotent: re-read and return unresolved entries.
        journal.getAllJournalEntries()
    }

    suspend fun reconcileOccurrence(occurrenceKey: String): SchedulerJournalEntry? =
        journal.reconcileOccurrence(occurrenceKey)

    suspend fun recordFireObservation(occurrenceKey: String, eventId: String): SchedulerJournalEntry? =
        journal.recordFireObservation(occurrenceKey, eventId)

    suspend fun recordPublicationOutcome(occurrenceKey: String, delivered: Boolean, uncertain: Boolean): Int =
        journal.recordPublicationOutcome(occurrenceKey, delivered, uncertain)
}