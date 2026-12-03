package com.takvimi.shqiptaret

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.takvimi.shqiptaret.data.PrayerRepository
import com.takvimi.shqiptaret.util.QiblaCompass
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QiblaDataTest {

    private lateinit var context: Context
    private lateinit var repository: PrayerRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = PrayerRepository(context)
    }

    // 17, 18, 19. Real dataset loading verification
    @Test
    fun testPrishtinaQiblaMetadata() {
        val qibla = repository.loadQibla("prishtina")
        assertNotNull(qibla)
        assertEquals(138.0f, qibla.azimuth, 0.5f)
        assertEquals("true_north", qibla.reference)
        assertEquals(5.2f, qibla.magneticDeclinationDegrees, 0.1f)
        assertEquals(133.0f, qibla.magneticNorthAzimuth, 0.5f)
    }

    @Test
    fun testTiraneQiblaMetadata() {
        val qibla = repository.loadQibla("tirane")
        assertNotNull(qibla)
        assertEquals(134.0f, qibla.azimuth, 0.5f)
        assertEquals("true_north", qibla.reference)
        assertEquals(4.9f, qibla.magneticDeclinationDegrees, 0.1f)
        assertEquals(129.0f, qibla.magneticNorthAzimuth, 0.5f)
    }

    @Test
    fun testSkopjeQiblaMetadata() {
        val qibla = repository.loadQibla("skopje")
        assertNotNull(qibla)
        assertEquals(137.0f, qibla.azimuth, 0.5f)
        assertEquals("true_north", qibla.reference)
        assertEquals(5.2f, qibla.magneticDeclinationDegrees, 0.1f)
        assertEquals(132.0f, qibla.magneticNorthAzimuth, 0.5f)
    }

    // 1. 0° normalization
    @Test
    fun testZeroDegreeNormalization() {
        assertEquals(0f, QiblaCompass.normalizeDegrees(0f), 0.001f)
        assertEquals(0.0, QiblaCompass.normalizeDegrees(0.0), 0.001)
    }

    // 2. 360° normalization
    @Test
    fun test360DegreeNormalization() {
        assertEquals(0f, QiblaCompass.normalizeDegrees(360f), 0.001f)
        assertEquals(0f, QiblaCompass.normalizeDegrees(720f), 0.001f)
    }

    // 3. Negative angle normalization
    @Test
    fun testNegativeAngleNormalization() {
        assertEquals(350f, QiblaCompass.normalizeDegrees(-10f), 0.001f)
        assertEquals(180f, QiblaCompass.normalizeDegrees(-180f), 0.001f)
        assertEquals(270f, QiblaCompass.normalizeDegrees(-90f), 0.001f)
    }

    // 4. 359° wrapping
    @Test
    fun test359DegreeWrapping() {
        assertEquals(359.5f, QiblaCompass.normalizeDegrees(359.5f), 0.001f)
        assertEquals(1.0f, QiblaCompass.normalizeDegrees(361.0f), 0.001f)
    }

    // 5. True-north Qibla calculation
    @Test
    fun testTrueNorthQiblaCalculation() {
        // True device heading = 100°, True Qibla = 138° -> Relative = 38°
        val relative = QiblaCompass.calculateRelativeQibla(deviceHeadingDegrees = 100f, qiblaAzimuthDegrees = 138f)
        assertEquals(38f, relative, 0.001f)
    }

    // 6. Magnetic-to-true conversion (Positive & Negative declination)
    @Test
    fun testMagneticToTrueConversion() {
        // Magnetic heading 100°, Declination +5.2° (East) -> True heading = 105.2°
        val trueHeading = QiblaCompass.magneticToTrueHeading(magneticHeading = 100f, declination = 5.2f)
        assertEquals(105.2f, trueHeading, 0.001f)

        // Magnetic heading 10°, Declination -15.0° (West) -> True heading = 355.0°
        val trueHeadingWest = QiblaCompass.magneticToTrueHeading(magneticHeading = 10f, declination = -15.0f)
        assertEquals(355.0f, trueHeadingWest, 0.001f)
    }

    // 7. True-to-magnetic conversion
    @Test
    fun testTrueToMagneticConversion() {
        // True heading 105.2°, Declination +5.2° -> Magnetic heading = 100.0°
        val magHeading = QiblaCompass.trueToMagneticHeading(trueHeading = 105.2f, declination = 5.2f)
        assertEquals(100.0f, magHeading, 0.001f)
    }

    // 8, 9, 10, 11. Relative Qibla bearings (0°, 90°, 180°, 270°)
    @Test
    fun testRelativeQiblaDirections() {
        val qiblaTrue = 134f // Tirana

        // 8. Facing directly at Qibla (134°) -> 0°
        assertEquals(0f, QiblaCompass.calculateRelativeQibla(134f, qiblaTrue), 0.001f)

        // 9. Facing North-West (44°) -> Qibla is 90° to the right
        assertEquals(90f, QiblaCompass.calculateRelativeQibla(44f, qiblaTrue), 0.001f)

        // 10. Facing North-West (314°) -> Qibla is 180° behind
        assertEquals(180f, QiblaCompass.calculateRelativeQibla(314f, qiblaTrue), 0.001f)

        // 11. Facing South-West (224°) -> Qibla is 270° (90° to the left)
        assertEquals(270f, QiblaCompass.calculateRelativeQibla(224f, qiblaTrue), 0.001f)
    }

    // 12. 359° / 0° boundary smoothing
    @Test
    fun testSmoothingAcrossZeroBoundary() {
        // Smoothing from 359° towards 1° should step smoothly through 0°, not swing around 180°
        val smoothed = QiblaCompass.smoothHeading(currentHeading = 359f, targetHeading = 1f, factor = 0.5f)
        assertEquals(0f, smoothed, 0.01f)

        // Smoothing from 2° towards 358°
        val smoothedReverse = QiblaCompass.smoothHeading(currentHeading = 2f, targetHeading = 358f, factor = 0.5f)
        assertEquals(0f, smoothedReverse, 0.01f)
    }

    // 13, 14, 15. Negative, Positive, and Zero Declination with full pipeline
    @Test
    fun testDeclinationVariationsInPipeline() {
        val qiblaTrue = 138f

        // 14. Positive declination (+5.2°)
        // Magnetic heading 132.8° + 5.2° = 138.0° True heading -> Relative = 0° (pointing at Qibla)
        val relPos = QiblaCompass.calculateRelativeQiblaWithDeclination(
            deviceMagneticHeading = 132.8f,
            qiblaTrueAzimuth = qiblaTrue,
            magneticDeclination = 5.2f
        )
        assertEquals(0f, relPos, 0.01f)

        // 13. Negative declination (-10.0°)
        // Magnetic heading 148.0° - 10.0° = 138.0° True heading -> Relative = 0°
        val relNeg = QiblaCompass.calculateRelativeQiblaWithDeclination(
            deviceMagneticHeading = 148.0f,
            qiblaTrueAzimuth = qiblaTrue,
            magneticDeclination = -10.0f
        )
        assertEquals(0f, relNeg, 0.01f)

        // 15. Zero declination (0.0°)
        val relZero = QiblaCompass.calculateRelativeQiblaWithDeclination(
            deviceMagneticHeading = 138.0f,
            qiblaTrueAzimuth = qiblaTrue,
            magneticDeclination = 0f
        )
        assertEquals(0f, relZero, 0.01f)
    }

    // 16. No double declination
    @Test
    fun testNoDoubleDeclination() {
        // Given Prishtina: Qibla True = 138.0°, Declination = +5.2°, Compass Azimuth = 132.8°
        // Option A (True North Frame):
        // Device Magnetic Heading = 100° -> Device True Heading = 105.2°
        // Relative = (138.0° - 105.2°) = 32.8°
        val optA = QiblaCompass.calculateRelativeQiblaWithDeclination(
            deviceMagneticHeading = 100f,
            qiblaTrueAzimuth = 138.0f,
            magneticDeclination = 5.2f
        )

        // Option B (Magnetic Frame):
        // Target Magnetic Azimuth = 132.8°, Device Magnetic Heading = 100°
        // Relative = (132.8° - 100.0°) = 32.8°
        val optB = QiblaCompass.calculateRelativeQibla(
            deviceHeadingDegrees = 100f,
            qiblaAzimuthDegrees = 132.8f
        )

        assertEquals("Option A and Option B must yield identical relative bearing without double-applying declination", optA, optB, 0.01f)
    }
}
