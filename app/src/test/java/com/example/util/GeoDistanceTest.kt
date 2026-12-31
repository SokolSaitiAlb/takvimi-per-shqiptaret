package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoDistanceTest {
    @Test
    fun identicalCoordinatesHaveZeroDistance() {
        assertEquals(0, GeoDistance.distanceMeters(42.66, 21.16, 42.66, 21.16))
    }

    @Test
    fun knownPrishtinaMosqueCoordinatesProducePlausibleStraightLineDistance() {
        val distance = GeoDistance.distanceMeters(
            42.6634849, 21.1662557,
            42.6330593, 21.1494128
        )
        assertTrue(distance != null && distance in 3_500..3_700)
    }

    @Test
    fun invalidCoordinatesAreRejected() {
        assertFalse(GeoDistance.isValidCoordinate(91.0, 21.0))
        assertFalse(GeoDistance.isValidCoordinate(42.0, 181.0))
        assertFalse(GeoDistance.isValidCoordinate(Double.NaN, 21.0))
        assertNull(GeoDistance.distanceMeters(42.0, 21.0, 91.0, 21.0))
    }

    @Test
    fun walkingEstimateRoundsUpAndNeverReturnsZero() {
        assertEquals(1, GeoDistance.estimatedWalkingMinutes(1))
        assertEquals(2, GeoDistance.estimatedWalkingMinutes(81))
        assertEquals(3, GeoDistance.estimatedWalkingMinutes(161))
    }

    @Test
    fun nanAndInfiniteCoordinatesAreRejected() {
        assertFalse(GeoDistance.isValidCoordinate(Double.NaN, 21.0))
        assertFalse(GeoDistance.isValidCoordinate(42.0, Double.NaN))
        assertFalse(GeoDistance.isValidCoordinate(Double.POSITIVE_INFINITY, 21.0))
        assertFalse(GeoDistance.isValidCoordinate(42.0, Double.NEGATIVE_INFINITY))
        assertNull(GeoDistance.distanceMeters(Double.NaN, 21.0, 42.0, 21.0))
    }

    @Test
    fun negativeDistanceInputThrows() {
        try {
            GeoDistance.estimatedWalkingMinutes(-1)
            org.junit.Assert.fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun invalidSpeedThrows() {
        try {
            GeoDistance.estimatedWalkingMinutes(100, 0.0)
            org.junit.Assert.fail("expected IllegalArgumentException")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun antipodalCoordinatesProduceHalfCircumference() {
        val d = GeoDistance.distanceMeters(0.0, 0.0, 0.0, 180.0)
        assertTrue(d != null && d in 20_000_000..20_030_000)
    }
}