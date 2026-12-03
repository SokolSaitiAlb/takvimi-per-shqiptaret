package com.example

import com.example.data.models.achievements.AchievementMetrics
import com.example.data.models.community.LeaderboardCategory
import com.example.data.repository.community.LeaderboardScoreCalculator
import org.junit.Assert.*
import org.junit.Test

class LeaderboardScoreCalculatorTest {

    @Test
    fun testPrayerScoreCalculation() {
        val score = LeaderboardScoreCalculator.calculatePrayerScore(totalPrayers = 100, prayerStreak = 7)
        // (100 * 10) + (7 * 5) = 1000 + 35 = 1035
        assertEquals(1035L, score)
    }

    @Test
    fun testDhikrScoreCalculation() {
        val score = LeaderboardScoreCalculator.calculateDhikrScore(totalDhikr = 1000, dhikrStreak = 10)
        // (1000 / 10) + (10 * 10) = 100 + 100 = 200
        assertEquals(200L, score)
    }

    @Test
    fun testQuranScoreCalculation() {
        val score = LeaderboardScoreCalculator.calculateQuranScore(totalReadingSessions = 20, juzCompleted = 3)
        // (20 * 15) + (3 * 100) = 300 + 300 = 600
        assertEquals(600L, score)
    }

    @Test
    fun testFastingScoreCalculation() {
        val score = LeaderboardScoreCalculator.calculateFastingScore(fastingDaysCount = 15)
        // 15 * 50 = 750
        assertEquals(750L, score)
    }

    @Test
    fun testCommunityBonusCalculation() {
        val bonus = LeaderboardScoreCalculator.calculateCommunityBonus(
            communityPostsCount = 5,
            hasJoinedChallenge = true,
            totalQuizzes = 10,
            hasPerfectScore = true
        )
        // (5 * 20) + 30 + (10 * 10) + 25 = 100 + 30 + 100 + 25 = 255
        assertEquals(255L, bonus)
    }

    @Test
    fun testOverallKhairScoreAggregation() {
        val metrics = AchievementMetrics(
            totalPrayers = 100,
            prayerStreak = 7, // prayer: 1035
            totalDhikr = 1000,
            dhikrStreak = 10, // dhikr: 200
            totalReadingSessions = 20,
            juzCompleted = 3, // quran: 600
            fastingDaysCount = 15, // fasting: 750
            communityPostsCount = 5,
            hasJoinedChallenge = true,
            totalQuizzes = 10,
            hasPerfectScore = true // community: 255
        )

        val totalKhair = LeaderboardScoreCalculator.calculateScore(metrics, LeaderboardCategory.OVERALL_KHAIR)
        // 1035 + 200 + 600 + 750 + 255 = 2840
        assertEquals(2840L, totalKhair)
    }

    @Test
    fun testZeroAndNegativeInputs() {
        val score = LeaderboardScoreCalculator.calculatePrayerScore(totalPrayers = -5, prayerStreak = -2)
        assertEquals(0L, score)

        val dhikrScore = LeaderboardScoreCalculator.calculateDhikrScore(totalDhikr = 0, dhikrStreak = 0)
        assertEquals(0L, dhikrScore)
    }
}
