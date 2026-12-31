package com.example.util

import kotlin.math.asin
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Single source of truth for straight-line geographic distance.
 *
 * This is a geodesic estimate (Haversine), not a road/walking route distance.
 */
object GeoDistance {
    private const val EARTH_RADIUS_METERS = 6_371_008.8

    fun isValidCoordinate(latitude: Double, longitude: Double): Boolean =
        latitude.isFinite() &&
            longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0

    fun distanceMeters(
        startLatitude: Double,
        startLongitude: Double,
        endLatitude: Double,
        endLongitude: Double
    ): Int? {
        if (!isValidCoordinate(startLatitude, startLongitude) ||
            !isValidCoordinate(endLatitude, endLongitude)
        ) return null

        val latitudeDelta = Math.toRadians(endLatitude - startLatitude)
        val longitudeDelta = Math.toRadians(endLongitude - startLongitude)
        val startLatitudeRadians = Math.toRadians(startLatitude)
        val endLatitudeRadians = Math.toRadians(endLatitude)

        val haversine = (
            sin(latitudeDelta / 2) * sin(latitudeDelta / 2) +
                cos(startLatitudeRadians) * cos(endLatitudeRadians) *
                sin(longitudeDelta / 2) * sin(longitudeDelta / 2)
            ).coerceIn(0.0, 1.0)

        val centralAngle = 2.0 * asin(sqrt(haversine))
        return (EARTH_RADIUS_METERS * centralAngle).roundToInt()
    }

    /**
     * Approximate walking estimate from straight-line distance only.
     * Actual route distance and ETA must come from a routing provider.
     */
    fun estimatedWalkingMinutes(distanceMeters: Int, metersPerMinute: Double = 80.0): Int {
        require(distanceMeters >= 0) { "Distance cannot be negative" }
        require(metersPerMinute.isFinite() && metersPerMinute > 0.0) {
            "Walking speed must be a positive finite value"
        }
        return ceil(distanceMeters / metersPerMinute).toInt().coerceAtLeast(1)
    }
}
