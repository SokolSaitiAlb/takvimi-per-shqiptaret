package com.takvimi.shqiptaret.util

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Mathematical utilities for Qibla calculation, magnetic declination correction,
 * true/magnetic heading alignment, and angular smoothing.
 *
 * MATHEMATICAL CONTRACT & REFERENCE CONVENTIONS:
 * ------------------------------------------------
 * 1. TRUE NORTH: 0° reference pointing toward the geographic North Pole.
 * 2. MAGNETIC NORTH: Direction indicated by the Earth's magnetic field lines.
 * 3. MAGNETIC DECLINATION (D):
 *    - Positive (+D): Magnetic North is East of True North (e.g. Balkans/Europe +3°..+6°).
 *    - Negative (-D): Magnetic North is West of True North.
 * 4. HEADING CONVERSIONS:
 *    - True Heading = (Magnetic Heading + Declination) mod 360
 *    - Magnetic Heading = (True Heading - Declination) mod 360
 * 5. QIBLA AZIMUTH (Q_true):
 *    - Sourced from qibla.json with reference="true_north".
 * 6. RELATIVE QIBLA BEARING (R_qibla):
 *    - Clockwise angle from the device's top (heading) to the Kaaba in Mecca.
 *    - R_qibla = (Q_true - True Heading) mod 360
 *      - 0°: Pointing directly at Qibla (ahead)
 *      - 90°: Qibla is directly to the right (East relative to device)
 *      - 180°: Qibla is directly behind (South relative to device)
 *      - 270°: Qibla is directly to the left (West relative to device)
 * 7. SINGLE REFERENCE FRAME (NO DOUBLE DECLINATION):
 *    - Both sensor heading and Qibla target are evaluated in the TRUE NORTH frame.
 */
object QiblaCompass {

    /**
     * Normalizes an angle in degrees into the standard range [0.0, 360.0).
     */
    fun normalizeDegrees(degrees: Float): Float {
        val rem = degrees % 360f
        return if (rem < 0f) rem + 360f else rem
    }

    /**
     * Normalizes a double angle in degrees into the standard range [0.0, 360.0).
     */
    fun normalizeDegrees(degrees: Double): Double {
        val rem = degrees % 360.0
        return if (rem < 0.0) rem + 360.0 else rem
    }

    /**
     * Converts a device magnetic heading to true-north heading using magnetic declination.
     * True Heading = (Magnetic Heading + Declination) mod 360.
     *
     * @param magneticHeading The heading measured from Magnetic North (0..360°)
     * @param declination The magnetic declination (+ for East, - for West)
     * @return The heading measured from True North (0..360°)
     */
    fun magneticToTrueHeading(magneticHeading: Float, declination: Float): Float {
        return normalizeDegrees(magneticHeading + declination)
    }

    /**
     * Converts a true-north heading to magnetic heading.
     * Magnetic Heading = (True Heading - Declination) mod 360.
     *
     * @param trueHeading The heading measured from True North (0..360°)
     * @param declination The magnetic declination (+ for East, - for West)
     * @return The heading measured from Magnetic North (0..360°)
     */
    fun trueToMagneticHeading(trueHeading: Float, declination: Float): Float {
        return normalizeDegrees(trueHeading - declination)
    }

    /**
     * Calculates the relative clockwise angle from device heading to Qibla.
     * Both angles must be in the same reference frame (typically True North).
     *
     * @param deviceHeadingDegrees The device heading (0..360°)
     * @param qiblaAzimuthDegrees The Qibla azimuth (0..360°)
     * @return Clockwise angle in degrees [0..360°) from device top to Qibla.
     */
    fun calculateRelativeQibla(deviceHeadingDegrees: Float, qiblaAzimuthDegrees: Float): Float {
        return normalizeDegrees(qiblaAzimuthDegrees - deviceHeadingDegrees)
    }

    /**
     * Legacy & convenience method: calculates relative Qibla angle between device heading
     * and true-north Qibla azimuth.
     */
    fun calculateRelativeQiblaAngle(deviceHeadingDegrees: Float, qiblaAzimuthDegrees: Float): Float {
        return calculateRelativeQibla(deviceHeadingDegrees, qiblaAzimuthDegrees)
    }

    /**
     * Full transformation: Converts device magnetic heading to True North using declination,
     * then computes relative Qibla bearing against the True North Qibla azimuth.
     *
     * @param deviceMagneticHeading Device heading from magnetic sensor (0..360°)
     * @param qiblaTrueAzimuth Qibla azimuth from True North (0..360°)
     * @param magneticDeclination Magnetic declination (+ for East, - for West, null defaults to 0)
     * @return Clockwise relative angle in degrees [0..360°)
     */
    fun calculateRelativeQiblaWithDeclination(
        deviceMagneticHeading: Float,
        qiblaTrueAzimuth: Float,
        magneticDeclination: Float?
    ): Float {
        val dec = magneticDeclination ?: 0f
        val deviceTrueHeading = magneticToTrueHeading(deviceMagneticHeading, dec)
        return calculateRelativeQibla(deviceTrueHeading, qiblaTrueAzimuth)
    }

    /**
     * Smooths an angular heading transition, properly handling the 0° / 360° boundary
     * by computing the shortest angular delta.
     *
     * @param currentHeading Current smoothed heading in degrees [0..360)
     * @param targetHeading Target new heading from sensor in degrees [0..360)
     * @param factor Smoothing factor between 0.0 (no change) and 1.0 (immediate jump)
     * @return New smoothed heading in degrees [0..360)
     */
    fun smoothHeading(currentHeading: Float, targetHeading: Float, factor: Float = 0.2f): Float {
        val clampedFactor = factor.coerceIn(0.01f, 1.0f)
        // Calculate shortest signed angular difference in [-180, 180]
        val diff = ((targetHeading - currentHeading + 540f) % 360f) - 180f
        return normalizeDegrees(currentHeading + diff * clampedFactor)
    }
}
