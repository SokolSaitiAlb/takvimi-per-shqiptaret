package com.example.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update

@Dao
interface SchedulerJournalDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertJournal(entry: SchedulerJournalEntry): Long

    @Update
    suspend fun updateJournal(entry: SchedulerJournalEntry): Int

    @Query("SELECT * FROM scheduler_journal WHERE occurrenceKey = :key LIMIT 1")
    suspend fun getByOccurrenceKey(key: String): SchedulerJournalEntry?

    @Query("SELECT * FROM scheduler_journal WHERE eventId = :eventId")
    suspend fun getByEventId(eventId: String): List<SchedulerJournalEntry>

    @Query("SELECT * FROM scheduler_journal WHERE registrationState = :state")
    suspend fun getByRegistrationState(state: String): List<SchedulerJournalEntry>

    @Query("SELECT * FROM scheduler_journal")
    suspend fun getAll(): List<SchedulerJournalEntry>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDedupe(entry: SchedulerDedupeKeyEntry): Long

    @Query("SELECT * FROM scheduler_dedupe_keys WHERE deliveryKey = :key LIMIT 1")
    suspend fun getDedupe(key: String): SchedulerDedupeKeyEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRetry(entry: SchedulerRetryStateEntry)

    @Query("SELECT * FROM scheduler_retry_state WHERE occurrenceKey = :key LIMIT 1")
    suspend fun getRetry(key: String): SchedulerRetryStateEntry?
}