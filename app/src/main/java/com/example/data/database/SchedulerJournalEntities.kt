package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Batch 4 — durable journal entry for scheduler registration/delivery/retry state.
 *
 * One row per canonical occurrence (eventId + occurrenceKey). Idempotent writes use
 * the unique idempotencyKey. Historical evidence is never erased by later
 * eligibility changes (see deliveryOutcome / publicationUncertain).
 */
@Entity(
    tableName = "scheduler_journal",
    indices = [androidx.room.Index(value = ["idempotencyKey"], unique = true)]
)
data class SchedulerJournalEntry(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    /** Canonical event identity. */
    val eventId: String,
    /** eventId + occurrence date + trigger window. */
    val occurrenceKey: String,
    /** Registration outcome: NOT_SCHEDULED/INTENT_WRITTEN/SET_CALL_MAY_HAVE_STARTED/REGISTRATION_RECORDED/REGISTRATION_UNCERTAIN */
    val registrationState: String,
    /** Historical delivery outcome: NEVER_ATTEMPTED/POSSIBLY_PUBLISHED/DURABLY_RECORDED/CONFIRMED_DUPLICATE/UNRESOLVED */
    val deliveryOutcome: String,
    /** Current delivery eligibility: ELIGIBLE/INELIGIBLE_INVALID/INELIGIBLE_EXPIRED/INELIGIBLE_SETTINGS/INELIGIBLE_PERMISSION/BLOCKED_RECONCILIATION */
    val deliveryEligibility: String,
    /** Fire observation: NOT_OBSERVED/OBSERVED_UNCOMMITTED/DURABLY_RECORDED */
    val fireObservation: String,
    /** Retry status: NONE/ELIGIBLE/RESERVED/EXECUTING/UNCERTAIN/SUCCEEDED/FAILED/EXHAUSTED/RECONCILIATION_REQUIRED */
    val retryStatus: String,
    /** Monotonic attempt count. */
    val attemptCount: Int = 0,
    /** Approved maximum (null = unconfigured). */
    val approvedMaxAttempts: Int? = null,
    /** Idempotency key for the whole occurrence. */
    val idempotencyKey: String,
    /** Schema version for migration safety. */
    val schemaVersion: Int = 1,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "scheduler_dedupe_keys", primaryKeys = ["deliveryKey"])
data class SchedulerDedupeKeyEntry(
    val deliveryKey: String,
    val deliveredAt: Long,
    val publicationUncertain: Boolean = false
)

@Entity(tableName = "scheduler_retry_state", primaryKeys = ["occurrenceKey"])
data class SchedulerRetryStateEntry(
    val occurrenceKey: String,
    val eventId: String,
    val attemptCount: Int = 0,
    val approvedMaxAttempts: Int? = null,
    val retryStatus: String,
    val lastAttemptAt: Long? = null,
    val attemptIdentity: String? = null
)