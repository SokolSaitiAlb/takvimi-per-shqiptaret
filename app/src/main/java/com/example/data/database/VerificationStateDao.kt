package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface VerificationStateDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun upsertState(state: VerificationStateEntity)

    @Query("UPDATE verification_state SET " +
        "contentRevision = :newRevision, " +
        "contentHash = :newHash, " +
        "verificationStatus = :newStatus, " +
        "verificationScope = :newScope, " +
        "authenticityTechnicalOrigin = :newOrigin, " +
        "latestEventId = :newEventId, " +
        "lastStateChangeTimestamp = :newTimestamp, " +
        "reviewerRole = :newReviewerRole " +
        "WHERE contentKey = :contentKey " +
        "AND contentRevision = :expectedRevision " +
        "AND contentHash = :expectedHash " +
        "AND verificationStatus = :expectedStatus")
    suspend fun conditionalUpdateState(
        contentKey: String,
        expectedRevision: Int,
        expectedHash: String,
        expectedStatus: String,
        newRevision: Int,
        newHash: String,
        newStatus: String,
        newScope: String?,
        newOrigin: String?,
        newEventId: String?,
        newTimestamp: Long,
        newReviewerRole: String?
    ): Int

    @Query("SELECT * FROM verification_state WHERE contentKey = :contentKey")
    suspend fun getState(contentKey: String): VerificationStateEntity?

    @Query("SELECT * FROM verification_state WHERE contentKey = :contentKey")
    fun getStateFlow(contentKey: String): kotlinx.coroutines.flow.Flow<VerificationStateEntity?>

    @Query("SELECT * FROM verification_state WHERE contentType = :contentType")
    suspend fun getStatesByType(contentType: String): List<VerificationStateEntity>

    @Query("SELECT * FROM verification_state WHERE verificationStatus = :status")
    suspend fun getStatesByStatus(status: String): List<VerificationStateEntity>

    @Query("SELECT COUNT(*) FROM verification_state WHERE contentKey = :contentKey")
    suspend fun stateExists(contentKey: String): Int

    // NO DELETE METHOD — state is only updated, not deleted
    // Deletion of content should be handled by the application layer
}