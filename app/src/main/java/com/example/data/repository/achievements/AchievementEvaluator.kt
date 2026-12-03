package com.example.data.repository.achievements

import com.example.data.models.achievements.AchievementCatalog
import com.example.data.models.achievements.AchievementCategory
import com.example.data.models.achievements.AchievementDefinition
import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.achievements.AchievementRewardResolver
import com.example.data.models.achievements.UserAchievementProgress

/**
 * Pure, deterministic achievement evaluation engine.
 * Evaluates progress against canonical definitions and identifies newly unlocked achievements.
 */
object AchievementEvaluator {

    /**
     * Evaluates current user progress across all catalog achievements.
     */
    fun evaluateAll(
        metrics: AchievementMetrics,
        unlockedAchievementIds: Set<String>,
        unlockedTimestamps: Map<String, Long> = emptyMap()
    ): List<UserAchievementProgress> {
        return AchievementCatalog.ALL_ACHIEVEMENTS.map { def ->
            val currentProgress = getProgressForAchievement(def, metrics)
            val isUnlocked = unlockedAchievementIds.contains(def.id) || currentProgress >= def.threshold
            val rewardCosmetic = AchievementRewardResolver.resolveReward(def.id)

            UserAchievementProgress(
                definition = def,
                currentProgress = currentProgress,
                isUnlocked = isUnlocked,
                unlockedAt = unlockedTimestamps[def.id],
                rewardCosmetic = rewardCosmetic
            )
        }
    }

    /**
     * Computes the current numeric progress metric for a specific achievement.
     */
    fun getProgressForAchievement(definition: AchievementDefinition, metrics: AchievementMetrics): Int {
        return when (definition.id) {
            "first_prayer" -> metrics.totalPrayers.coerceAtLeast(0)
            "prayer_streak_7", "prayer_streak_30" -> metrics.prayerStreak.coerceAtLeast(0)
            "first_quran" -> metrics.totalReadingSessions.coerceAtLeast(0)
            "quran_juz_1" -> metrics.juzCompleted.coerceAtLeast(0)
            "dhikr_100", "dhikr_1000" -> metrics.totalDhikr.coerceAtLeast(0)
            "dhikr_streak_7" -> metrics.dhikrStreak.coerceAtLeast(0)
            "first_fasting", "fasting_ramadan" -> metrics.fastingDaysCount.coerceAtLeast(0)
            "fasting_7" -> metrics.fastingDaysCount.coerceAtLeast(0)
            "first_quiz" -> metrics.totalQuizzes.coerceAtLeast(0)
            "perfect_quiz" -> if (metrics.hasPerfectScore) 1 else 0
            "community_first_post" -> metrics.communityPostsCount.coerceAtLeast(0)
            "community_first_challenge" -> if (metrics.hasJoinedChallenge) 1 else 0
            else -> 0
        }
    }

    /**
     * Identifies achievements whose thresholds have been met but are not yet recorded in unlockedAchievementIds.
     */
    fun findNewlyCompletedAchievements(
        metrics: AchievementMetrics,
        unlockedAchievementIds: Set<String>
    ): List<AchievementDefinition> {
        return AchievementCatalog.ALL_ACHIEVEMENTS.filter { def ->
            !unlockedAchievementIds.contains(def.id) && getProgressForAchievement(def, metrics) >= def.threshold
        }
    }
}
