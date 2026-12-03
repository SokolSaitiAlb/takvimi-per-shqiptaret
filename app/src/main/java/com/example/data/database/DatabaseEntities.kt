package com.example.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String, // "verse", "last_read", "dua"
    val referenceId: String, // e.g. "1:3" or "dua_5"
    val surahNumber: Int = 0,
    val verseNumber: Int = 0,
    val title: String,
    val subtitle: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String, // e.g. "surah_36" or "verse_112_1" or "dua_5"
    val type: String, // "surah", "verse", "dua"
    val title: String,
    val subtitle: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "dhikr_sessions")
data class DhikrSessionEntity(
    @PrimaryKey val dhikrId: String, // e.g. "subhanallah"
    val count: Int,
    val target: Int = 33,
    val isCustom: Boolean = false,
    val orderIndex: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_dhikrs")
data class CustomDhikrEntity(
    @PrimaryKey val id: String, // unique id, e.g. custom_xxx
    val name: String,
    val translation: String,
    val defaultTarget: Int = 33,
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "dhikr_history")
data class DhikrHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dhikrId: String,
    val dhikrName: String,
    val count: Int,
    val durationMs: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "dhikr_statistics")
data class DhikrStatisticsEntity(
    @PrimaryKey val dateLabel: String, // e.g. "2026-06-19"
    val totalCount: Int,
    val sessionCount: Int,
    val activeTimeMs: Long
)

@Entity(tableName = "reading_sessions")
data class ReadingSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val surahNumber: Int,
    val ayahsRead: Int,
    val durationMs: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_stats")
data class ReadingStatsEntity(
    @PrimaryKey val id: String = "global",
    val streakDays: Int = 0,
    val lastReadTimestamp: Long = 0,
    val totalAyahsRead: Int = 0
)

@Entity(tableName = "notification_history")
data class NotificationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val message: String,
    val type: String, // "prayer", "ayah", "hadith", "dhikr", "ramadan", "event"
    val deepLinkDestination: String, // route/subpage destination
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

@Entity(tableName = "quran_notes")
data class QuranNoteEntity(
    @PrimaryKey val id: String, // e.g. "note_1_1" for Surah 1 Ayah 1
    val surahNumber: Int,
    val verseNumber: Int,
    val noteText: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "quran_highlights")
data class QuranHighlightEntity(
    @PrimaryKey val id: String, // e.g. "highlight_1_1"
    val surahNumber: Int,
    val verseNumber: Int,
    val colorHex: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "quran_study_progress")
data class QuranStudyProgressEntity(
    @PrimaryKey val id: String = "study_progress",
    val lastSurahNumber: Int = 1,
    val lastVerseNumber: Int = 1,
    val totalStudyTimeMs: Long = 0L,
    val completedSurahsJson: String = "[]",
    val completedJuzJson: String = "[]",
    val lastStudyTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "word_progress")
data class WordProgressEntity(
    @PrimaryKey val wordId: String, // e.g. "1_1_1" for Surah 1 Ayah 1 Word 1 or root/word key
    val surahNumber: Int,
    val verseNumber: Int,
    val wordPosition: Int,
    val arabic: String,
    val meaningSq: String,
    val root: String = "",
    val status: String = "UNKNOWN", // "KNOWN", "UNKNOWN", "REVIEW"
    val timesReviewed: Int = 0,
    val correctCount: Int = 0,
    val lastReviewedTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "word_favorites")
data class WordFavoriteEntity(
    @PrimaryKey val wordId: String,
    val arabic: String,
    val transliteration: String,
    val meaningSq: String,
    val root: String,
    val grammar: String,
    val surahNumber: Int,
    val verseNumber: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "root_favorites")
data class RootFavoriteEntity(
    @PrimaryKey val rootKey: String, // e.g. "كتب"
    val rootArabic: String,
    val rootTransliteration: String,
    val meaningSq: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "word_learning_stats")
data class WordLearningStatsEntity(
    @PrimaryKey val id: String = "global_learning_stats",
    val totalWordsLearned: Int = 0,
    val totalWordsReviewed: Int = 0,
    val dailyStreak: Int = 1,
    val totalQuizScore: Int = 0,
    val totalQuizzesTaken: Int = 0,
    val lastStudyDate: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "word_quiz_results")
data class QuizResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val quizType: String,
    val score: Int,
    val totalQuestions: Int,
    val accuracyPercentage: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "hifdh_verses")
data class HifdhVerseEntity(
    @PrimaryKey val id: String, // e.g. "hifdh_1_1"
    val surahNumber: Int,
    val verseNumber: Int,
    val status: String = "NOT_STARTED", // "NOT_STARTED", "LEARNING", "NEEDS_REVIEW", "MEMORIZED", "MASTERED"
    val timesReviewed: Int = 0,
    val mistakeCount: Int = 0,
    val lastReviewedTimestamp: Long = System.currentTimeMillis(),
    val nextReviewTimestamp: Long = System.currentTimeMillis(),
    val easeFactor: Float = 2.5f
)

@Entity(tableName = "quran_reflections")
data class QuranReflectionEntity(
    @PrimaryKey val id: String, // UUID string
    val surahNumber: Int,
    val verseNumber: Int,
    val reflectionText: String,
    val mood: String = "Grateful", // "Grateful", "Humble", "Inspired", "Peaceful", "Repentant"
    val tagsCsv: String = "", // e.g. "Hope,Prayer"
    val isFavorite: Boolean = false,
    val dateLabel: String = "", // "YYYY-MM-DD"
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "quran_collections")
data class QuranCollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val colorHex: String = "#2E7D32",
    val iconName: String = "Bookmark",
    val isCustom: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quran_collection_items")
