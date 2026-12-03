package com.example.data.repository

import android.content.Context
import com.example.data.database.AchievementEntity
import com.example.data.database.AppDatabase
import com.example.data.database.DhikrParticipantLocalEntity
import com.example.data.database.FastingLogEntity
import com.example.data.models.achievements.AchievementCatalog
import com.example.data.models.achievements.AchievementDefinition
import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.achievements.AchievementRewardResolver
import com.example.data.models.cosmetics.UnlockSource
import com.example.data.repository.achievements.AchievementEvaluator
import com.example.data.repository.community.CommunityRepository
import com.example.data.repository.cosmetics.CosmeticRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class WorshipTrackerRepository(
    private val db: AppDatabase,
    private val cosmeticRepository: CosmeticRepository? = null,
    private val communityRepository: CommunityRepository? = null
) {
    private val dao = db.appDao()

    val allPrayerProgress = dao.getAllPrayerProgressFlow()
    val appStats = dao.getAppStatisticsFlow()
    val allFastingLogs = dao.getAllFastingLogsFlow()
    val allAchievements = dao.getAllAchievementsFlow()
    val readingSessions = dao.getAllReadingSessions()
    val dhikrHistory = dao.getAllDhikrHistory()
    val allDhikrSessions = dao.getAllDhikrSessions()
    val triviaStats = dao.getTriviaStatsFlow()
    val allChallenges = dao.getAllDhikrChallengesLocal()

    suspend fun getParticipantByUid(uid: String): DhikrParticipantLocalEntity? = dao.getParticipantByUid(uid)

    suspend fun logFasting(date: String, type: String, isCompleted: Boolean, note: String = "") {
        dao.insertFastingLog(FastingLogEntity(date = date, type = type, isCompleted = isCompleted, note = note))
    }

    suspend fun deleteFasting(date: String) {
        dao.deleteFastingLog(date)
    }

    suspend fun unlockAchievement(badgeId: String, title: String, description: String, category: String, uid: String = "local_user") {
        if (!dao.isAchievementUnlocked(badgeId)) {
            dao.insertAchievement(AchievementEntity(badgeId = badgeId, title = title, description = description, category = category))

            // Resolve cosmetic reward if any
            val cosmetic = AchievementRewardResolver.resolveReward(badgeId)
            if (cosmetic != null && cosmeticRepository != null) {
                cosmeticRepository.unlockCosmetic(uid, cosmetic.id, UnlockSource.ACHIEVEMENT)
            }
        }
    }

    suspend fun checkAndUnlockAchievements(uid: String = "local_user"): List<AchievementDefinition> = withContext(Dispatchers.IO) {
        val stats = dao.getAppStatistics()
        val dhikrSessions = dao.getAllDhikrSessions().firstOrNull() ?: emptyList()
        val totalDhikrCount = dhikrSessions.sumOf { it.count }
        val triviaStats = dao.getTriviaStats()
        val fastingLogs = dao.getAllFastingLogsFlow().firstOrNull() ?: emptyList()
        val hasChallengeParticipation = dao.getParticipantByUid(uid) != null
        val authoredPosts = communityRepository?.getAuthoredPostsCount(uid) ?: 0
        val existingAchievements = dao.getAllAchievementsFlow().firstOrNull() ?: emptyList()
        val unlockedIds = existingAchievements.map { it.badgeId }.toSet()
        val readingSessionsList = dao.getAllReadingSessions().firstOrNull() ?: emptyList()
        val studyProgress = dao.getQuranStudyProgress("study_progress")
        val juzCount = try {
            if (studyProgress != null && studyProgress.completedJuzJson.isNotBlank() && studyProgress.completedJuzJson != "[]") {
                val trimmed = studyProgress.completedJuzJson.trim().removeSurrounding("[", "]")
                if (trimmed.isNotBlank()) trimmed.split(",").filter { it.isNotBlank() }.size else 0
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }

        val metrics = AchievementMetrics(
            totalPrayers = stats?.totalPrayers ?: 0,
            prayerStreak = stats?.currentStreak ?: 0,
            totalDhikr = totalDhikrCount,
            dhikrStreak = if (totalDhikrCount >= 100) (stats?.currentStreak ?: 0) else 0,
            communityPostsCount = authoredPosts,
            hasJoinedChallenge = hasChallengeParticipation,
            totalQuizzes = triviaStats?.totalQuizzes ?: 0,
            hasPerfectScore = (triviaStats?.perfectScores ?: 0) > 0,
            fastingDaysCount = fastingLogs.count { it.isCompleted },
            totalReadingSessions = readingSessionsList.size,
            juzCompleted = juzCount
        )

        val newlyCompleted = AchievementEvaluator.findNewlyCompletedAchievements(metrics, unlockedIds)

        for (achievement in newlyCompleted) {
            dao.insertAchievement(
                AchievementEntity(
                    badgeId = achievement.id,
                    title = achievement.title,
                    description = achievement.description,
                    category = achievement.category.name
                )
            )

            // Unlock cosmetic reward if defined
            val cosmeticReward = AchievementRewardResolver.resolveReward(achievement.id)
            if (cosmeticReward != null && cosmeticRepository != null) {
                cosmeticRepository.unlockCosmetic(uid, cosmeticReward.id, UnlockSource.ACHIEVEMENT)
            }
        }

        newlyCompleted
    }
}
