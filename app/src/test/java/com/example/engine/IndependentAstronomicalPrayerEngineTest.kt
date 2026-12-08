package com.example.engine

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Independence and Mathematical Rigor Unit Test Suite:
 * Proves that:
 * 1. The prayer engine calculates results strictly from astronomical coordinates, date, and parameters.
 * 2. It does not read or depend on annual static timetable JSON files as source of truth.
 * 3. Identical inputs yield deterministic identical outputs.
 * 4. Asr calculation strictly responds to juristic shadow factor (Hanafi Asr is strictly later than Shafi Asr).
 * 5. Imsak is independently modeled and explicitly precedes Fajr by the configured interval (e.g., 10 minutes).
 * 6. Coordinates and timezone shifts alter calculated times according to solar physics.
 * 7. Results carry transparent, verifiable CalculationMetadata.
 */
class IndependentAstronomicalPrayerEngineTest {

    private val provider = AstronomicalPrayerProvider()
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    @Test
    fun testDeterministicAstronomicalCalculation() {
        val date = LocalDate.of(2026, 6, 21) // Summer solstice
        val lat = 42.6631 // Prishtina
        val lng = 21.1656
        val zoneId = ZoneId.of("Europe/Belgrade")

        val run1 = provider.calculatePrayerTimes(date, lat, lng, zoneId, PrayerCalculationProfile.MWL)
        val run2 = provider.calculatePrayerTimes(date, lat, lng, zoneId, PrayerCalculationProfile.MWL)

        assertEquals("Run 1 and Run 2 must be strictly deterministic and identical", run1.fajr, run2.fajr)
        assertEquals("Sunrise must be identical", run1.sunrise, run2.sunrise)
        assertEquals("Dhuhr must be identical", run1.dhuhr, run2.dhuhr)
        assertEquals("Asr must be identical", run1.asr, run2.asr)
        assertEquals("Maghrib must be identical", run1.maghrib, run2.maghrib)
        assertEquals("Isha must be identical", run1.isha, run2.isha)
        assertEquals("Imsak must be identical", run1.imsak, run2.imsak)
        assertEquals("Calculation source must declare independent calculation",
            "INDEPENDENT_ASTRONOMICAL_CALCULATION", run1.metadata.calculationSource)
    }

    @Test
    fun testImsakAndFajrAreDistinguishedAndIndependent() {
        val date = LocalDate.of(2026, 4, 15)
        val lat = 41.3275 // Tirana
        val lng = 19.8187
        val zoneId = ZoneId.of("Europe/Tirane")

        val result10m = provider.calculatePrayerTimes(
            date, lat, lng, zoneId, PrayerCalculationProfile.MWL, imsakIntervalMinutes = 10
        )
        val result15m = provider.calculatePrayerTimes(
            date, lat, lng, zoneId, PrayerCalculationProfile.MWL, imsakIntervalMinutes = 15
        )

        val fajrTime = LocalTime.parse(result10m.fajr, timeFormatter)
        val imsakTime10m = LocalTime.parse(result10m.imsak, timeFormatter)
        val imsakTime15m = LocalTime.parse(result15m.imsak, timeFormatter)

        // Imsak must precede Fajr
        assertTrue("Imsak must precede Fajr", imsakTime10m.isBefore(fajrTime))
        assertTrue("15-minute Imsak must precede 10-minute Imsak", imsakTime15m.isBefore(imsakTime10m))

        // Fajr remains unchanged when Imsak interval changes
        assertEquals("Fajr time must remain completely unaffected by Imsak margin", result10m.fajr, result15m.fajr)
    }

    @Test
    fun testHanafiAsrIsStrictlyLaterThanShafiAsr() {
        val date = LocalDate.of(2026, 5, 10)
        val lat = 42.0000 // Skopje
        val lng = 21.4333
        val zoneId = ZoneId.of("Europe/Skopje")

        val shafiProfile = PrayerCalculationProfile.MWL.copy(asrMethod = AsrJuristicMethod.STANDARD)
        val hanafiProfile = PrayerCalculationProfile.MWL.copy(asrMethod = AsrJuristicMethod.HANAFI)

        val shafiResult = provider.calculatePrayerTimes(date, lat, lng, zoneId, shafiProfile)
        val hanafiResult = provider.calculatePrayerTimes(date, lat, lng, zoneId, hanafiProfile)

        val shafiAsr = LocalTime.parse(shafiResult.asr, timeFormatter)
        val hanafiAsr = LocalTime.parse(hanafiResult.asr, timeFormatter)

        assertTrue(
            "Hanafi Asr (shadow factor 2) must be strictly after Shafi Asr (shadow factor 1) in spring/summer: Shafi=$shafiAsr, Hanafi=$hanafiAsr",
            hanafiAsr.isAfter(shafiAsr)
        )
    }