data class CollectionItemEntity(
    @PrimaryKey val id: String, // "item_{collectionId}_{surahNumber}_{verseNumber}"
    val collectionId: String,
    val surahNumber: Int,
    val verseNumber: Int,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "quran_study_plans")
data class QuranStudyPlanEntity(
    @PrimaryKey val id: String,
    val title: String,
    val planType: String = "30_DAYS", // "7_DAYS", "30_DAYS", "60_DAYS", "90_DAYS", "365_DAYS", "CUSTOM"
    val targetDays: Int = 30,
    val startTimestamp: Long = System.currentTimeMillis(),
    val currentSurah: Int = 1,
    val currentVerse: Int = 1,
    val completedVersesCount: Int = 0,
    val totalVersesCount: Int = 6236,
    val isActive: Boolean = true,
    val dailyTargetVerses: Int = 208
)

@Entity(tableName = "quran_analytics_logs")
data class QuranAnalyticsLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateLabel: String, // "YYYY-MM-DD"
    val sessionType: String, // "READING", "STUDY", "AUDIO", "MEMORIZATION"
    val versesReadCount: Int = 0,
    val durationMs: Long = 0L,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "prayer_progress")
data class PrayerProgressEntity(
    @PrimaryKey val date: String, // "YYYY-MM-DD"
    val fajr: Boolean = false,
    val dhuhr: Boolean = false,
    val asr: Boolean = false,
    val maghrib: Boolean = false,
    val isha: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_statistics")
data class AppStatisticsEntity(
    @PrimaryKey val id: String = "global_stats",
    val currentStreak: Int = 0,
    val maxStreak: Int = 0,
    val perfectDays: Int = 0,
    val totalPrayers: Int = 0,
    val totalMissedPrayers: Int = 0,
    val lastActiveDate: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "islamic_events")
data class IslamicEventEntity(
    @PrimaryKey val id: String,
    val name: String,
    val hijriMonth: Int,
    val hijriDay: Int,
    val description: String,
    val importanceLevel: Int = 1,
    val iconName: String = "Event",
    val authenticSources: String = "",
    val recommendedDeeds: String = "",
    val duas: String = "",
    val hadith: String = "",
    val quranVerses: String = "",
    val isBookmarked: Boolean = false
)

@Entity(tableName = "fasting_logs")
data class FastingLogEntity(
    @PrimaryKey val date: String, // "YYYY-MM-DD"
    val type: String = "RAMADAN", // "RAMADAN", "MONDAY_THURSDAY", "WHITE_DAYS", "ASHURA", "ARAFAH", "SHAWWAL", "CUSTOM"
    val isCompleted: Boolean = true,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "trivia_stats")
data class TriviaStatsEntity(
    @PrimaryKey val id: String = "global_trivia_stats",
    val xp: Int = 0,
    val level: Int = 1,
    val stars: Int = 0,
    val coins: Int = 0,
    val streak: Int = 0,
    val maxStreak: Int = 0,
    val totalQuizzes: Int = 0,
    val perfectScores: Int = 0,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "unlocked_achievements")
data class AchievementEntity(
    @PrimaryKey val badgeId: String,
    val title: String,
    val description: String,
    val category: String, // "PRAYER", "QURAN", "DHIKR", "FASTING", "TRIVIA"
    val unlockedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dhikr_challenge_local")
data class DhikrChallengeLocalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val dhikr: String,
    val arabicText: String,
    val transliteration: String,
    val description: String,
    val dailyTarget: Int,
    val durationDays: Int,
    val startDate: String,
    val createdBy: String,
    val creatorName: String,
    val visibility: String,
    val status: String,
    val participantCount: Int,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "dhikr_participant_local")
data class DhikrParticipantLocalEntity(
    @PrimaryKey val challengeId: String,
    val uid: String,
    val joinedAt: Long,
    val currentDay: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val totalCount: Long,
    val lastActivityDate: String,
    val shareProgressWithCommunity: Boolean
)

@Entity(
    tableName = "dhikr_daily_progress_local",
    primaryKeys = ["challengeId", "date"]
)
data class DhikrDailyProgressLocalEntity(
    val challengeId: String,
    val date: String,
    val count: Int,
    val target: Int,
    val completed: Boolean,
    val pendingSyncCount: Int = 0,
    val lastUpdated: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_leaderboard_cache")
data class CommunityLeaderboardCacheEntity(
    @PrimaryKey val id: String, // composite: "${period}_${category}_${userId}"
    val userId: String,
    val displayName: String,
    val avatarFrameId: String?,
    val profileBackgroundId: String?,
    val activeBadgeId: String?,
    val contributionScore: Long,
    val rank: Int,
    val period: String,
    val category: String,
    val isCurrentUser: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "community_milestones_cache")
data class CommunityMilestoneCacheEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    val targetValue: Long,
    val currentValue: Long,
    val participantCount: Int,
    val rewardCosmeticId: String?,
    val isCompleted: Boolean,
    val startDate: Long,
    val endDate: Long?,
    val celebrationMessage: String,
    val iconName: String = "ic_milestone",
    val lastUpdated: Long = System.currentTimeMillis()
)







