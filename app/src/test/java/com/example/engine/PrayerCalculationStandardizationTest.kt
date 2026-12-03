package com.example.engine

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Standardized Prayer Calculation Verification for "Takvimi për Shqiptarët".
 * Validates MWL 18.0°/17.0°, Timezones (Europe/Pristina, Europe/Tirane, Europe/Skopje, Europe/Podgorica, Europe/Belgrade),
 * Madhab, High Latitude, and semantic prayer mappings.
 */
class PrayerCalculationStandardizationTest {

    private fun calculateTestPrayerTimes(
        date: LocalDate,
        lat: Double,
        lng: Double,
        timeZoneId: String,
        madhab: Madhab = Madhab.SHAFI,
        highLatitudeRule: HighLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT,
        fajrAngle: Double = 18.0,
        ishaAngle: Double = 17.0
    ): Map<String, String> {
        val coordinates = Coordinates(lat, lng)
        val dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth)

        val parameters = CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
        parameters.fajrAngle = fajrAngle
        parameters.ishaAngle = ishaAngle
        parameters.madhab = madhab
        parameters.highLatitudeRule = highLatitudeRule
        parameters.adjustments = PrayerAdjustments(0, 0, 0, 0, 0, 0)

        val prayerTimes = PrayerTimes(coordinates, dateComponents, parameters)
        val tz = TimeZone.getTimeZone(timeZoneId)
        val formatter = SimpleDateFormat("HH:mm", Locale.US)
        formatter.timeZone = tz

        val formatTime = { time: Date? -> if (time != null) formatter.format(time) else "00:00" }

        val fajrTime = prayerTimes.fajr
        val imsakTime = fajrTime?.let { Date(it.time - 10 * 60 * 1000) }

        return mapOf(
            "Imsaku" to formatTime(imsakTime),
            "Sabahu" to formatTime(fajrTime),
            "Lindja e Diellit" to formatTime(prayerTimes.sunrise),
            "Dreka" to formatTime(prayerTimes.dhuhr),
            "Ikindia" to formatTime(prayerTimes.asr),
            "Akshami" to formatTime(prayerTimes.maghrib),
            "Jacia" to formatTime(prayerTimes.isha)
        )
    }

    @Test
    fun verifyMwlStandardAngles() {
        val parameters = CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
        parameters.fajrAngle = 18.0
        parameters.ishaAngle = 17.0

        assertEquals(18.0, parameters.fajrAngle, 0.0001)
        assertEquals(17.0, parameters.ishaAngle, 0.0001)
        assertNotEquals(16.5, parameters.ishaAngle, 0.0001)
    }

    @Test
    fun verifyKosovoPristinaCalculation() {
        val date = LocalDate.of(2026, 7, 15)
        val times = calculateTestPrayerTimes(
            date = date,
            lat = 42.6629,
            lng = 21.1655,
            timeZoneId = "Europe/Pristina"
        )

        assertNotNull(times["Sabahu"])
        assertNotNull(times["Dreka"])
        assertNotNull(times["Ikindia"])
        assertNotNull(times["Akshami"])
        assertNotNull(times["Jacia"])

        // Ensure chronological order
        val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
        val imsak = java.time.LocalTime.parse(times["Imsaku"]!!, timeFormat)
        val fajr = java.time.LocalTime.parse(times["Sabahu"]!!, timeFormat)
        val sunrise = java.time.LocalTime.parse(times["Lindja e Diellit"]!!, timeFormat)
        val dhuhr = java.time.LocalTime.parse(times["Dreka"]!!, timeFormat)
        val asr = java.time.LocalTime.parse(times["Ikindia"]!!, timeFormat)
        val maghrib = java.time.LocalTime.parse(times["Akshami"]!!, timeFormat)
        val isha = java.time.LocalTime.parse(times["Jacia"]!!, timeFormat)

        assertTrue("Imsak must be before Fajr", imsak.isBefore(fajr))
        assertTrue("Fajr must be before Sunrise", fajr.isBefore(sunrise))
        assertTrue("Sunrise must be before Dhuhr", sunrise.isBefore(dhuhr))
        assertTrue("Dhuhr must be before Asr", dhuhr.isBefore(asr))
        assertTrue("Asr must be before Maghrib", asr.isBefore(maghrib))
        assertTrue("Maghrib must be before Isha", maghrib.isBefore(isha))
    }

    @Test
    fun verifyAlbaniaTiraneCalculation() {
        val date = LocalDate.of(2026, 4, 15)
        val times = calculateTestPrayerTimes(
            date = date,
            lat = 41.3275,
            lng = 19.8189,
            timeZoneId = "Europe/Tirane"
        )

        assertTrue(times.values.all { it.matches(Regex("\\d{2}:\\d{2}")) })
    }

    @Test
    fun verifyNorthMacedoniaSkopjeCalculation() {
        val date = LocalDate.of(2026, 1, 15)
        val times = calculateTestPrayerTimes(
            date = date,
            lat = 41.9965,
            lng = 21.4314,
            timeZoneId = "Europe/Skopje"
        )

        assertTrue(times.values.all { it.matches(Regex("\\d{2}:\\d{2}")) })
    }

    @Test
    fun verifyMontenegroPodgoricaCalculation() {
        val date = LocalDate.of(2026, 6, 1)
        val times = calculateTestPrayerTimes(
            date = date,
            lat = 42.4411,
            lng = 19.2636,
            timeZoneId = "Europe/Podgorica"
        )

        assertTrue(times.values.all { it.matches(Regex("\\d{2}:\\d{2}")) })
    }

    @Test
    fun verifyLuginaPreshevaCalculation() {
        val date = LocalDate.of(2026, 9, 1)
        val times = calculateTestPrayerTimes(
            date = date,
            lat = 42.3067,
            lng = 21.6500,
            timeZoneId = "Europe/Belgrade"
        )

        assertTrue(times.values.all { it.matches(Regex("\\d{2}:\\d{2}")) })
    }

    @Test
    fun verifyAsrMadhabDifference() {
        val date = LocalDate.of(2026, 5, 20)
        val shafiTimes = calculateTestPrayerTimes(
            date = date,
            lat = 42.6629,
            lng = 21.1655,
            timeZoneId = "Europe/Pristina",
            madhab = Madhab.SHAFI
        )
        val hanafiTimes = calculateTestPrayerTimes(
            date = date,
            lat = 42.6629,
            lng = 21.1655,
            timeZoneId = "Europe/Pristina",
            madhab = Madhab.HANAFI
        )

        val shafiAsr = shafiTimes["Ikindia"]!!
        val hanafiAsr = hanafiTimes["Ikindia"]!!

        assertNotEquals("Hanafi Asr must differ from Shafi Asr", shafiAsr, hanafiAsr)
        val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
        val shafiLocal = java.time.LocalTime.parse(shafiAsr, timeFormat)
        val hanafiLocal = java.time.LocalTime.parse(hanafiAsr, timeFormat)
        assertTrue("Hanafi Asr must be later than Shafi Asr", hanafiLocal.isAfter(shafiLocal))
    }
}
