package com.example.engine

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class NextPrayerCalculator {

    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun calculate(
        todayPrayers: List<Pair<String, String?>>,
        tomorrowPrayers: List<Pair<String, String?>>,
        currentTime: LocalDateTime
    ): NextPrayerInfo? {
        if (todayPrayers.isEmpty()) return null

        val currentDate = currentTime.toLocalDate()
        val tomorrowDate = currentDate.plusDays(1)

        val parsedTodayPrayers = todayPrayers.mapNotNull { (name, timeStr) ->
            PrayerTimeParser.parseTime(timeStr)?.let { time ->
                name to LocalDateTime.of(currentDate, time)
            }
        }.sortedBy { it.second }

        // Every prayer today is missing/invalid: there is no next prayer to show,
        // count down to, or schedule. Never fall back to midnight.
        if (parsedTodayPrayers.isEmpty()) return null

        val parsedTomorrowPrayers = tomorrowPrayers.mapNotNull { (name, timeStr) ->
            PrayerTimeParser.parseTime(timeStr)?.let { time ->
                name to LocalDateTime.of(tomorrowDate, time)
            }
        }.sortedBy { it.second }

        var currentPrayer = parsedTodayPrayers.last()
        var nextPrayer: Pair<String, LocalDateTime>? = null
        var isAfterIsha = false
        var isBeforeFajr = false

        for (i in parsedTodayPrayers.indices) {
            val prayer = parsedTodayPrayers[i]
            if (currentTime.isBefore(prayer.second)) {
                nextPrayer = prayer
                if (i > 0) {
                    currentPrayer = parsedTodayPrayers[i - 1]
                } else {
                    // Before the first valid prayer of today. The previous prayer was
                    // yesterday's last valid prayer.
                    val lastPrayerName = parsedTodayPrayers.last().first
                    val lastPrayerTime = parsedTodayPrayers.last().second.minusDays(1)
                    currentPrayer = lastPrayerName to lastPrayerTime
                    isBeforeFajr = true
                }
                break
            }
        }

        // Current time is at/after the last valid prayer of today.
        if (nextPrayer == null) {
            currentPrayer = parsedTodayPrayers.last()
            isAfterIsha = true
            // Without a valid prayer tomorrow, the next prayer is unknown.
            nextPrayer = parsedTomorrowPrayers.firstOrNull() ?: return null
        }

        val resolvedNextPrayer = nextPrayer ?: return null
        return NextPrayerInfo(
            currentPrayerName = currentPrayer.first,
            nextPrayerName = resolvedNextPrayer.first,
            nextPrayerTimeStr = resolvedNextPrayer.second.format(timeFormatter),
            nextPrayerDateTime = resolvedNextPrayer.second,
            currentPrayerDateTime = currentPrayer.second,
            isBeforeFajr = isBeforeFajr,
            isAfterIsha = isAfterIsha
        )
    }
}
