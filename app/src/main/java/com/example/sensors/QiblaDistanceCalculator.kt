package com.example.sensors

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Calculates the great-circle distance from a device location to the Kaaba.
 * The result is a straight-line surface distance, not a road or travel distance.
 */
object QiblaDistanceCalculator {
    private const val EARTH_RADIUS_KM = 6371.0088
    private const val KAABA_LATITUDE = 21.4225
    private const val KAABA_LONGITUDE = 39.8262

    fun calculateKm(latitude: Double, longitude: Double): Double {
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Latitude must be between -90 and 90." }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Longitude must be between -180 and 180." }

        val originLat = Math.toRadians(latitude)
        val destinationLat = Math.toRadians(KAABA_LATITUDE)
        val deltaLat = Math.toRadians(KAABA_LATITUDE - latitude)
        val deltaLon = Math.toRadians(KAABA_LONGITUDE - longitude)

        val a = sin(deltaLat / 2).let { it * it } +
            cos(originLat) * cos(destinationLat) * sin(deltaLon / 2).let { it * it }
        val centralAngle = 2 * atan2(sqrt(a.coerceIn(0.0, 1.0)), sqrt((1.0 - a).coerceAtLeast(0.0)))
        return EARTH_RADIUS_KM * centralAngle
    }
}
