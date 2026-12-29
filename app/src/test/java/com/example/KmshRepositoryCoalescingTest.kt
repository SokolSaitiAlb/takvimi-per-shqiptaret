package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.kmsh.KmshPrayerRepository
import com.example.data.kmsh.KmshPrayerTimes
import com.example.data.preferences.KmshPreferencesManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KmshRepositoryCoalescingTest {

    private fun times(city: String = "c1", country: String = "al"): KmshPrayerTimes = KmshPrayerTimes(
        date = "2026-12-28", countryCode = country, cityKey = city, cityName = city,
        timezone = "Europe/Tirane", fajr = "05:00", sunrise = "06:30", dhuhr = "12:00",
        asr = "14:00", maghrib = "16:00", isha = "18:00", syncedAt = 0L
    )

    private fun repoWithFake(fetchCount: java.util.concurrent.atomic.AtomicInteger, gate: CompletableDeferred<Unit>? = null): KmshPrayerRepository {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KmshPreferencesManager(context)
        val client = object : com.example.data.kmsh.KmshApiClient() {
            override suspend fun fetchToday(country: String, city: String): Result<KmshPrayerTimes> {
                fetchCount.incrementAndGet()
                gate?.await()
                return Result.success(times(city, country))
            }
        }
        return KmshPrayerRepository(context, prefs, client)
    }

    @Test
    fun sameKeyCoalescing_oneFetch() = runBlocking {
        val count = java.util.concurrent.atomic.AtomicInteger(0)
        val gate = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KmshPreferencesManager(context)
        val client = object : com.example.data.kmsh.KmshApiClient() {
            override suspend fun fetchToday(country: String, city: String): Result<KmshPrayerTimes> {
                count.incrementAndGet()
                started.complete(Unit)
                gate.await()
                return Result.success(times(city, country))
            }
        }
        val repo = KmshPrayerRepository(context, prefs, client)

        val d1 = async { repo.syncToday("al", "c1", "c1", "Europe/Tirane") }
        started.await() // ensure job1 holds mutex and is in fetch

        val d2 = async { repo.syncToday("al", "c1", "c1", "Europe/Tirane") }
        // d2 is now waiting on the mutex

        gate.complete(Unit)
        val r1 = d1.await()
        val r2 = d2.await()

        assertEquals(1, count.get())
        assertEquals(times(), r1.getOrThrow())
        assertEquals(times(), r2.getOrThrow())
    }

    @Test
    fun cachePreservedAfterFailure() = runBlocking {
        val count = java.util.concurrent.atomic.AtomicInteger(0)
        val client = object : com.example.data.kmsh.KmshApiClient() {
            override suspend fun fetchToday(country: String, city: String): Result<KmshPrayerTimes> {
                count.incrementAndGet()
                return Result.failure(Exception("network"))
            }
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KmshPreferencesManager(context)
        val repo = KmshPrayerRepository(context, prefs, client)

        // Pre-populate cache with a valid entry (stale but within max stale age)
        val t = times()
        val now = System.currentTimeMillis()
        repo.cacheForTesting.putToday(repo.cacheForTesting.todayKey("al", "c1"), t, now - 10 * 60 * 1000L) // 10 min ago (stale, within 2h)

        val r2 = repo.syncToday("al", "c1", "c1", "Europe/Tirane")
        // Stale fallback should return cached
        assertTrue(r2.isSuccess)
        assertEquals(t, r2.getOrThrow())
        // Fetch was attempted
        assertEquals(1, count.get())
    }

    @Test
    fun differentKeysIndependent() = runBlocking {
        val count = java.util.concurrent.atomic.AtomicInteger(0)
        val gateA = CompletableDeferred<Unit>()
        val gateB = CompletableDeferred<Unit>()
        val client = object : com.example.data.kmsh.KmshApiClient() {
            override suspend fun fetchToday(country: String, city: String): Result<KmshPrayerTimes> {
                count.incrementAndGet()
                if (city == "c1") gateA.await() else gateB.await()
                return Result.success(times(city, country))
            }
        }
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = KmshPreferencesManager(context)
        val repo = KmshPrayerRepository(context, prefs, client)

        val d1 = async { repo.syncToday("al", "c1", "c1", "Europe/Tirane") }
        val d2 = async { repo.syncToday("al", "c2", "c2", "Europe/Tirane") }
        kotlinx.coroutines.yield()
        kotlinx.coroutines.yield()

        // Both should have started (different keys)
        // Release both
        gateA.complete(Unit)
        gateB.complete(Unit)
        val r1 = d1.await()
        val r2 = d2.await()
        assertTrue(r1.isSuccess)
        assertTrue(r2.isSuccess)
        assertEquals(2, count.get())
    }
}