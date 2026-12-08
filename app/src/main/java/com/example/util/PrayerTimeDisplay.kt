package com.example.util

import com.example.engine.PrayerTimeParser

/**
 * Single missing-value representation shared by Home, Calendar, Offline and widgets.
 * Null, blank, malformed and the legacy "00:00" sentinel render as an em dash.
 * Valid values pass through unchanged.
 */
const val MISSING_PRAYER_TIME = "—"

fun displayPrayerTime(raw: String?): String {
    val value = raw?.trim().orEmpty()
    return if (PrayerTimeParser.isAvailable(value)) value else MISSING_PRAYER_TIME
}
