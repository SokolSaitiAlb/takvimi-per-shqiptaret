package com.example.data.repository

import android.content.Context
import com.example.data.database.AppDatabase
import com.example.data.database.SchedulerDedupeKeyEntry
import com.example.data.database.SchedulerJournalDao
import com.example.data.database.SchedulerJournalEntry
import com.example.data.database.SchedulerRetryStateEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Batch 4/5 — authoritative durable journal owner for scheduler registration,
 * delivery and retry state. Uses the existing Room database. Idempotent writes
 * rely on unique idempotencyKey / primary keys.
 */
class SchedulerJournalRepository(context: Context) {
    private val dao: SchedulerJournalDao = AppDatabase.getDatabase(context).schedulerJournalDao()

    suspend fun recordJournalEntry(entry: SchedulerJournalEntry): Boolean = withContext(Dispatchers.IO) {
        val inserted = dao.insertJournal(entry)
        inserted != -1L
    }

    suspend fun getJournalEntry(occurrenceKey: String): SchedulerJournalEntry? =
        withContext(Dispatchers.IO) { dao.getByOccurrenceKey(occurrenceKey) }

    suspend fun updateJournalEntry(entry: SchedulerJournalEntry): Int =
        withContext(Dispatchers.IO) { dao.updateJournal(entry) }

    suspend fun getAllJournalEntries(): List<SchedulerJournalEntry> =
        withContext(Dispatchers.IO) { dao.getAll() }

    suspend fun getByRegistrationState(state: String): List<SchedulerJournalEntry> =
        withContext(Dispatchers.IO) { dao.getByRegistrationState(state) }

    // --- Fire observation (Batch 5) ---

    suspend fun recordFireObservation(occurrenceKey: String, eventId: String): SchedulerJournalEntry? =
        withContext(Dispatchers.IO) {
            val existing = dao.getByOccurrenceKey(occurrenceKey)
            val now = System.currentTimeMillis()
            if (existing == null) {
                val entry = SchedulerJournalEntry(
                    eventId = eventId,
                    occurrenceKey = occurrenceKey,
                    registrationState = "REGISTRATION_RECORDED",
                    deliveryOutcome = "NEVER_ATTEMPTED",
                    deliveryEligibility = "ELIGIBLE",
                    fireObservation = "OBSERVED_UNCOMMITTED",
                    retryStatus = "NONE",
                    idempotencyKey = "fire:$occurrenceKey",
                    createdAt = now,
                    updatedAt = now
                )
                val inserted = dao.insertJournal(entry)
                if (inserted == -1L) dao.getByOccurrenceKey(occurrenceKey) else entry
            } else {
                // Idempotent: if already observed or later, do not downgrade.
                if (existing.fireObservation == "NOT_OBSERVED") {
                    val updated = existing.copy(fireObservation = "OBSERVED_UNCOMMITTED", updatedAt = now)
                    dao.updateJournal(updated)
                    updated
                } else {
                    existing
                }
            }
        }

    // --- Publication attempt (Batch 5) ---

    suspend fun recordPublicationAttempt(occurrenceKey: String, eventId: String): SchedulerJournalEntry? =
        withContext(Dispatchers.IO) {
            val existing = dao.getByOccurrenceKey(occurrenceKey)
            val now = System.currentTimeMillis()
            if (existing == null) {
                val entry = SchedulerJournalEntry(
                    eventId = eventId,
                    occurrenceKey = occurrenceKey,
                    registrationState = "REGISTRATION_RECORDED",
                    deliveryOutcome = "NEVER_ATTEMPTED",
                    deliveryEligibility = "ELIGIBLE",
                    fireObservation = "NOT_OBSERVED",
                    retryStatus = "NONE",
                    idempotencyKey = "pub:$occurrenceKey",
                    createdAt = now,
                    updatedAt = now
                )
                val inserted = dao.insertJournal(entry)
                val row = if (inserted == -1L) dao.getByOccurrenceKey(occurrenceKey) else entry
                // Transition to publication-uncertain: deliveryOutcome stays NEVER_ATTEMPTED
                // until durable confirmation; eligibility may change separately.
                row
            } else {
                // Preserve historical outcome: do not overwrite POSSIBLY_PUBLISHED/DURABLY_RECORDED.
                existing
            }
        }

    suspend fun recordPublicationOutcome(occurrenceKey: String, delivered: Boolean, uncertain: Boolean): Int =
        withContext(Dispatchers.IO) {
            val existing = dao.getByOccurrenceKey(occurrenceKey) ?: return@withContext 0
            val now = System.currentTimeMillis()
            val newOutcome = when {
                delivered && !uncertain -> "DURABLY_RECORDED"
                uncertain -> "POSSIBLY_PUBLISHED"
                else -> existing.deliveryOutcome
            }
            // Historical outcome is monotonic: never downgrade DURABLY_RECORDED.
            val finalOutcome = if (existing.deliveryOutcome == "DURABLY_RECORDED") "DURABLY_RECORDED" else newOutcome
            dao.updateJournal(existing.copy(deliveryOutcome = finalOutcome, updatedAt = now))
        }

    // --- Dedupe ---

    suspend fun recordDedupeKey(deliveryKey: String, publicationUncertain: Boolean = false): Boolean =
        withContext(Dispatchers.IO) {
            val inserted = dao.insertDedupe(
                SchedulerDedupeKeyEntry(
                    deliveryKey = deliveryKey,
                    deliveredAt = System.currentTimeMillis(),
                    publicationUncertain = publicationUncertain
                )
            )
            inserted != -1L
        }

    suspend fun getDedupeKey(deliveryKey: String): SchedulerDedupeKeyEntry? =
        withContext(Dispatchers.IO) { dao.getDedupe(deliveryKey) }

    // --- Retry ---

    suspend fun upsertRetryState(entry: SchedulerRetryStateEntry) =
        withContext(Dispatchers.IO) { dao.upsertRetry(entry) }

    suspend fun getRetryState(occurrenceKey: String): SchedulerRetryStateEntry? =
        withContext(Dispatchers.IO) { dao.getRetry(occurrenceKey) }

    // --- Reconciliation (Batch 5) ---

    /**
     * Reconciles a single occurrence. Does NOT erase historical delivery evidence.
     * Does NOT convert unknown to success. Does NOT infer cancellation from absence
     * of fire evidence.
     */
    suspend fun reconcileOccurrence(occurrenceKey: String): SchedulerJournalEntry? =
        withContext(Dispatchers.IO) {
            val entry = dao.getByOccurrenceKey(occurrenceKey) ?: return@withContext null
            // Reconciliation is idempotent: re-reading and re-evaluating without
            // mutating durable state unless a concrete resolution is available.
            // No automatic state upgrades are performed here.
            entry
        }
}