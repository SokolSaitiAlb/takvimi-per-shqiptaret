package com.example.data.kmsh

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Pure (JVM-only, no Android dependencies) calculator for the next KMSH prayer
 * and remaining countdown from a [KmshPrayerTimes] snapshot.
 *
 * Returns a triple of (nextPrayerName, nextPrayerTime "HH:mm", remainingSeconds).
 * On malformed/missing time strings, returns ("", "", 0) — a safe invalid-data state.
 * Never fabricates prayer times and never substitutes regional values.
 */
object KmshCountdownCalculator {
    /**
     * Returns a triple of (nextPrayerName, nextPrayerTime "HH:mm", remainingSeconds)
     * or null when the input is invalid/malformed (safe invalid-data state).
     * Never fabricates prayer times; never substitutes regional values.
     */
    // `now` is injectable for deterministic testing only; production callers omit it
    // and get ZonedDateTime.now(zone). Behavior is unchanged when omitted.
    fun computeNext(times: KmshPrayerTimes, now: ZonedDateTime? = null): Triple<String, String, Long>? {
        return try {
            val zone = ZoneId.of(times.timezone)
            val effectiveNow = now ?: ZonedDateTime.now(zone)
            val prayers = listOf(
                "Fajri" to times.fajr,
                "Lindja" to times.sunrise,
                "Dreka" to times.dhuhr,
                "Ikindia" to times.asr,
                "Akshami" to times.maghrib,
                "Jacia" to times.isha
            )
            val calculationDate = effectiveNow.toLocalDate()
            // Parse each time; if any is malformed, abort (safe invalid state).
            val parsed = prayers.map { (name, t) ->
                if (t.isNullOrBlank()) throw IllegalArgumentException("missing time")
                val lt = LocalTime.parse(t.trim())
                name to ZonedDateTime.of(calculationDate, lt, zone)
            }
            val next = parsed.firstOrNull { it.second.isAfter(effectiveNow) }
            if (next != null) {
                Triple(next.first, next.second.toLocalTime().toString().take(5), Duration.between(effectiveNow, next.second).seconds)
            } else {
                val tomorrowFajr = ZonedDateTime.of(calculationDate.plusDays(1), LocalTime.parse(times.fajr.trim()), zone)
                Triple("Fajri", times.fajr.trim(), Duration.between(effectiveNow, tomorrowFajr).seconds)
            }
        } catch (e: Exception) {
            // Safe invalid-data state. Do not fabricate times or fall back to regional.
            null
        }
    }

    fun formatCountdown(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return String.format(java.util.Locale.getDefault(), "%02d:%02d:%02d", h, m, s)
    }
}