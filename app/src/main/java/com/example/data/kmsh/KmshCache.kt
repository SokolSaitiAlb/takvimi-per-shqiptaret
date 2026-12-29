package com.example.data.kmsh

import java.util.LinkedHashMap

/**
 * Pure JVM cache for KMSH prayer times. No Android dependencies.
 *
 * Policies:
 *  - Today/date entries: fresh TTL 5 min, max stale age 2 h, LRU max 200.
 *  - Month entries: fresh TTL 1 h, max stale age 24 h, LRU max 50.
 *  - Stale fallback only within max stale age; beyond that, entries are preserved but not returned as valid.
 *  - Failed/malformed responses are never cached (caller decides).
 */
class KmshCache {
    data class TodayEntry(val times: KmshPrayerTimes, val cachedAt: Long)
    data class MonthEntry(val times: List<KmshPrayerTimes>, val cachedAt: Long)

    companion object {
        const val TODAY_TTL_MS = 5 * 60 * 1000L
        const val TODAY_MAX_STALE_MS = 2 * 60 * 60 * 1000L
        const val MONTH_TTL_MS = 60 * 60 * 1000L
        const val MONTH_MAX_STALE_MS = 24 * 60 * 60 * 1000L
        const val MAX_TODAY_ENTRIES = 200
        const val MAX_MONTH_ENTRIES = 50
    }

    private val todayCache = object : LinkedHashMap<String, TodayEntry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, TodayEntry>?): Boolean = size > MAX_TODAY_ENTRIES
    }
    private val monthCache = object : LinkedHashMap<String, MonthEntry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, MonthEntry>?): Boolean = size > MAX_MONTH_ENTRIES
    }

    // --- Today/date ---

    fun todayFresh(key: String, now: Long): KmshPrayerTimes? {
        val e = todayCache[key] ?: return null
        return if (now - e.cachedAt < TODAY_TTL_MS) e.times else null
    }

    fun todayStaleAllowed(key: String, now: Long): KmshPrayerTimes? {
        val e = todayCache[key] ?: return null
        return if (now - e.cachedAt < TODAY_MAX_STALE_MS) e.times else null
    }

    fun todayEntry(key: String): TodayEntry? = todayCache[key]

    fun putToday(key: String, times: KmshPrayerTimes, now: Long) {
        todayCache[key] = TodayEntry(times, now)
    }

    fun todaySize(): Int = todayCache.size

    // --- Month ---

    fun monthFresh(key: String, now: Long): List<KmshPrayerTimes>? {
        val e = monthCache[key] ?: return null
        return if (now - e.cachedAt < MONTH_TTL_MS) e.times else null
    }

    fun monthStaleAllowed(key: String, now: Long): List<KmshPrayerTimes>? {
        val e = monthCache[key] ?: return null
        return if (now - e.cachedAt < MONTH_MAX_STALE_MS) e.times else null
    }

    fun monthEntry(key: String): MonthEntry? = monthCache[key]

    fun putMonth(key: String, times: List<KmshPrayerTimes>, now: Long) {
        monthCache[key] = MonthEntry(times, now)
    }

    fun monthSize(): Int = monthCache.size

    // --- Helpers for cache key construction (country-isolated) ---

    fun todayKey(country: String, cityKey: String): String = "today:$country:$cityKey"
    fun dateKey(country: String, cityKey: String, date: String): String = "date:$country:$cityKey:$date"
    fun monthKey(country: String, cityKey: String, year: Int, month: Int): String = "month:$country:$cityKey:$year-$month"
}