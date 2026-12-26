package com.example.data.verification

import com.example.data.database.AppDatabase
import com.example.data.database.VerificationHistoryDao
import com.example.data.database.VerificationHistoryEntity
import com.example.data.database.VerificationStateDao
import com.example.data.database.VerificationStateEntity
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Verification transition service.
 *
 * SINGLE AUTHORITATIVE PATH for verification state changes.
 *
 * Coordinates current-state projection and history event persistence atomically.
 * Uses Room transaction to ensure all-or-nothing updates.
 *
 * State source of truth: verification_state table (current state).
 * History: verification_history table (append-only audit log).
 */
class VerificationTransitionService(
    private val historyDao: VerificationHistoryDao,
    private val stateDao: VerificationStateDao,
    private val database: AppDatabase
) {

    /**
     * Result of a verification transition attempt.
     */
    sealed class TransitionOutcome {
        data class Success(val event: VerificationEvent) : TransitionOutcome()
        data class Rejected(val reason: String, val transitionId: String? = null) : TransitionOutcome()
        data class Error(val exception: Exception) : TransitionOutcome()
    }

    /**
     * CANONICAL PAYLOAD IDENTITY for idempotency:
     * A submission is identified by (contentRevision, contentHash, toStatus).
     * Same idempotency key + same (contentRevision, contentHash, toStatus) => return
     * the original result without duplicate history.
     * Same idempotency key + different (contentRevision, contentHash, toStatus) =>
     * deterministic conflict (Rejected).
     * Different keys => independent submissions subject to valid transition rules.
     */
    private fun payloadMatches(
        existing: com.example.data.database.VerificationHistoryEntity,
        contentRevision: Int,
        contentHash: String,
        toStatus: VerificationStatus
    ): Boolean =
        existing.contentRevision == contentRevision &&
            existing.contentHash == contentHash &&
            existing.toStatus == toStatus.value

    /**
     * Submit a verification decision.
     *
     * ALL validation and persistence occurs inside a single Room transaction.
     * If any step fails, the entire transaction rolls back.
     *
     * Concurrency strategy:
     *   - Idempotency key check + state load happen inside the transaction, so
     *     they observe a committed snapshot.
     *   - Idempotency key has a UNIQUE index; a race between two transactions
     *     inserting the same key is caught and resolved (original or conflict).
     *   - State update uses conditionalUpdateState (WHERE expectedRevision AND
     *     expectedHash AND expectedStatus); 0 affected rows => concurrent
     *     modification => throw to roll back (no partial write).
     *   - Different keys targeting the same state are serialized by SQLite;
     *     the second sees the first's committed state and is rejected by the
     *     fromStatus / staleness checks.
     *
     * @param idempotencyKey Optional caller-supplied key for idempotent submission.
     */
    suspend fun submitDecision(
        contentId: String,
        contentType: String,
        contentRevision: Int,
        contentHash: String,
        fromStatus: VerificationStatus,
        toStatus: VerificationStatus,
        reviewerRole: String,
        evidenceRefs: List<String>?,
        reason: String?,
        isHumanGenerated: Boolean,
        applicableDimensions: Set<VerificationDimension>,
        verificationScope: VerificationScope?,
        transitionId: String,
        authenticityTechnicalOrigin: String? = null,
        idempotencyKey: String? = null
    ): TransitionOutcome = withContext(Dispatchers.IO) {
        return@withContext try {
            database.withTransaction {
                // 1. Check idempotency key FIRST (before any validation)
                if (idempotencyKey != null && idempotencyKey.isNotBlank()) {
                    val existingEvent = historyDao.getEventByIdempotencyKey(idempotencyKey)
                    if (existingEvent != null) {
                        // Check if payload matches (canonical identity)
                        if (payloadMatches(existingEvent, contentRevision, contentHash, toStatus)) {
                            // Same key + same payload => return original result (idempotent)
                            val originalEvent = VerificationEvent(
                                eventId = existingEvent.eventId,
                                contentIdentity = ContentIdentity(
                                    contentType = existingEvent.contentType,
                                    contentId = existingEvent.contentId,
                                    contentRevision = existingEvent.contentRevision,
                                    contentHash = existingEvent.contentHash
                                ),
                                fromStatus = VerificationStatus.fromString(existingEvent.fromStatus),
                                toStatus = VerificationStatus.fromString(existingEvent.toStatus),
                                timestamp = existingEvent.timestamp,
                                reviewerRole = existingEvent.reviewerRole,
                                verificationScope = VerificationScope.fromScopeString(existingEvent.verificationScope),
                                evidenceRefs = existingEvent.evidenceRefs?.split(",")?.filter { it.isNotBlank() },
                                reason = existingEvent.reason,
                                transitionId = existingEvent.transitionId,
                                isHumanGenerated = existingEvent.isHumanGenerated,
                                supersedesEventId = existingEvent.supersedesEventId
                            )
                            return@withTransaction TransitionOutcome.Success(originalEvent)
                        } else {
                            // Same key + different payload => conflict
                            return@withTransaction TransitionOutcome.Rejected(
                                reason = "Idempotency conflict: same key, different payload",
                                transitionId = transitionId
                            )
                        }
                    }
                }

                // 2. Load current state from verification_state table (inside transaction)
                val contentKey = "$contentType:$contentId"
                val currentStateEntity = stateDao.getState(contentKey)
                val currentState = if (currentStateEntity != null) {
                    VerificationStatus.fromString(currentStateEntity.verificationStatus)
                } else {
                    VerificationStatus.NOT_VERIFIED
                }

                // 3. Validate fromStatus matches current state
                if (currentState != fromStatus) {
                    return@withTransaction TransitionOutcome.Rejected(
                        reason = "Stale state: current is $currentState, expected $fromStatus",
                        transitionId = transitionId
                    )
                }

                // 4. Validate transition
                val transitionResult = VerificationTransitionEvaluator.evaluate(
                    fromStatus = fromStatus,
                    toStatus = toStatus,
                    scope = verificationScope,
                    applicableDimensions = applicableDimensions,
                    hasQualifiedReviewer = reviewerRole == "qualified_reviewer" || reviewerRole == "owner",
                    hasEvidence = !evidenceRefs.isNullOrEmpty() || toStatus == VerificationStatus.NOT_VERIFIED || toStatus == VerificationStatus.DEFERRED,
                    reason = reason,
                    isHumanGenerated = isHumanGenerated
                )

                if (!transitionResult.allowed) {
                    return@withTransaction TransitionOutcome.Rejected(
                        reason = transitionResult.reason,
                        transitionId = transitionId
                    )
                }

                // 5. Check content revision staleness
                if (currentStateEntity != null) {
                    if (currentStateEntity.contentRevision != contentRevision ||
                        currentStateEntity.contentHash != contentHash) {
                        return@withTransaction TransitionOutcome.Rejected(
                            reason = "Stale content revision: content has changed since last review",
                            transitionId = transitionId
                        )
                    }
                }

                // 6. Create and persist event
                val eventId = java.util.UUID.randomUUID().toString()
                val event = VerificationEvent(
                    eventId = eventId,
                    contentIdentity = ContentIdentity(
                        contentType = contentType,
                        contentId = contentId,
                        contentRevision = contentRevision,
                        contentHash = contentHash
                    ),
                    fromStatus = fromStatus,
                    toStatus = toStatus,
                    timestamp = System.currentTimeMillis(),
                    reviewerRole = reviewerRole,
                    verificationScope = verificationScope,
                    evidenceRefs = evidenceRefs,
                    reason = reason,
                    transitionId = transitionId,
                    isHumanGenerated = isHumanGenerated,
                    supersedesEventId = null
                )

                val entity = VerificationHistoryEntity(
                    eventId = event.eventId,
                    contentId = event.contentIdentity.contentId,
                    contentType = event.contentIdentity.contentType,
                    contentRevision = event.contentIdentity.contentRevision,
                    contentHash = event.contentIdentity.contentHash,
                    fromStatus = event.fromStatus.value,
                    toStatus = event.toStatus.value,
                    timestamp = event.timestamp,
                    reviewerRole = event.reviewerRole,
                    verificationScope = event.verificationScope?.toScopeString(),
                    evidenceRefs = event.evidenceRefs?.joinToString(","),
                    reason = event.reason,
                    transitionId = event.transitionId,
                    isHumanGenerated = event.isHumanGenerated,
                    supersedesEventId = event.supersedesEventId,
                    idempotencyKey = idempotencyKey
                )

                // 7. Atomic persist.
                //    State update FIRST, then history insert. This ordering lets
                //    concurrent state modifications be rejected cleanly (no writes
                //    yet) before any history insert. Idempotency-key race on the
                //    history insert (rare) rolls back the state update via throw.
                if (currentStateEntity != null) {
                    val rowsUpdated = stateDao.conditionalUpdateState(
                        contentKey = event.contentIdentity.compositeKey(),
                        expectedRevision = contentRevision,
                        expectedHash = contentHash,
                        expectedStatus = fromStatus.value,
                        newRevision = event.contentIdentity.contentRevision,
                        newHash = event.contentIdentity.contentHash,
                        newStatus = event.toStatus.value,
                        newScope = event.verificationScope?.toScopeString(),
                        newOrigin = authenticityTechnicalOrigin,
                        newEventId = event.eventId,
                        newTimestamp = event.timestamp,
                        newReviewerRole = event.reviewerRole
                    )
                    // Concurrent modification: another transaction changed state first.
                    if (rowsUpdated == 0) {
                        return@withTransaction TransitionOutcome.Rejected(
                            reason = "Concurrent modification: state was updated by another transaction",
                            transitionId = transitionId
                        )
                    }
                } else {
                    try {
                        stateDao.upsertState(
                            VerificationStateEntity(
                                contentKey = event.contentIdentity.compositeKey(),
                                contentType = event.contentIdentity.contentType,
                                contentId = event.contentIdentity.contentId,
                                contentRevision = event.contentIdentity.contentRevision,
                                contentHash = event.contentIdentity.contentHash,
                                verificationStatus = event.toStatus.value,
                                verificationScope = event.verificationScope?.toScopeString(),
                                authenticityTechnicalOrigin = authenticityTechnicalOrigin,
                                latestEventId = event.eventId,
                                lastStateChangeTimestamp = event.timestamp,
                                reviewerRole = event.reviewerRole
                            )
                        )
                    } catch (e: Exception) {
                        // Race: another transaction created the state first.
                        return@withTransaction TransitionOutcome.Rejected(
                            reason = "Concurrent modification: state was created by another transaction",
                            transitionId = transitionId
                        )
                    }
                }

                // History insert (idempotency-key UNIQUE constraint may race).
                try {
                    historyDao.insertEvent(entity)
                } catch (e: Exception) {
                    if (idempotencyKey != null && idempotencyKey.isNotBlank()) {
                        val raced = historyDao.getEventByIdempotencyKey(idempotencyKey)
                        if (raced != null) {
                            if (payloadMatches(raced, contentRevision, contentHash, toStatus)) {
                                val originalEvent = VerificationEvent(
                                    eventId = raced.eventId,
                                    contentIdentity = ContentIdentity(
                                        contentType = raced.contentType,
                                        contentId = raced.contentId,
                                        contentRevision = raced.contentRevision,
                                        contentHash = raced.contentHash
                                    ),
                                    fromStatus = VerificationStatus.fromString(raced.fromStatus),
                                    toStatus = VerificationStatus.fromString(raced.toStatus),
                                    timestamp = raced.timestamp,
                                    reviewerRole = raced.reviewerRole,
                                    verificationScope = VerificationScope.fromScopeString(raced.verificationScope),
                                    evidenceRefs = raced.evidenceRefs?.split(",")?.filter { it.isNotBlank() },
                                    reason = raced.reason,
                                    transitionId = raced.transitionId,
                                    isHumanGenerated = raced.isHumanGenerated,
                                    supersedesEventId = raced.supersedesEventId
                                )
                                // State already updated above; idempotency race means
                                // another transaction won. Roll back state update by
                                // throwing to avoid partial write.
                                throw IllegalStateException("Idempotency race: state rolled back")
                            } else {
                                throw IllegalStateException("Idempotency conflict: state rolled back")
                            }
                        }
                    }
                    throw e
                }

                TransitionOutcome.Success(event)
            }
        } catch (e: Exception) {
            TransitionOutcome.Error(e)
        }
    }

    /**
     * Get the current verification status for a content item.
     * Reads from verification_state table (authoritative source of truth).
     */
    suspend fun getCurrentStatus(contentId: String, contentType: String): VerificationStatus {
        val state = stateDao.getState("$contentType:$contentId")
        return if (state != null) {
            VerificationStatus.fromString(state.verificationStatus)
        } else {
            VerificationStatus.NOT_VERIFIED
        }
    }

    /**
     * Get the current verification scope for a content item.
     * Reads from verification_state table (authoritative source of truth).
     */
    suspend fun getCurrentScope(contentId: String, contentType: String): VerificationScope? {
        val state = stateDao.getState("$contentType:$contentId")
        return if (state != null) {
            VerificationScope.fromScopeString(state.verificationScope)
        } else {
            null
        }
    }

    /**
     * Get the current verification state entity for a content item.
     */
    suspend fun getCurrentStateEntity(contentId: String, contentType: String): VerificationStateEntity? {
        return stateDao.getState("$contentType:$contentId")
    }

    /**
     * Get verification history for a content item.
     * Reads from verification_history table (append-only audit log).
     */
    suspend fun getVerificationHistory(contentId: String, contentType: String): List<VerificationEvent> {
        return historyDao.getEventsForContent(contentId, contentType).map { entity ->
            VerificationEvent(
                eventId = entity.eventId,
                contentIdentity = ContentIdentity(
                    contentType = entity.contentType,
                    contentId = entity.contentId,
                    contentRevision = entity.contentRevision,
                    contentHash = entity.contentHash
                ),
                fromStatus = VerificationStatus.fromString(entity.fromStatus),
                toStatus = VerificationStatus.fromString(entity.toStatus),
                timestamp = entity.timestamp,
                reviewerRole = entity.reviewerRole,
                verificationScope = VerificationScope.fromScopeString(entity.verificationScope),
                evidenceRefs = entity.evidenceRefs?.split(",")?.filter { it.isNotBlank() },
                reason = entity.reason,
                transitionId = entity.transitionId,
                isHumanGenerated = entity.isHumanGenerated,
                supersedesEventId = entity.supersedesEventId
            )
        }
    }
}
