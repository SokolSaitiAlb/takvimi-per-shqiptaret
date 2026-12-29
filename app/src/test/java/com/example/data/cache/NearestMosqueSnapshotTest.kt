package com.example.data.cache

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NearestMosqueSnapshotTest {
    private fun snapshot(
        accuracy: Float? = 25f,
        locationTimestamp: Long = 1_000_000L
    ) = NearestMosqueSnapshot(
        mosqueId = "ks_test_01",
        mosqueName = "Xhamia Test",
        mosqueLatitude = 42.66,
        mosqueLongitude = 21.16,
        userLatitude = 42.661,
        userLongitude = 21.161,
        distanceMeters = 140,
        locationAccuracyMeters = accuracy,
        locationTimestampMillis = locationTimestamp,
        calculatedAtMillis = 1_000_000L
    )

    @Test
    fun recentLocationIsFresh() {
        assertTrue(snapshot().isLocationFresh(nowMillis = 1_100_000L))
    }

    @Test
    fun oldOrFutureLocationIsNotFresh() {
        assertFalse(snapshot().isLocationFresh(nowMillis = 3_000_001L))
        assertFalse(snapshot(locationTimestamp = 1_200_000L).isLocationFresh(nowMillis = 1_100_000L))
    }

    @Test
    fun accuracyMustBeKnownAndWithinThreshold() {
        assertTrue(snapshot(accuracy = 100f).hasUsableAccuracy())
        assertFalse(snapshot(accuracy = 250f).hasUsableAccuracy())
        assertFalse(snapshot(accuracy = null).hasUsableAccuracy())
    }
}
