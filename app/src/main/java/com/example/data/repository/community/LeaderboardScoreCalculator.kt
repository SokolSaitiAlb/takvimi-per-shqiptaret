package com.example.data.repository.community

import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.community.LeaderboardCategory

/**
 * Pure, deterministic calculator for converting local and verified worship metrics into
 * respectful community contribution scores.
 */
object LeaderboardScoreCalculator {

    const val POINTS_PER_PRAYER = 10L
    const val POINTS_PER_PRAYER_STREAK_DAY = 5L

    const val DHIKR_COUNT_DIVISOR = 10L // 1 point per 10 dhikr
    const val POINTS_PER_DHIKR_STREAK_DAY = 10L

    const val POINTS_PER_QURAN_SESSION = 15L
    const val POINTS_PER_COMPLETED_JUZ = 100L

    const val POINTS_PER_FASTING_DAY = 50L

    const val POINTS_PER_COMMUNITY_POST = 20L
    const val POINTS_CHALLENGE_JOIN_BONUS = 30L
    const val POINTS_PER_QUIZ = 10L
    const val POINTS_PERFECT_QUIZ_BONUS = 25L

    /**
     * Calculates the category-specific score for a given set of worship metrics.
     */
    fun calculateScore(metrics: AchievementMetrics, category: LeaderboardCategory): Long {
        return when (category) {
            LeaderboardCategory.OVERALL_KHAIR -> calculateOverallKhairScore(metrics)
            LeaderboardCategory.DHIKR -> calculateDhikrScore(metrics.totalDhikr, metrics.dhikrStreak)
            LeaderboardCategory.QURAN -> calculateQuranScore(metrics.totalReadingSessions, metrics.juzCompleted)
            LeaderboardCategory.FASTING -> calculateFastingScore(metrics.fastingDaysCount)
            LeaderboardCategory.PRAYER -> calculatePrayerScore(metrics.totalPrayers, metrics.prayerStreak)
        }
    }

    /**
     * Calculates overall collective Khair score combining all worship dimensions.
     */
    fun calculateOverallKhairScore(metrics: AchievementMetrics): Long {
        val prayer = calculatePrayerScore(metrics.totalPrayers, metrics.prayerStreak)
        val dhikr = calculateDhikrScore(metrics.totalDhikr, metrics.dhikrStreak)
        val quran = calculateQuranScore(metrics.totalReadingSessions, metrics.juzCompleted)
        val fasting = calculateFastingScore(metrics.fastingDaysCount)
        val community = calculateCommunityBonus(
            metrics.communityPostsCount,
            metrics.hasJoinedChallenge,
            metrics.totalQuizzes,
            metrics.hasPerfectScore
        )
        return prayer + dhikr + quran + fasting + community
    }

    /**
     * Calculates score for Dhikr contributions.
     */
    fun calculateDhikrScore(totalDhikr: Int, dhikrStreak: Int): Long {
        val baseScore = (totalDhikr.coerceAtLeast(0) / DHIKR_COUNT_DIVISOR)
        val streakBonus = (dhikrStreak.coerceAtLeast(0).toLong() * POINTS_PER_DHIKR_STREAK_DAY)
        return baseScore + streakBonus
    }

    /**
     * Calculates score for Quran recitation & study.
     */
    fun calculateQuranScore(totalReadingSessions: Int, juzCompleted: Int): Long {
        val sessionsScore = totalReadingSessions.coerceAtLeast(0).toLong() * POINTS_PER_QURAN_SESSION
        val juzScore = juzCompleted.coerceAtLeast(0).toLong() * POINTS_PER_COMPLETED_JUZ
        return sessionsScore + juzScore
    }

    /**
     * Calculates score for Fasting days logged.
     */
    fun calculateFastingScore(fastingDaysCount: Int): Long {
        return fastingDaysCount.coerceAtLeast(0).toLong() * POINTS_PER_FASTING_DAY
    }

    /**
     * Calculates score for Prayers recorded and daily prayer streak.
     */
    fun calculatePrayerScore(totalPrayers: Int, prayerStreak: Int): Long {
        val prayerBase = totalPrayers.coerceAtLeast(0).toLong() * POINTS_PER_PRAYER
        val streakBonus = prayerStreak.coerceAtLeast(0).toLong() * POINTS_PER_PRAYER_STREAK_DAY
        return prayerBase + streakBonus
    }

    /**
     * Calculates additional bonus for community participation & Islamic knowledge trivia.
     */
    fun calculateCommunityBonus(
        communityPostsCount: Int,
        hasJoinedChallenge: Boolean,
        totalQuizzes: Int,
        hasPerfectScore: Boolean
    ): Long {
        var bonus = communityPostsCount.coerceAtLeast(0).toLong() * POINTS_PER_COMMUNITY_POST
        if (hasJoinedChallenge) {
            bonus += POINTS_CHALLENGE_JOIN_BONUS
        }
        bonus += totalQuizzes.coerceAtLeast(0).toLong() * POINTS_PER_QUIZ
        if (hasPerfectScore) {
            bonus += POINTS_PERFECT_QUIZ_BONUS
        }
        return bonus
    }
}