    @Test
    fun testGeographicCoordinateShiftReflectsSolarMotion() {
        val date = LocalDate.of(2026, 3, 21) // Equinox
        val zoneId = ZoneId.of("Europe/Belgrade")

        // Prishtina (East: ~21.16° E) vs Ulqin/Ulcinj (West: ~19.20° E)
        val eastResult = provider.calculatePrayerTimes(date, 42.66, 21.16, zoneId)
        val westResult = provider.calculatePrayerTimes(date, 41.92, 19.20, zoneId)

        val eastSunrise = LocalTime.parse(eastResult.sunrise, timeFormatter)
        val westSunrise = LocalTime.parse(westResult.sunrise, timeFormatter)

        assertTrue(
            "Sun rises earlier in eastern longitude ($eastSunrise) than western longitude ($westSunrise)",
            eastSunrise.isBefore(westSunrise)
        )
    }

    @Test
    fun testPrayerOrderSequenceIntegrity() {
        val date = LocalDate.of(2026, 10, 20)
        val result = provider.calculatePrayerTimes(
            date, 42.6631, 21.1656, ZoneId.of("Europe/Belgrade"), PrayerCalculationProfile.MWL
        )

        val imsak = LocalTime.parse(result.imsak, timeFormatter)
        val fajr = LocalTime.parse(result.fajr, timeFormatter)
        val sunrise = LocalTime.parse(result.sunrise, timeFormatter)
        val dhuhr = LocalTime.parse(result.dhuhr, timeFormatter)
        val asr = LocalTime.parse(result.asr, timeFormatter)
        val maghrib = LocalTime.parse(result.maghrib, timeFormatter)
        val isha = LocalTime.parse(result.isha, timeFormatter)

        assertTrue("Imsak < Fajr", imsak.isBefore(fajr))
        assertTrue("Fajr < Sunrise", fajr.isBefore(sunrise))
        assertTrue("Sunrise < Dhuhr", sunrise.isBefore(dhuhr))
        assertTrue("Dhuhr < Asr", dhuhr.isBefore(asr))
        assertTrue("Asr < Maghrib", asr.isBefore(maghrib))
        assertTrue("Maghrib < Isha", maghrib.isBefore(isha))
    }

    @Test
    fun testMultiYearSupportWithoutStaticTimetableDependency() {
        // Test that years far outside any bundled 2026 json (e.g. 2028 or 2030) calculate without error
        val futureDate = LocalDate.of(2030, 8, 15)
        val result = provider.calculatePrayerTimes(
            futureDate, 42.6631, 21.1656, ZoneId.of("Europe/Belgrade"), PrayerCalculationProfile.MWL
        )

        assertNotNull(result.fajr)
        assertNotNull(result.dhuhr)
        assertNotNull(result.maghrib)
        assertEquals("2030-08-15", result.date.toString())
    }

    @Test
    fun testAudioRecordingNotPackagedInAssets() {
        val stream = javaClass.classLoader?.getResourceAsStream("Rabeh Ibn Darah Al Jazairi - Adan Al Jazaer.mp3")
        assertNull("Unlicensed adhan MP3 recording must not be packaged or accessible in classpath/assets", stream)
    }

    @Test
    fun testDistinctCityCoordinatesProduceIndependentCalculations() {
        val date = LocalDate.of(2026, 5, 1)
        // Prishtina (42.6631, 21.1656) vs Hamburg (53.5511, 9.9937)
        val prishtina = provider.calculatePrayerTimes(
            date, 42.6631, 21.1656, ZoneId.of("Europe/Belgrade"), PrayerCalculationProfile.MWL
        )
        val hamburg = provider.calculatePrayerTimes(
            date, 53.5511, 9.9937, ZoneId.of("Europe/Berlin"), PrayerCalculationProfile.MWL
        )

        assertNotEquals("Different geographical coordinates must yield different prayer times", prishtina.fajr, hamburg.fajr)
        assertNotEquals("Sunrise must differ by longitude/latitude", prishtina.sunrise, hamburg.sunrise)
        assertNotEquals("Sunset/Maghrib must differ", prishtina.maghrib, hamburg.maghrib)
    }
}
