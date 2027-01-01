package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBookmarkForRestore(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Int)

    @Query("DELETE FROM bookmarks WHERE type = :type AND referenceId = :refId")
    suspend fun deleteBookmarkByRef(type: String, refId: String)

    @Transaction
    suspend fun replaceLastReadBookmark(bookmark: BookmarkEntity) {
        deleteBookmarkByRef(bookmark.type, bookmark.referenceId)
        insertBookmark(bookmark)
    }

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE type = :type AND referenceId = :refId)")
    suspend fun isBookmarkExists(type: String, refId: String): Boolean

    @Query("SELECT * FROM favorites ORDER BY timestamp DESC")
    fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFavoriteForRestore(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteFavoriteById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :id)")
    suspend fun isFavoriteExists(id: String): Boolean

    @Query("SELECT * FROM dhikr_sessions")
    fun getAllDhikrSessions(): Flow<List<DhikrSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrSession(session: DhikrSessionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDhikrSessionForRestore(session: DhikrSessionEntity)

    @Query("SELECT * FROM dhikr_sessions WHERE dhikrId = :dhikrId")
    suspend fun getDhikrSessionById(dhikrId: String): DhikrSessionEntity?

    @Transaction
    suspend fun atomicIncrementDhikrSession(dhikrId: String, amount: Int, target: Int): DhikrIncrementResult {
        val existing = getDhikrSessionById(dhikrId)
        val previousCount = existing?.count ?: 0
        val effectiveTarget = existing?.target ?: target
        if (amount <= 0 || effectiveTarget <= 0 || previousCount >= effectiveTarget) {
            return DhikrIncrementResult(dhikrId, previousCount, previousCount, effectiveTarget, false)
        }
        val newCount = (previousCount + amount).coerceAtMost(effectiveTarget)
        insertDhikrSession(
            DhikrSessionEntity(
                dhikrId = dhikrId,
                count = newCount,
                target = effectiveTarget,
                isCustom = existing?.isCustom ?: false,
                orderIndex = existing?.orderIndex ?: 0,
                timestamp = System.currentTimeMillis()
            )
        )
        val completed = previousCount < effectiveTarget && newCount == effectiveTarget
        return DhikrIncrementResult(dhikrId, previousCount, newCount, effectiveTarget, completed)
    }

    @Transaction
    suspend fun atomicIncrementDhikrSessionWithStats(
        dhikrId: String,
        amount: Int,
        target: Int,
        dateLabel: String,
        syncStats: Boolean
    ): DhikrIncrementResult {
        val result = atomicIncrementDhikrSession(dhikrId, amount, target)
        val actualAmount = result.newCount - result.previousCount
        if (syncStats && actualAmount > 0) {
            val existingStats = getDhikrStatistics(dateLabel)
            val newStats = existingStats?.copy(
                totalCount = existingStats.totalCount + actualAmount,
                activeTimeMs = existingStats.activeTimeMs + 500L
            ) ?: DhikrStatisticsEntity(
                dateLabel = dateLabel,
                totalCount = actualAmount,
                sessionCount = 1,
                activeTimeMs = 500L
            )
            insertDhikrStatistics(newStats)
        }
        return result
    }

    @Transaction
    suspend fun atomicDecrementDhikrSession(dhikrId: String) {
        val currentSession = getDhikrSessionById(dhikrId) ?: return
        insertDhikrSession(
            currentSession.copy(
                count = (currentSession.count - 1).coerceAtLeast(0),
                timestamp = System.currentTimeMillis()
            )
        )
    }

    @Transaction
    suspend fun atomicResetDhikrSession(dhikrId: String) {
        val currentSession = getDhikrSessionById(dhikrId)
        insertDhikrSession(
            DhikrSessionEntity(
                dhikrId = dhikrId,
                count = 0,
                target = currentSession?.target ?: 33,
                isCustom = currentSession?.isCustom ?: false,
                orderIndex = currentSession?.orderIndex ?: 0,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    @Query("SELECT * FROM custom_dhikrs ORDER BY timestamp DESC")
    fun getAllCustomDhikrs(): Flow<List<CustomDhikrEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomDhikr(customDhikr: CustomDhikrEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCustomDhikrForRestore(customDhikr: CustomDhikrEntity)

    @Query("DELETE FROM custom_dhikrs WHERE id = :id")
    suspend fun deleteCustomDhikrById(id: String)

    @Query("DELETE FROM dhikr_sessions WHERE dhikrId = :dhikrId")
    suspend fun deleteDhikrSessionById(dhikrId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrHistory(history: DhikrHistoryEntity)

    @Query("SELECT * FROM dhikr_history ORDER BY timestamp DESC")
    fun getAllDhikrHistory(): Flow<List<DhikrHistoryEntity>>

    @Query("SELECT * FROM dhikr_statistics WHERE dateLabel = :dateLabel")
    suspend fun getDhikrStatistics(dateLabel: String): DhikrStatisticsEntity?

    @Query("SELECT * FROM dhikr_statistics")
    fun getAllDhikrStatistics(): Flow<List<DhikrStatisticsEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrStatistics(stats: DhikrStatisticsEntity)

    // Reading statistics and sessions DAO queries
    @Query("SELECT * FROM reading_sessions ORDER BY timestamp DESC")
    fun getAllReadingSessions(): Flow<List<ReadingSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingSession(session: ReadingSessionEntity)

    @Query("SELECT * FROM reading_stats WHERE id = :id LIMIT 1")
    suspend fun getReadingStats(id: String = "global"): ReadingStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadingStats(stats: ReadingStatsEntity)

    // Notification History Catalog
    @Query("SELECT * FROM notification_history ORDER BY timestamp DESC")
    fun getAllNotifications(): Flow<List<NotificationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: NotificationHistoryEntity)

    @Query("UPDATE notification_history SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationAsRead(id: Int)

    @Query("UPDATE notification_history SET isRead = 1")
    suspend fun markAllNotificationsAsRead()

    @Query("DELETE FROM notification_history")
    suspend fun clearNotificationHistory()

    // Clear queries for account reset/local wipe
    @Query("DELETE FROM bookmarks")
    suspend fun clearBookmarks()

    @Query("DELETE FROM favorites")
    suspend fun clearFavorites()

    @Query("DELETE FROM dhikr_sessions")
    suspend fun clearDhikrSessions()

    @Query("DELETE FROM custom_dhikrs")
    suspend fun clearCustomDhikrs()

    @Query("DELETE FROM dhikr_history")
    suspend fun clearDhikrHistory()

    @Query("DELETE FROM dhikr_statistics")
    suspend fun clearDhikrStatistics()

    @Query("DELETE FROM reading_sessions")
    suspend fun clearReadingSessions()

    @Query("DELETE FROM reading_stats")
    suspend fun clearReadingStats()

    // Quran Personal Notes Queries
    @Query("SELECT * FROM quran_notes ORDER BY timestamp DESC")
    fun getAllQuranNotes(): Flow<List<QuranNoteEntity>>

    @Query("SELECT * FROM quran_notes WHERE surahNumber = :surahNumber AND verseNumber = :verseNumber LIMIT 1")
    suspend fun getQuranNoteForAyah(surahNumber: Int, verseNumber: Int): QuranNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuranNote(note: QuranNoteEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertQuranNoteForRestore(note: QuranNoteEntity)

    @Query("DELETE FROM quran_notes WHERE id = :id")
    suspend fun deleteQuranNoteById(id: String)

    @Query("DELETE FROM quran_notes WHERE surahNumber = :surahNumber AND verseNumber = :verseNumber")
    suspend fun deleteQuranNoteByAyah(surahNumber: Int, verseNumber: Int)

    @Query("DELETE FROM quran_notes")
    suspend fun clearQuranNotes()

    // Quran Highlights Queries
    @Query("SELECT * FROM quran_highlights WHERE surahNumber = :surahNumber AND verseNumber = :verseNumber LIMIT 1")
    suspend fun getQuranHighlightForAyah(surahNumber: Int, verseNumber: Int): QuranHighlightEntity?

    @Query("SELECT * FROM quran_highlights ORDER BY timestamp DESC")
    fun getAllQuranHighlights(): Flow<List<QuranHighlightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuranHighlight(highlight: QuranHighlightEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertQuranHighlightForRestore(highlight: QuranHighlightEntity)

    @Query("DELETE FROM quran_highlights WHERE surahNumber = :surahNumber AND verseNumber = :verseNumber")
    suspend fun deleteQuranHighlightForAyah(surahNumber: Int, verseNumber: Int)

    // Quran Study Progress Queries
    @Query("SELECT * FROM quran_study_progress WHERE id = :id LIMIT 1")
    suspend fun getQuranStudyProgress(id: String = "study_progress"): QuranStudyProgressEntity?

    @Query("SELECT * FROM quran_study_progress WHERE id = :id LIMIT 1")
    fun getQuranStudyProgressFlow(id: String = "study_progress"): Flow<QuranStudyProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuranStudyProgress(progress: QuranStudyProgressEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertQuranStudyProgressForRestore(progress: QuranStudyProgressEntity)

    // Word Progress Queries
    @Query("SELECT * FROM word_progress")
    fun getAllWordProgress(): Flow<List<WordProgressEntity>>

    @Query("SELECT * FROM word_progress WHERE wordId = :wordId LIMIT 1")
    suspend fun getWordProgressById(wordId: String): WordProgressEntity?

    @Query("SELECT * FROM word_progress WHERE status = :status")
    fun getWordProgressByStatus(status: String): Flow<List<WordProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWordProgress(progress: WordProgressEntity)

    // Word Favorites Queries
    @Query("SELECT * FROM word_favorites ORDER BY timestamp DESC")
    fun getAllWordFavorites(): Flow<List<WordFavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM word_favorites WHERE wordId = :wordId)")
    suspend fun isWordFavorite(wordId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWordFavorite(favorite: WordFavoriteEntity)

    @Query("DELETE FROM word_favorites WHERE wordId = :wordId")
    suspend fun deleteWordFavorite(wordId: String)

    // Root Favorites Queries
    @Query("SELECT * FROM root_favorites ORDER BY timestamp DESC")
    fun getAllRootFavorites(): Flow<List<RootFavoriteEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM root_favorites WHERE rootKey = :rootKey)")
    suspend fun isRootFavorite(rootKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRootFavorite(favorite: RootFavoriteEntity)

    @Query("DELETE FROM root_favorites WHERE rootKey = :rootKey")
    suspend fun deleteRootFavorite(rootKey: String)

    // Word Learning Stats Queries
    @Query("SELECT * FROM word_learning_stats WHERE id = :id LIMIT 1")
    fun getWordLearningStatsFlow(id: String = "global_learning_stats"): Flow<WordLearningStatsEntity?>

    @Query("SELECT * FROM word_learning_stats WHERE id = :id LIMIT 1")
    suspend fun getWordLearningStats(id: String = "global_learning_stats"): WordLearningStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWordLearningStats(stats: WordLearningStatsEntity)

    // Quiz Results Queries
    @Query("SELECT * FROM word_quiz_results ORDER BY timestamp DESC LIMIT 30")
    fun getRecentQuizResults(): Flow<List<QuizResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizResult(result: QuizResultEntity)

    // Hifdh (Memorization) Queries
    @Query("SELECT * FROM hifdh_verses")
    fun getAllHifdhVersesFlow(): Flow<List<HifdhVerseEntity>>

    @Query("SELECT * FROM hifdh_verses WHERE surahNumber = :surahNumber")
    suspend fun getHifdhVersesForSurah(surahNumber: Int): List<HifdhVerseEntity>

    @Query("SELECT * FROM hifdh_verses WHERE id = :id LIMIT 1")
    suspend fun getHifdhVerseById(id: String): HifdhVerseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHifdhVerse(hifdhVerse: HifdhVerseEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertHifdhVerseForRestore(hifdhVerse: HifdhVerseEntity)

    @Query("DELETE FROM hifdh_verses WHERE id = :id")
    suspend fun deleteHifdhVerseById(id: String)

    // Quran Reflections Queries
    @Query("SELECT * FROM quran_reflections ORDER BY timestamp DESC")
    fun getAllReflectionsFlow(): Flow<List<QuranReflectionEntity>>

    @Query("SELECT * FROM quran_reflections WHERE surahNumber = :surahNumber AND verseNumber = :verseNumber ORDER BY timestamp DESC")
    fun getReflectionsForVerse(surahNumber: Int, verseNumber: Int): Flow<List<QuranReflectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReflection(reflection: QuranReflectionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReflectionForRestore(reflection: QuranReflectionEntity)

    @Query("DELETE FROM quran_reflections WHERE id = :id")
    suspend fun deleteReflectionById(id: String)

    // Quran Collections Queries
    @Query("SELECT * FROM quran_collections ORDER BY createdAt DESC")
    fun getAllCollectionsFlow(): Flow<List<QuranCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: QuranCollectionEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCollectionForRestore(collection: QuranCollectionEntity)

    @Query("DELETE FROM quran_collections WHERE id = :id")
    suspend fun deleteCollectionById(id: String)

    @Query("SELECT * FROM quran_collection_items WHERE collectionId = :collectionId ORDER BY addedAt DESC")
    fun getCollectionItemsFlow(collectionId: String): Flow<List<CollectionItemEntity>>

    @Query("SELECT * FROM quran_collection_items")
    fun getAllCollectionItemsFlow(): Flow<List<CollectionItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollectionItem(item: CollectionItemEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertCollectionItemForRestore(item: CollectionItemEntity)

    @Query("DELETE FROM quran_collection_items WHERE collectionId = :collectionId AND surahNumber = :surahNumber AND verseNumber = :verseNumber")
    suspend fun deleteCollectionItem(collectionId: String, surahNumber: Int, verseNumber: Int)

    // Quran Study Plans Queries
    @Query("SELECT * FROM quran_study_plans ORDER BY startTimestamp DESC")
    fun getAllStudyPlansFlow(): Flow<List<QuranStudyPlanEntity>>

    @Query("SELECT * FROM quran_study_plans WHERE isActive = 1 LIMIT 1")
    fun getActiveStudyPlanFlow(): Flow<QuranStudyPlanEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyPlan(plan: QuranStudyPlanEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertStudyPlanForRestore(plan: QuranStudyPlanEntity)

    @Query("UPDATE quran_study_plans SET isActive = 0 WHERE id != :activeId")
    suspend fun deactivateOtherStudyPlans(activeId: String)

    // Quran Analytics Logs Queries
    @Query("SELECT * FROM quran_analytics_logs ORDER BY timestamp DESC")
    fun getAllAnalyticsLogsFlow(): Flow<List<QuranAnalyticsLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalyticsLog(log: QuranAnalyticsLogEntity)

    // Prayer Tracking & Statistics Queries
    @Query("SELECT * FROM prayer_progress WHERE date = :date LIMIT 1")
    suspend fun getPrayerProgress(date: String): PrayerProgressEntity?

    @Query("SELECT * FROM prayer_progress WHERE date = :date LIMIT 1")
    fun getPrayerProgressFlow(date: String): Flow<PrayerProgressEntity?>

    @Query("SELECT * FROM prayer_progress ORDER BY date DESC")
    fun getAllPrayerProgressFlow(): Flow<List<PrayerProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayerProgress(progress: PrayerProgressEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPrayerProgressForRestore(progress: PrayerProgressEntity)

    @Query("SELECT * FROM app_statistics WHERE id = :id LIMIT 1")
    suspend fun getAppStatistics(id: String = "global_stats"): AppStatisticsEntity?

    @Query("SELECT * FROM app_statistics WHERE id = :id LIMIT 1")
    fun getAppStatisticsFlow(id: String = "global_stats"): Flow<AppStatisticsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppStatistics(stats: AppStatisticsEntity)

    @Transaction
    suspend fun togglePrayerAndUpdateStatistics(
        date: String,
        prayerName: String,
        isCompleted: Boolean
    ) {
        val current = getPrayerProgress(date) ?: PrayerProgressEntity(date = date)
        val prayerKey = prayerName.lowercase()
        val wasCompleted = when (prayerKey) {
            "fajr", "sabahu" -> current.fajr
            "dhuhr", "dreka" -> current.dhuhr
            "asr", "ikindia" -> current.asr
            "maghrib", "akshami" -> current.maghrib
            "isha", "jacia" -> current.isha
            else -> isCompleted
        }
        val updated = when (prayerKey) {
            "fajr", "sabahu" -> current.copy(fajr = isCompleted)
            "dhuhr", "dreka" -> current.copy(dhuhr = isCompleted)
            "asr", "ikindia" -> current.copy(asr = isCompleted)
            "maghrib", "akshami" -> current.copy(maghrib = isCompleted)
            "isha", "jacia" -> current.copy(isha = isCompleted)
            else -> current
        }
        insertPrayerProgress(updated)

        val stats = getAppStatistics() ?: AppStatisticsEntity()
        val change = when {
            wasCompleted == isCompleted -> 0
            isCompleted -> 1
            else -> -1
        }
        val newTotal = maxOf(0, stats.totalPrayers + change)
        var newPerfect = stats.perfectDays

        val wasPerfect = current.fajr && current.dhuhr && current.asr && current.maghrib && current.isha
        val isPerfect = updated.fajr && updated.dhuhr && updated.asr && updated.maghrib && updated.isha

        if (!wasPerfect && isPerfect) {
            newPerfect += 1
        } else if (wasPerfect && !isPerfect) {
            newPerfect = maxOf(0, newPerfect - 1)
        }

        val updatedStats = stats.copy(
            totalPrayers = newTotal,
            perfectDays = newPerfect,
            currentStreak = newPerfect
        )
        insertAppStatistics(updatedStats)
    }

    // --- Islamic Events ---
    @Query("SELECT * FROM islamic_events ORDER BY hijriMonth ASC, hijriDay ASC")
    fun getAllIslamicEventsFlow(): Flow<List<IslamicEventEntity>>

    @Query("SELECT * FROM islamic_events WHERE isBookmarked = 1 ORDER BY hijriMonth ASC, hijriDay ASC")
    fun getBookmarkedIslamicEventsFlow(): Flow<List<IslamicEventEntity>>

    @Query("SELECT * FROM islamic_events WHERE name LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    suspend fun searchIslamicEvents(query: String): List<IslamicEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIslamicEvents(events: List<IslamicEventEntity>)

    @Query("UPDATE islamic_events SET isBookmarked = :isBookmarked WHERE id = :eventId")
    suspend fun updateEventBookmarkStatus(eventId: String, isBookmarked: Boolean)

    // --- Fasting Logs ---
    @Query("SELECT * FROM fasting_logs ORDER BY date DESC")
    fun getAllFastingLogsFlow(): Flow<List<FastingLogEntity>>

    @Query("SELECT * FROM fasting_logs WHERE date = :date LIMIT 1")
    suspend fun getFastingLog(date: String): FastingLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFastingLog(log: FastingLogEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertFastingLogForRestore(log: FastingLogEntity)

    @Query("DELETE FROM fasting_logs WHERE date = :date")
    suspend fun deleteFastingLog(date: String)

    // --- Trivia Stats ---
    @Query("SELECT * FROM trivia_stats WHERE id = :id LIMIT 1")
    fun getTriviaStatsFlow(id: String = "global_trivia_stats"): Flow<TriviaStatsEntity?>

    @Query("SELECT * FROM trivia_stats WHERE id = :id LIMIT 1")
    suspend fun getTriviaStats(id: String = "global_trivia_stats"): TriviaStatsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTriviaStats(stats: TriviaStatsEntity)

    // --- Unlocked Achievements ---
    @Query("SELECT * FROM unlocked_achievements ORDER BY unlockedAt DESC")
    fun getAllAchievementsFlow(): Flow<List<AchievementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAchievement(achievement: AchievementEntity)

    @Query("SELECT EXISTS(SELECT 1 FROM unlocked_achievements WHERE badgeId = :badgeId)")
    suspend fun isAchievementUnlocked(badgeId: String): Boolean


}
