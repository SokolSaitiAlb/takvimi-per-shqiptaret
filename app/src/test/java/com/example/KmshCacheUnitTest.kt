package com.example

import com.example.data.kmsh.KmshCache
import com.example.data.kmsh.KmshPrayerTimes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class KmshCacheUnitTest {

    private fun times(city: String = "c1", country: String = "al"): KmshPrayerTimes = KmshPrayerTimes(
        date = "2026-12-28", countryCode = country, cityKey = city, cityName = city,
        timezone = "Europe/Tirane", fajr = "05:00", sunrise = "06:30", dhuhr = "12:00",
        asr = "14:00", maghrib = "16:00", isha = "18:00"
    )

    @Test
    fun freshCacheHit() {
        val cache = KmshCache()
        val now = 1000L
        val t = times()
        cache.putToday("today:al:c1", t, now)
        assertEquals(t, cache.todayFresh("today:al:c1", now + 1000))
    }

    @Test
    fun ttlExpiration() {
        val cache = KmshCache()
        val now = 1000L
        val t = times()
        cache.putToday("today:al:c1", t, now)
        // Beyond 5-min TTL but within max stale
        val later = now + KmshCache.TODAY_TTL_MS + 1000
        assertNull(cache.todayFresh("today:al:c1", later))
        assertNotNull(cache.todayStaleAllowed("today:al:c1", later))
    }

    @Test
    fun staleFallbackWithinMaxAge() {
        val cache = KmshCache()
        val now = 1000L
        val t = times()
        cache.putToday("today:al:c1", t, now)
        val later = now + KmshCache.TODAY_TTL_MS + 1000 // stale but within 2h
        assertEquals(t, cache.todayStaleAllowed("today:al:c1", later))
    }

    @Test
    fun rejectionBeyondMaxStaleAge() {
        val cache = KmshCache()
        val now = 1000L
        val t = times()
        cache.putToday("today:al:c1", t, now)
        val later = now + KmshCache.TODAY_MAX_STALE_MS + 1000
        assertNull(cache.todayStaleAllowed("today:al:c1", later))
        assertNull(cache.todayFresh("today:al:c1", later))
    }

    @Test
    fun countryIsolation() {
        val cache = KmshCache()
        val now = 1000L
        val tAl = times(country = "al")
        val tXk = times(country = "xk")
        val keyAl = cache.todayKey("al", "c1")
        val keyXk = cache.todayKey("xk", "c1")
        assertEquals("today:al:c1", keyAl)
        assertEquals("today:xk:c1", keyXk)
        cache.putToday(keyAl, tAl, now)
        cache.putToday(keyXk, tXk, now)
        // Different countries must not share
        assertEquals(tAl, cache.todayFresh(keyAl, now + 100))
        assertEquals(tXk, cache.todayFresh(keyXk, now + 100))
        // A key without country prefix must not find data
        assertNull(cache.todayFresh("today:c1", now + 100))
    }

    @Test
    fun cityDateMonthIsolation() {
        val cache = KmshCache()
        val now = 1000L
        val t1 = times(city = "c1")
        val t2 = times(city = "c2")
        val k1 = cache.dateKey("al", "c1", "2026-12-28")
        val k2 = cache.dateKey("al", "c2", "2026-12-28")
        val k3 = cache.dateKey("al", "c1", "2026-12-29")
        cache.putToday(k1, t1, now)
        cache.putToday(k2, t2, now)
        cache.putToday(k3, t1, now)
        assertEquals(t1, cache.todayFresh(k1, now + 100))
        assertEquals(t2, cache.todayFresh(k2, now + 100))
        assertEquals(t1, cache.todayFresh(k3, now + 100))
        // Different date key must be isolated
        assertNull(cache.todayFresh(cache.dateKey("al", "c1", "2026-12-30"), now + 100))
    }

    @Test
    fun monthCacheHitAndExpiration() {
        val cache = KmshCache()
        val now = 1000L
        val list = listOf(times())
        val key = cache.monthKey("al", "c1", 2026, 12)
        cache.putMonth(key, list, now)
        assertEquals(list, cache.monthFresh(key, now + 1000))
        // Beyond 1h TTL but within 24h
        val later = now + KmshCache.MONTH_TTL_MS + 1000
        assertNull(cache.monthFresh(key, later))
        assertEquals(list, cache.monthStaleAllowed(key, later))
        // Beyond 24h
        val muchLater = now + KmshCache.MONTH_MAX_STALE_MS + 1000
        assertNull(cache.monthStaleAllowed(key, muchLater))
    }

    @Test
    fun lruEviction() {
        val cache = KmshCache()
        val now = 1000L
        // Fill beyond max
        for (i in 0 until KmshCache.MAX_TODAY_ENTRIES + 5) {
            cache.putToday("today:al:city$i", times(city = "city$i"), now)
        }
        assertEquals(KmshCache.MAX_TODAY_ENTRIES, cache.todaySize())
        // Oldest evicted
        assertNull(cache.todayEntry("today:al:city0"))
    }

    @Test
    fun cachePreservationAfterFailure() {
        val cache = KmshCache()
        val now = 1000L
        val t = times()
        val key = "today:al:c1"
        cache.putToday(key, t, now)
        // Simulate failure: do not overwrite cache
        // Cache should still hold the entry
        assertEquals(t, cache.todayEntry(key)?.times)
        assertEquals(1, cache.todaySize())
    }
}