package com.example.data.notifications

import com.example.engine.PrayerTimeParser
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal const val SUHOOR_OFFSET_MILLIS = 45L * 60L * 1000L

/**
 * Canonical-zone Friday decision: a Friday experienced reminder is only relevant when
 * the resolved canonical date falls on a Friday. The device-local calendar must never
 * decide this, so callers must pass a date resolved in the canonical prayer zone.
 */
internal fun shouldScheduleFridayReminder(today: LocalDate): Boolean = today.dayOfWeek == DayOfWeek.FRIDAY

/**
 * Canonical-zone Friday decision for a fixed instant. The instant is resolved in the
 * canonical prayer zone, so a device in another timezone cannot shift the weekday.
 */
internal fun shouldScheduleFridayReminder(instant: Instant, canonicalZone: ZoneId): Boolean =
    shouldScheduleFridayReminder(LocalDate.ofInstant(instant, canonicalZone))

/**
 * Converts a canonical prayer date/time into an alarm epoch.
 *
 * Returns null for a missing, blank, legacy "00:00" or malformed value. It never
 * returns 0L and never substitutes midnight, so callers cannot schedule an alarm
 * for an unavailable prayer.
 */
internal fun prayerAlarmEpochMillis(
    dateStr: String,
    timeStr: String?,
    zoneId: ZoneId
): Long? {
    val date = try {
        LocalDate.parse(dateStr)
    } catch (e: Exception) {
        return null
    }
    val dateTime = PrayerTimeParser.parseDateTime(date, timeStr) ?: return null
    return dateTime.atZone(zoneId).toInstant().toEpochMilli()
}

/**
 * Suhoor is derived from Imsak. Missing Imsak therefore means no Suhoor alarm.
 */
internal fun suhoorAlarmEpochMillis(
    dateStr: String,
    imsak: String?,
    zoneId: ZoneId
): Long? {
    val imsakEpoch = prayerAlarmEpochMillis(dateStr, imsak, zoneId) ?: return null
    return imsakEpoch - SUHOOR_OFFSET_MILLIS
}
