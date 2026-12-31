package com.example.data.cache

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NearestMosqueCacheTest {
    private fun app(): Application = ApplicationProvider.getApplicationContext()

    private fun validSnapshot() = NearestMosqueSnapshot(
        mosqueId = "ks_test_01",
        mosqueName = "Xhamia Test",
        mosqueLatitude = 42.66,
        mosqueLongitude = 21.16,
        userLatitude = 42.661,
        userLongitude = 21.161,
        distanceMeters = 140,
        locationAccuracyMeters = 18f,
        locationTimestampMillis = 1_000_000L,
        calculatedAtMillis = 1_000_000L
    )

    @Test
    fun saveAndDecode_roundTrip() = runBlocking {
        val cache = NearestMosqueCache(app())
        cache.clear()
        cache.save(validSnapshot())
        val decoded = cache.snapshot.first()
        assertNotNull(decoded)
        assertEquals("ks_test_01", decoded!!.mosqueId)
        assertEquals(140, decoded.distanceMeters)
        assertEquals(18f, decoded.locationAccuracyMeters)
    }

    @Test
    fun invalidCoordinates_rejectedOnSave() = runBlocking {
        val cache = NearestMosqueCache(app())
        cache.clear()
        val bad = validSnapshot().copy(mosqueLatitude = 999.0)
        try {
            cache.save(bad)
            org.junit.Assert.fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
        val result = cache.snapshot.first()
        assertNull(result)
    }

    @Test
    fun invalidAccuracy_rejectedOnSave() = runBlocking {
        val cache = NearestMosqueCache(app())
        cache.clear()
        val bad = validSnapshot().copy(locationAccuracyMeters = Float.NaN)
        try {
            cache.save(bad)
            org.junit.Assert.fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun clear_removesSnapshot() = runBlocking {
        val cache = NearestMosqueCache(app())
        cache.save(validSnapshot())
        cache.clear()
        val result = cache.snapshot.first()
        assertNull(result)
    }
}