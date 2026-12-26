package com.example.sensors

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaDistanceCalculatorTest {
    @Test
    fun kaabaCoordinatesProduceZeroDistance() {
        assertEquals(0.0, QiblaDistanceCalculator.calculateKm(21.4225, 39.8262), 0.001)
    }

    @Test
    fun pristinaCoordinatesProducePlausibleGreatCircleDistance() {
        val distance = QiblaDistanceCalculator.calculateKm(42.6629, 21.1655)
        assertTrue("Expected a distance within a plausible Kosovo-to-Makkah range, got $distance km", distance in 2500.0..3000.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLatitudeOutsideValidRange() {
        QiblaDistanceCalculator.calculateKm(91.0, 20.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonFiniteCoordinates() {
        QiblaDistanceCalculator.calculateKm(Double.NaN, 20.0)
    }
}
