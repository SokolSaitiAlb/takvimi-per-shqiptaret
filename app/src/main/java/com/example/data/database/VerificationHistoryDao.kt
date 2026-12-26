package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface VerificationHistoryDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvent(event: VerificationHistoryEntity)

    @Query("SELECT * FROM verification_history WHERE contentId = :contentId AND contentType = :contentType ORDER BY timestamp DESC")
    suspend fun getEventsForContent(contentId: String, contentType: String): List<VerificationHistoryEntity>

    @Query("SELECT * FROM verification_history WHERE eventId = :eventId")
    suspend fun getEventById(eventId: String): VerificationHistoryEntity?

    @Query("SELECT COUNT(*) FROM verification_history WHERE eventId = :eventId")
    suspend fun eventExists(eventId: String): Int

    @Query("SELECT * FROM verification_history WHERE idempotencyKey = :key LIMIT 1")
    suspend fun getEventByIdempotencyKey(key: String): VerificationHistoryEntity?

    @Query("SELECT * FROM verification_history ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentEvents(limit: Int = 50): List<VerificationHistoryEntity>

    // NO UPDATE OR DELETE METHODS — append-only by design
    // Immutability is enforced by repository encapsulation and (future) SQLite triggers
}