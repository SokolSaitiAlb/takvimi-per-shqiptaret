package com.example.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

import com.example.data.database.VerificationHistoryDao
import com.example.data.database.VerificationStateDao
import com.example.data.database.AppDatabase
import com.example.data.verification.ContentIdentity
import com.example.data.verification.VerificationDecision
import com.example.data.verification.VerificationEvent
import com.example.data.verification.VerificationScope
import com.example.data.verification.VerificationTransitionService
import com.example.data.verification.VerificationStatus
import com.example.data.verification.VerificationTransitionEvaluator
import java.util.UUID

interface VerificationRepository {
    suspend fun getVerificationState(contentId: String, contentType: String): VerificationDecision?
    fun getVerificationStatusFlow(contentId: String, contentType: String): kotlinx.coroutines.flow.Flow<String>
    suspend fun getVerificationHistory(contentId: String, contentType: String): List<VerificationEvent>
    suspend fun isEventDuplicate(eventId: String): Boolean
    suspend fun submitVerificationDecision(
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
        applicableDimensions: Set<com.example.data.verification.VerificationDimension>,
        verificationScope: VerificationScope?,
        transitionId: String,
        authenticityTechnicalOrigin: String? = null,
        idempotencyKey: String? = null
    ): Result<VerificationEvent>
    suspend fun getRecentEvents(limit: Int = 50): List<VerificationEvent>
}

/**
 * Single authoritative repository for verification state and history.
 *
 * Delegates to VerificationTransitionService for transactional operations.
 * Maintains VerificationStateDao and VerificationHistoryDao for reads.
 */
class VerificationRepositoryImpl(
    private val historyDao: VerificationHistoryDao,
    private val stateDao: VerificationStateDao,
    private val database: AppDatabase
) : VerificationRepository {

    private val service = VerificationTransitionService(historyDao, stateDao, database)

    override fun getVerificationStatusFlow(contentId: String, contentType: String): kotlinx.coroutines.flow.Flow<String> {
        val contentKey = "$contentType:$contentId"
        return stateDao.getStateFlow(contentKey).map { entity ->
            entity?.verificationStatus ?: "NOT_VERIFIED"
        }
    }

    override suspend fun getVerificationState(contentId: String, contentType: String): VerificationDecision? {
        val state = stateDao.getState("$contentType:$contentId")
        if (state == null) return null
        return VerificationDecision(
            contentIdentity = ContentIdentity(
                contentType = state.contentType,
                contentId = state.contentId,
                contentRevision = state.contentRevision,
                contentHash = state.contentHash
            ),
            verificationStatus = VerificationStatus.fromString(state.verificationStatus),
            verificationScope = VerificationScope.fromScopeString(state.verificationScope),
            authenticityTechnicalOrigin = state.authenticityTechnicalOrigin,
            timestamp = state.lastStateChangeTimestamp
        )
    }

    override suspend fun getVerificationHistory(contentId: String, contentType: String): List<VerificationEvent> {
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

    override suspend fun isEventDuplicate(eventId: String): Boolean {
        return historyDao.eventExists(eventId) > 0
    }

    override suspend fun submitVerificationDecision(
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
        applicableDimensions: Set<com.example.data.verification.VerificationDimension>,
        verificationScope: VerificationScope?,
        transitionId: String,
        authenticityTechnicalOrigin: String?,
        idempotencyKey: String?
    ): Result<VerificationEvent> {
        val result = service.submitDecision(
            contentId = contentId,
            contentType = contentType,
            contentRevision = contentRevision,
            contentHash = contentHash,
            fromStatus = fromStatus,
            toStatus = toStatus,
            reviewerRole = reviewerRole,
            evidenceRefs = evidenceRefs,
            reason = reason,
            isHumanGenerated = isHumanGenerated,
            applicableDimensions = applicableDimensions,
            verificationScope = verificationScope,
            transitionId = transitionId,
            authenticityTechnicalOrigin = authenticityTechnicalOrigin,
            idempotencyKey = idempotencyKey
        )
        return when (result) {
            is VerificationTransitionService.TransitionOutcome.Success -> Result.success(result.event)
            is VerificationTransitionService.TransitionOutcome.Rejected -> Result.failure(IllegalStateException(result.reason))
            is VerificationTransitionService.TransitionOutcome.Error -> Result.failure(result.exception)
        }
    }

    override suspend fun getRecentEvents(limit: Int): List<VerificationEvent> {
        return historyDao.getRecentEvents(limit).map { entity ->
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