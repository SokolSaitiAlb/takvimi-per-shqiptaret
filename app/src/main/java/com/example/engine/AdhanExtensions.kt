package com.example.engine

import com.batoulapps.adhan.PrayerTimes
import java.util.Date

/**
 * Data class representing the Tahajjud (Namazi i Natës) time window.
 *
 * @property start Start date/time of the last third of the night (Tahajjud window start).
 * @property end End date/time of the Tahajjud window (Fajr time of the next day).
 */
data class TahajjudWindow(
    val start: Date,
    val end: Date
)

/**
 * Calculates the Imsak (Syfyr Mbyllja) time based on the Fajr prayer time
 * and a conventional safety offset in minutes.
 *
 * @receiver PrayerTimes instance containing today's prayer times.
 * @param offsetMinutes Safety offset in minutes before Fajr (default: 10 minutes).
 * @return [Date] object representing Imsak time, or null if Fajr time is null.
 */
fun PrayerTimes.getImsak(offsetMinutes: Int = 10): Date? {
    val fajrTime = this.fajr ?: return null
    val offsetMillis = offsetMinutes * 60 * 1000L
    return Date(fajrTime.time - offsetMillis)
}

/**
 * Calculates the Tahajjud (Namazi i Natës) window, defined as the last third of the night.
 *
 * Calculation Logic:
 * 1. Take Maghrib of the current day (today.maghrib).
 * 2. Take Fajr of the next day (tomorrow.fajr).
 * 3. Calculate total night duration: Night Duration = Next Day Fajr - Current Day Maghrib.
 * 4. Divide night duration into 3 equal parts.
 * 5. The last third of the night begins at: Maghrib + (2/3 * Night Duration).
 * 6. The Tahajjud window ends at Next Day Fajr.
 *
 * @param today PrayerTimes instance for the current day.
 * @param tomorrow PrayerTimes instance for the next day.
 * @return [TahajjudWindow] containing start and end [Date] objects, or null if required prayer times are missing or invalid.
 */
fun calculateTahajjudWindow(today: PrayerTimes, tomorrow: PrayerTimes): TahajjudWindow? {
    val maghribToday = today.maghrib ?: return null
    val fajrTomorrow = tomorrow.fajr ?: return null

    val nightDurationMillis = fajrTomorrow.time - maghribToday.time
    if (nightDurationMillis <= 0) return null

    val lastThirdStartMillis = maghribToday.time + ((nightDurationMillis * 2) / 3)
    val tahajjudStart = Date(lastThirdStartMillis)
    val tahajjudEnd = Date(fajrTomorrow.time)

    return TahajjudWindow(start = tahajjudStart, end = tahajjudEnd)
}

/**
 * Extension function on [PrayerTimes] to calculate the Tahajjud window given tomorrow's [PrayerTimes].
 *
 * @receiver PrayerTimes instance for the current day.
 * @param tomorrow PrayerTimes instance for the next day.
 * @return [TahajjudWindow] containing start and end [Date] objects, or null if required prayer times are missing or invalid.
 */
fun PrayerTimes.getTahajjudWindow(tomorrow: PrayerTimes): TahajjudWindow? {
    return calculateTahajjudWindow(this, tomorrow)
}
