package com.takvimi.shqiptaret.model

import kotlinx.serialization.Serializable

/**
 * Qibla directional metadata for a specific geographic locality.
 *
 * @param azimuth Clockwise bearing in degrees [0..360) from True North.
 * @param reference Coordinate reference frame ("true_north").
 * @param magneticDeclination Geomagnetic declination angle (+ for East, - for West).
 * @param compassAzimuth Compass bearing in degrees [0..360) from Magnetic North.
 */
@Serializable
data class QiblaData(
    val azimuth: Float,
    val reference: String = "true_north",
    val magneticDeclination: Float? = null,
    val compassAzimuth: Float? = null
) {
    /** True North azimuth in degrees [0..360) */
    val trueNorthAzimuth: Float
        get() = azimuth

    /** Magnetic declination in degrees (+ for East, - for West) */
    val magneticDeclinationDegrees: Float
        get() = magneticDeclination ?: 0f

    /** Magnetic / Compass azimuth in degrees [0..360) */
    val magneticNorthAzimuth: Float
        get() = compassAzimuth ?: ((azimuth - magneticDeclinationDegrees + 360f) % 360f)
}
