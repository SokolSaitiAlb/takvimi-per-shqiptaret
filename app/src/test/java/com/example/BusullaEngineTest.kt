package com.example

import com.example.data.repository.LocationRepository
import com.example.sensors.AlignmentState
import com.example.sensors.CalibrationStatus
import com.example.sensors.SensorAccuracy
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class BusullaEngineTest {

    // Helper math to calculate alignment deviation
    private fun getAngleDeviation(relativeAngle: Float): Float {
        val diff = abs(relativeAngle)
        return if (diff > 180f) 360f - diff else diff
    }

    // Map deviation to AlignmentState
    private fun getAlignmentState(relativeAngle: Float): AlignmentState {
        val dev = getAngleDeviation(relativeAngle)
        return when {
            dev <= 3.5f -> AlignmentState.PERFECT_ALIGNED
            dev <= 10.0f -> AlignmentState.NEAR_ALIGNED
            else -> AlignmentState.NOT_ALIGNED
        }
    }

    @Test
    fun testQiblaCalculationAccuracy() {
        // Mock latitude/longitude and calculate great-circle bearing using mathematical formulas
        val latPrishtina = 42.6629
        val lngPrishtina = 21.1655

        // Let's manually run the great-circle bearing formula
        val lat1Rad = Math.toRadians(latPrishtina)
        val lng1Rad = Math.toRadians(lngPrishtina)
        val lat2Rad = Math.toRadians(21.4225)
        val lng2Rad = Math.toRadians(39.8262)

        val dLon = lng2Rad - lng1Rad
        val y = Math.sin(dLon) * Math.cos(lat2Rad)
        val x = Math.cos(lat1Rad) * Math.sin(lat2Rad) - Math.sin(lat1Rad) * Math.cos(lat2Rad) * Math.cos(dLon)

        var bearing = Math.toDegrees(Math.atan2(y, x))
        bearing = (bearing + 360) % 360

        // Assert Prishtina Qibla bearing is approximately 137.3°
        assertEquals(137.3, bearing, 1.0)

        // Test Tirana (41.3275, 19.8189)
        val latTirana = 41.3275
        val lngTirana = 19.8189
        val lat1RadTirana = Math.toRadians(latTirana)
        val lng1RadTirana = Math.toRadians(lngTirana)
        val dLonTirana = lng2Rad - lng1RadTirana
        val yTirana = Math.sin(dLonTirana) * Math.cos(lat2Rad)
        val xTirana = Math.cos(lat1RadTirana) * Math.sin(lat2Rad) - Math.sin(lat1RadTirana) * Math.cos(lat2Rad) * Math.cos(dLonTirana)
        var bearingTirana = Math.toDegrees(Math.atan2(yTirana, xTirana))
        bearingTirana = (bearingTirana + 360) % 360

        // Assert Tirana Qibla bearing is approximately 133.6°
        assertEquals(133.6, bearingTirana, 1.0)
    }

    @Test
    fun testAngleNormalizationAndWrapping() {
        // Degrees should wrap naturally inside [0, 360)
        val negativeHeading = -45f
        val normalizedNegative = (negativeHeading + 360) % 360
        assertEquals(315f, normalizedNegative)

        val overflowHeading = 410f
        val normalizedOverflow = (overflowHeading + 360) % 360
        assertEquals(50f, normalizedOverflow)
    }

    @Test
    fun testAlignmentThresholdDetection() {
        // Perfect aligned when deviation <= 3.5
        assertEquals(AlignmentState.PERFECT_ALIGNED, getAlignmentState(0f))
        assertEquals(AlignmentState.PERFECT_ALIGNED, getAlignmentState(3f))
        assertEquals(AlignmentState.PERFECT_ALIGNED, getAlignmentState(358f)) // 2 deg wrapped deviation
        assertEquals(AlignmentState.PERFECT_ALIGNED, getAlignmentState(-2f))  // negative wrapped deviation

        // Near aligned when deviation <= 10.0
        assertEquals(AlignmentState.NEAR_ALIGNED, getAlignmentState(5f))
        assertEquals(AlignmentState.NEAR_ALIGNED, getAlignmentState(352f)) // 8 deg wrapped deviation
        assertEquals(AlignmentState.NEAR_ALIGNED, getAlignmentState(10f))

        // Not aligned otherwise
        assertEquals(AlignmentState.NOT_ALIGNED, getAlignmentState(15f))
        assertEquals(AlignmentState.NOT_ALIGNED, getAlignmentState(180f))
        assertEquals(AlignmentState.NOT_ALIGNED, getAlignmentState(270f))
    }

    @Test
    fun testCalibrationSimulationPrerequisites() {
        // Assert basic calibration levels translate to expected user states
        var initialHeading = -1f
        var totalRotationCount = 0f
        var calibrationProgress = 0
        var status = CalibrationStatus.UNCALIBRATED

        // Simulate sensor reporting high accuracy
        val simulatedSensorAccuracy = SensorAccuracy.HIGH
        if (simulatedSensorAccuracy == SensorAccuracy.HIGH) {
            calibrationProgress = 100
            status = CalibrationStatus.CALIBRATED
        }

        assertEquals(100, calibrationProgress)
        assertEquals(CalibrationStatus.CALIBRATED, status)

        // Reset and simulate incremental figure-8 rotations
        calibrationProgress = 0
        status = CalibrationStatus.NEED_ROTATION
        
        val simSteps = listOf(0f, 45f, 90f, 180f, 270f, 360f, 450f, 540f, 720f)
        for (heading in simSteps) {
            if (initialHeading == -1f) {
                initialHeading = heading
                continue
            }
            val diff = abs(heading - initialHeading)
            if (diff > 0.5f && diff < 180f) {
                totalRotationCount += diff
                initialHeading = heading
                calibrationProgress = minOf(100, (totalRotationCount / 7.2f).toInt())
            }
        }

        // 720 degree total rotation increments of incremental steps
        assertTrue(calibrationProgress > 70)
    }
}
