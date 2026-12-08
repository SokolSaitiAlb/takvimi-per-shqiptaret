package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Batch 6 — retry execution owner. Uses the durable retry state and journal.
 * Does not implement an unapproved retry policy: if approvedMaxAttempts is null,
 * retry is BLOCKED (PRODUCT DECISION REQUIRED).
 */
class RetryExecutionService(context: Context) {
    private val journal = SchedulerJournalRepository(context)
    private val scheduler = com.example.data.notifications.AppNotificationScheduler(context)

    suspend fun executeRetryIfEligible(occurrenceKey: String): String = withContext(Dispatchers.IO) {
        val retry = journal.getRetryState(occurrenceKey)
            ?: return@withContext "NO_RETRY_STATE"
        val max = retry.approvedMaxAttempts
        if (max == null) {
            // Unconfigured policy — blocked, not executed.
            journal.upsertRetryState(retry.copy(retryStatus = "BLOCKED_UNCONFIGURED"))
            return@withContext "BLOCKED_PRODUCT_DECISION_REQUIRED"
        }
        if (retry.attemptCount >= max) {
            journal.upsertRetryState(retry.copy(retryStatus = "EXHAUSTED"))
            return@withContext "EXHAUSTED"
        }
        // Reserved attempt.
        val attemptIdentity = "${occurrenceKey}:${retry.attemptCount + 1}"
        journal.upsertRetryState(
            retry.copy(
                attemptCount = retry.attemptCount + 1,
                retryStatus = "EXECUTING",
                lastAttemptAt = System.currentTimeMillis(),
                attemptIdentity = attemptIdentity
            )
        )
        // Execution is best-effort; outcome recorded by caller/reconciliation.
        "RESERVED:$attemptIdentity"
    }
}