package com.example.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM bookmarks ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: Int)

    @Query("DELETE FROM bookmarks WHERE type = :type AND referenceId = :refId")
    suspend fun deleteBookmarkByRef(type: String, refId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE type = :type AND referenceId = :refId)")
    suspend fun isBookmarkExists(type: String, refId: String): Boolean

    @Query("SELECT * FROM favorites ORDER BY timestamp DESC")
    fun getAllFavorites(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteFavoriteById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :id)")
    suspend fun isFavoriteExists(id: String): Boolean

    @Query("SELECT * FROM dhikr_sessions")
    fun getAllDhikrSessions(): Flow<List<DhikrSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrSession(session: DhikrSessionEntity)

    @Query("SELECT * FROM dhikr_sessions WHERE dhikrId = :dhikrId")
    suspend fun getDhikrSessionById(dhikrId: String): DhikrSessionEntity?

    @Query("SELECT * FROM custom_dhikrs ORDER BY timestamp DESC")
    fun getAllCustomDhikrs(): Flow<List<CustomDhikrEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomDhikr(customDhikr: CustomDhikrEntity)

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

    @Query("DELETE FROM quran_highlights WHERE surahNumber = :surahNumber AND verseNumber = :verseNumber")
    suspend fun deleteQuranHighlightForAyah(surahNumber: Int, verseNumber: Int)

    // Quran Study Progress Queries
    @Query("SELECT * FROM quran_study_progress WHERE id = :id LIMIT 1")
    suspend fun getQuranStudyProgress(id: String = "study_progress"): QuranStudyProgressEntity?

    @Query("SELECT * FROM quran_study_progress WHERE id = :id LIMIT 1")
    fun getQuranStudyProgressFlow(id: String = "study_progress"): Flow<QuranStudyProgressEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuranStudyProgress(progress: QuranStudyProgressEntity)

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

    @Query("DELETE FROM hifdh_verses WHERE id = :id")
    suspend fun deleteHifdhVerseById(id: String)

    // Quran Reflections Queries
    @Query("SELECT * FROM quran_reflections ORDER BY timestamp DESC")
    fun getAllReflectionsFlow(): Flow<List<QuranReflectionEntity>>

    @Query("SELECT * FROM quran_reflections WHERE surahNumber = :surahNumber AND verseNumber = :verseNumber ORDER BY timestamp DESC")
    fun getReflectionsForVerse(surahNumber: Int, verseNumber: Int): Flow<List<QuranReflectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReflection(reflection: QuranReflectionEntity)

    @Query("DELETE FROM quran_reflections WHERE id = :id")
    suspend fun deleteReflectionById(id: String)

    // Quran Collections Queries
    @Query("SELECT * FROM quran_collections ORDER BY createdAt DESC")
    fun getAllCollectionsFlow(): Flow<List<QuranCollectionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: QuranCollectionEntity)

    @Query("DELETE FROM quran_collections WHERE id = :id")
    suspend fun deleteCollectionById(id: String)

    @Query("SELECT * FROM quran_collection_items WHERE collectionId = :collectionId ORDER BY addedAt DESC")
    fun getCollectionItemsFlow(collectionId: String): Flow<List<CollectionItemEntity>>

    @Query("SELECT * FROM quran_collection_items")
    fun getAllCollectionItemsFlow(): Flow<List<CollectionItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollectionItem(item: CollectionItemEntity)

    @Query("DELETE FROM quran_collection_items WHERE collectionId = :collectionId AND surahNumber = :surahNumber AND verseNumber = :verseNumber")
    suspend fun deleteCollectionItem(collectionId: String, surahNumber: Int, verseNumber: Int)

    // Quran Study Plans Queries
    @Query("SELECT * FROM quran_study_plans ORDER BY startTimestamp DESC")
    fun getAllStudyPlansFlow(): Flow<List<QuranStudyPlanEntity>>

    @Query("SELECT * FROM quran_study_plans WHERE isActive = 1 LIMIT 1")
    fun getActiveStudyPlanFlow(): Flow<QuranStudyPlanEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStudyPlan(plan: QuranStudyPlanEntity)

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

    @Query("SELECT * FROM app_statistics WHERE id = :id LIMIT 1")
    suspend fun getAppStatistics(id: String = "global_stats"): AppStatisticsEntity?

    @Query("SELECT * FROM app_statistics WHERE id = :id LIMIT 1")
    fun getAppStatisticsFlow(id: String = "global_stats"): Flow<AppStatisticsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAppStatistics(stats: AppStatisticsEntity)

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

    // --- Dhikr Challenges (Local Persistence & Offline Sync) ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrChallengeLocal(challenge: DhikrChallengeLocalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrChallengesLocal(challenges: List<DhikrChallengeLocalEntity>)

    @Query("SELECT * FROM dhikr_challenge_local WHERE id = :id LIMIT 1")
    suspend fun getDhikrChallengeLocal(id: String): DhikrChallengeLocalEntity?

    @Query("SELECT * FROM dhikr_challenge_local ORDER BY createdAt DESC")
    fun getAllDhikrChallengesLocal(): Flow<List<DhikrChallengeLocalEntity>>

    @Query("SELECT * FROM dhikr_challenge_local ORDER BY createdAt DESC")
    suspend fun getAllDhikrChallengesLocalSync(): List<DhikrChallengeLocalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrParticipantLocal(participant: DhikrParticipantLocalEntity)

    @Query("SELECT * FROM dhikr_participant_local WHERE challengeId = :challengeId LIMIT 1")
    suspend fun getDhikrParticipantLocal(challengeId: String): DhikrParticipantLocalEntity?

    @Query("DELETE FROM dhikr_participant_local WHERE challengeId = :challengeId")
    suspend fun deleteDhikrParticipantLocal(challengeId: String)

    @Query("SELECT * FROM dhikr_participant_local WHERE uid = :uid LIMIT 1")
    suspend fun getParticipantByUid(uid: String): DhikrParticipantLocalEntity?

    @Deprecated("Use getParticipantByUid(uid) to prevent cross-user contamination")
    @Query("SELECT * FROM dhikr_participant_local LIMIT 1")
    suspend fun getAnyActiveParticipantLocal(): DhikrParticipantLocalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDhikrDailyProgressLocal(progress: DhikrDailyProgressLocalEntity)

    @Query("SELECT * FROM dhikr_daily_progress_local WHERE challengeId = :challengeId AND date = :date LIMIT 1")
    suspend fun getDhikrDailyProgressLocal(challengeId: String, date: String): DhikrDailyProgressLocalEntity?

    @Query("SELECT * FROM dhikr_daily_progress_local WHERE challengeId = :challengeId ORDER BY date ASC")
    suspend fun getDhikrDailyHistoryLocal(challengeId: String): List<DhikrDailyProgressLocalEntity>

    @Query("SELECT * FROM dhikr_daily_progress_local WHERE pendingSyncCount > 0")
    suspend fun getPendingSyncDhikrProgress(): List<DhikrDailyProgressLocalEntity>

    @Query("UPDATE dhikr_daily_progress_local SET pendingSyncCount = 0 WHERE challengeId = :challengeId AND date = :date")
    suspend fun clearPendingSyncCount(challengeId: String, date: String)

    // --- Community Leaderboard & Global Milestones Cache ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboardCache(entries: List<CommunityLeaderboardCacheEntity>)

    @Query("SELECT * FROM community_leaderboard_cache WHERE period = :period AND category = :category ORDER BY rank ASC")
    fun getLeaderboardCacheFlow(period: String, category: String): Flow<List<CommunityLeaderboardCacheEntity>>

    @Query("SELECT * FROM community_leaderboard_cache WHERE period = :period AND category = :category ORDER BY rank ASC")
    suspend fun getLeaderboardCacheSync(period: String, category: String): List<CommunityLeaderboardCacheEntity>

    @Query("DELETE FROM community_leaderboard_cache WHERE period = :period AND category = :category")
    suspend fun clearLeaderboardCache(period: String, category: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestonesCache(milestones: List<CommunityMilestoneCacheEntity>)

    @Query("SELECT * FROM community_milestones_cache ORDER BY startDate DESC")
    fun getAllMilestonesCacheFlow(): Flow<List<CommunityMilestoneCacheEntity>>

    @Query("SELECT * FROM community_milestones_cache ORDER BY startDate DESC")
    suspend fun getAllMilestonesCacheSync(): List<CommunityMilestoneCacheEntity>

    @Query("SELECT * FROM community_milestones_cache WHERE id = :id LIMIT 1")
    fun getMilestoneCacheFlow(id: String): Flow<CommunityMilestoneCacheEntity?>

    @Query("SELECT * FROM community_milestones_cache WHERE id = :id LIMIT 1")
    suspend fun getMilestoneCacheSync(id: String): CommunityMilestoneCacheEntity?
}


