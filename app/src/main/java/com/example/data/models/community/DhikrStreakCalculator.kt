package com.example.data.models.community

import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DhikrStreakResult(
    val currentStreak: Int,
    val longestStreak: Int,
    val totalCompletedDays: Int,
    val totalCount: Long
)

object DhikrStreakCalculator {

    /**
     * Calculates the user's current streak and longest streak based on daily records.
     *
     * A day is considered completed if the total dhikr count for that day meets or exceeds [dailyTarget].
     * Current streak increments for consecutive completed days ending either on [referenceDate] (if completed today)
     * or on [referenceDate] minus 1 day (if today is still in progress / not yet completed).
     * If yesterday was missed and today is not completed, current streak is 0.
     */
    fun calculateStreak(
        dailyRecords: Map<String, DhikrDailyProgress>,
        dailyTarget: Int,
        referenceDate: LocalDate = LocalDate.now()
    ): DhikrStreakResult {
        if (dailyTarget <= 0 || dailyRecords.isEmpty()) {
            val total = dailyRecords.values.sumOf { it.count.toLong() }
            return DhikrStreakResult(
                currentStreak = 0,
                longestStreak = 0,
                totalCompletedDays = 0,
                totalCount = total
            )
        }

        // Filter and parse completed dates
        val completedDates = dailyRecords.entries
            .filter { it.value.count >= dailyTarget }
            .mapNotNull { entry ->
                try {
                    LocalDate.parse(entry.key)
                } catch (e: Exception) {
                    null
                }
            }
            .distinct()
            .sorted()

        val totalCompletedDays = completedDates.size
        val totalCount = dailyRecords.values.sumOf { it.count.toLong() }

        if (completedDates.isEmpty()) {
            return DhikrStreakResult(
                currentStreak = 0,
                longestStreak = 0,
                totalCompletedDays = 0,
                totalCount = totalCount
            )
        }

        // 1. Calculate Longest Streak in history
        var maxStreak = 1
        var tempStreak = 1

        for (i in 1 until completedDates.size) {
            val prev = completedDates[i - 1]
            val curr = completedDates[i]
            if (ChronoUnit.DAYS.between(prev, curr) == 1L) {
                tempStreak++
                if (tempStreak > maxStreak) {
                    maxStreak = tempStreak
                }
            } else {
                tempStreak = 1
            }
        }

        // 2. Calculate Current Streak relative to referenceDate
        val completedSet = completedDates.toSet()
        val isTodayCompleted = completedSet.contains(referenceDate)
        val isYesterdayCompleted = completedSet.contains(referenceDate.minusDays(1))

        val currentStreak = when {
            isTodayCompleted -> {
                // Count consecutive days backward starting today
                var streak = 0
                var checkDate = referenceDate
                while (completedSet.contains(checkDate)) {
                    streak++
                    checkDate = checkDate.minusDays(1)
                }
                streak
            }
            isYesterdayCompleted -> {
                // Today is in progress; streak through yesterday remains active
                var streak = 0
                var checkDate = referenceDate.minusDays(1)
                while (completedSet.contains(checkDate)) {
                    streak++
                    checkDate = checkDate.minusDays(1)
                }
                streak
            }
            else -> {
                // Yesterday was missed and today is not yet completed
                0
            }
        }

        return DhikrStreakResult(
            currentStreak = currentStreak,
            longestStreak = maxOf(maxStreak, currentStreak),
            totalCompletedDays = totalCompletedDays,
            totalCount = totalCount
        )
    }

    /**
     * Helper to compute progress ratio clamped between 0f and 1f.
     */
    fun getProgressRatio(count: Int, target: Int): Float {
        if (target <= 0) return 0f
        return (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
    }

    /**
     * Non-guilt formatted percentage string (e.g. "74.5%").
     */
    fun formatPercentage(count: Int, target: Int): String {
        if (target <= 0) return "0%"
        val percentage = (count.toDouble() / target.toDouble()) * 100.0
        return if (percentage >= 100.0) {
            "100%"
        } else {
            String.format(java.util.Locale.US, "%.1f%%", percentage)
        }
    }
}
