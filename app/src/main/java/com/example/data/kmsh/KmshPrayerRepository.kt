package com.example.data.kmsh

import android.content.Context
import com.example.data.preferences.KmshPreferencesManager
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository for KMSH prayer times.
 *
 * Uses [KmshCache] (pure JVM, bounded LRU, TTL + max stale age, country-isolated keys).
 * Per-key mutex coalescing. Stale fallback within max stale age.
 * No persistent storage (no migration). City/source selection persisted via DataStore.
 */
class KmshPrayerRepository(
    private val context: Context,
    private val preferences: KmshPreferencesManager,
    private val client: KmshApiClient,
    private val cache: KmshCache = KmshCache()
) {
    private val coalescer = KmshRequestCoalescer()

    val sourceFlow: Flow<PrayerTimeSource> = preferences.sourceFlow
    val citySelectionFlow: Flow<KmshCitySelection?> = preferences.citySelectionFlow

    suspend fun setSource(source: PrayerTimeSource) = preferences.setSource(source)

    suspend fun saveCitySelection(selection: KmshCitySelection) {
        preferences.saveCitySelection(selection)
    }

    suspend fun fetchCities(country: String? = null): Result<List<KmshCity>> =
        client.fetchCities(country).map { it.authoritativeCities() }

    suspend fun syncToday(country: String, cityKey: String, cityName: String, timezone: String): Result<KmshPrayerTimes> {
        val cacheKey = cache.todayKey(country, cityKey)
        return coalescer.coalesce(cacheKey) {
            val now = System.currentTimeMillis()
            val fresh = cache.todayFresh(cacheKey, now)
            if (fresh != null) return@coalesce Result.success(fresh)
            val res = client.fetchToday(country, cityKey)
            if (res.isSuccess) {
                val times = res.getOrThrow().copy(cityName = cityName, timezone = timezone)
                cache.putToday(cacheKey, times, now)
                preferences.setLastSyncedAt(now)
                Result.success(times)
            } else {
                val stale = cache.todayStaleAllowed(cacheKey, now)
                if (stale != null) Result.success(stale) else res
            }
        }
    }

    suspend fun syncTodayAll(): Result<List<KmshPrayerTimes>> {
        val cacheKey = "today-all"
        return coalescer.coalesce(cacheKey) {
            val res = client.fetchTodayAll()
            if (res.isSuccess) {
                val now = System.currentTimeMillis()
                val list = res.getOrThrow().cities.map { e ->
                    KmshPrayerTimes(
                        date = e.date.take(10),
                        countryCode = e.countryCode ?: e.country?.take(2) ?: "al",
                        cityKey = e.key,
                        cityName = e.name,
                        timezone = e.timezone,
                        fajr = e.times.fajr,
                        sunrise = e.times.sunrise,
                        dhuhr = e.times.dhuhr,
                        asr = e.times.asr,
                        maghrib = e.times.maghrib,
                        isha = e.times.isha
                    )
                }
                list.forEach { t ->
                    cache.putToday(cache.todayKey(t.countryCode, t.cityKey), t, now)
                }
                Result.success(list)
            } else {
                res.map { emptyList() }
            }
        }
    }

    suspend fun syncMonth(country: String, cityKey: String, year: Int, month: Int): Result<List<KmshPrayerTimes>> {
        val cacheKey = cache.monthKey(country, cityKey, year, month)
        return coalescer.coalesce(cacheKey) {
            val now = System.currentTimeMillis()
            val fresh = cache.monthFresh(cacheKey, now)
            if (fresh != null) return@coalesce Result.success(fresh)
            val res = client.fetchMonthly(country, cityKey, "%04d-%02d".format(year, month))
            if (res.isSuccess) {
                val tz = KmshCitySelection.defaultTimezone(country)
                val list = res.getOrThrow().map { t ->
                    t.copy(cityName = t.cityName, timezone = tz)
                }
                cache.putMonth(cacheKey, list, now)
                Result.success(list)
            } else {
                val stale = cache.monthStaleAllowed(cacheKey, now)
                if (stale != null) Result.success(stale) else res.map { emptyList() }
            }
        }
    }

    suspend fun syncDate(country: String, cityKey: String, cityName: String, timezone: String, date: String): Result<KmshPrayerTimes> {
        val cacheKey = cache.dateKey(country, cityKey, date)
        return coalescer.coalesce(cacheKey) {
            val now = System.currentTimeMillis()
            val fresh = cache.todayFresh(cacheKey, now)
            if (fresh != null) return@coalesce Result.success(fresh)
            val res = client.fetchTimes(country, cityKey, date)
            if (res.isSuccess) {
                val times = res.getOrThrow().copy(cityName = cityName, timezone = timezone, date = date)
                cache.putToday(cacheKey, times, now)
                Result.success(times)
            } else {
                val stale = cache.todayStaleAllowed(cacheKey, now)
                if (stale != null) Result.success(stale) else res
            }
        }
    }

    fun cachedTimes(country: String, cityKey: String): KmshPrayerTimes? = cache.todayFresh(cache.todayKey(country, cityKey), System.currentTimeMillis())
        ?: cache.todayStaleAllowed(cache.todayKey(country, cityKey), System.currentTimeMillis())

    suspend fun resolveNearestCity(
        latitude: Double,
        longitude: Double,
        cities: List<KmshCity>,
        coordinateLookup: (KmshCity) -> Pair<Double, Double>?
    ): KmshCity? {
        var best: Pair<KmshCity, Double>? = null
        for (c in cities) {
            val coords = coordinateLookup(c) ?: continue
            val d = haversineKm(latitude, longitude, coords.first, coords.second)
            if (best == null || d < best!!.second) best = c to d
        }
        return best?.first
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return r * c
    }

    // Expose cache for testing
    internal val cacheForTesting: KmshCache get() = cache
}