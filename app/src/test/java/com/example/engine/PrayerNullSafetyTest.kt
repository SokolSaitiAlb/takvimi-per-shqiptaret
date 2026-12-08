package com.example.engine

import com.example.data.models.DayPrayerTimes
import com.example.util.displayPrayerTime
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * P3.5 regression suite: missing astronomical prayer times must stay missing.
 * They must never become "00:00", midnight timestamps, or next-prayer values.
 */
class PrayerNullSafetyTest {

    private val date = LocalDate.of(2026, 6, 21)
    private val zone = ZoneId.of("Europe/Belgrade")

    private fun canonical(
        imsak: String? = "02:31",
        fajr: String? = "02:41",
        sunrise: String? = "04:57",
        dhuhr: String? = "12:38",
        asr: String? = "17:55",
        maghrib: String? = "20:17",
        isha: String? = "22:23"
    ) = CanonicalDayPrayerTimes(
        date = date,
        imsak = imsak,
        fajr = fajr,
        sunrise = sunrise,
        dhuhr = dhuhr,
        asr = asr,
        maghrib = maghrib,
        isha = isha,
        metadata = CalculationMetadata(
            calculationMethod = "test",
            latitude = 42.6629,
            longitude = 21.1655,
            timezone = "Europe/Belgrade",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            asrMadhab = "Hanafi",
            highLatitudeRule = "Middle of the night"
        )
    )

    private fun assertNullPreserved(
        fieldName: String,
        canonical: CanonicalDayPrayerTimes,
        read: (DayPrayerTimes) -> String?
    ) {
        val day = canonical.toDayPrayerTimes()
        val value = read(day)
        assertNull("$fieldName must remain null through the canonical bridge", value)
        assertEquals("$fieldName must display as the shared missing marker", "—", displayPrayerTime(value))
    }

    @Test
    fun polarDayCalculationReturnsNullForEveryPrayer() {
        val result = AstronomicalPrayerProvider().calculatePrayerTimes(
            date = date,
            latitude = 69.6492,
            longitude = 18.9553,
            zoneId = ZoneId.of("Europe/Oslo")
        )

        assertNull(result.imsak)
        assertNull(result.fajr)
        assertNull(result.sunrise)
        assertNull(result.dhuhr)
        assertNull(result.asr)
        assertNull(result.maghrib)
        assertNull(result.isha)
        assertNull(result.toDayPrayerTimes().fajr)
    }

    @Test
    fun polarNightCalculationReturnsNullForEveryPrayer() {
        val result = AstronomicalPrayerProvider().calculatePrayerTimes(
            date = LocalDate.of(2026, 12, 21),
            latitude = 69.6492,
            longitude = 18.9553,
            zoneId = ZoneId.of("Europe/Oslo")
        )

        assertNull(result.imsak)
        assertNull(result.fajr)
        assertNull(result.sunrise)
        assertNull(result.dhuhr)
        assertNull(result.asr)
        assertNull(result.maghrib)
        assertNull(result.isha)
    }

    @Test
    fun nullImsakIsPreserved() {
        assertNullPreserved("imsak", canonical(imsak = null)) { it.imsak }
    }

    @Test
    fun nullFajrIsPreserved() {
        assertNullPreserved("fajr", canonical(fajr = null)) { it.fajr }
    }

    @Test
    fun nullSunriseIsPreserved() {
        assertNullPreserved("sunrise", canonical(sunrise = null)) { it.sunrise }
    }

    @Test
    fun nullDhuhrIsPreserved() {
        assertNullPreserved("dhuhr", canonical(dhuhr = null)) { it.dhuhr }
    }

    @Test
    fun nullAsrIsPreserved() {
        assertNullPreserved("asr", canonical(asr = null)) { it.asr }
    }

    @Test
    fun nullMaghribIsPreserved() {
        assertNullPreserved("maghrib", canonical(maghrib = null)) { it.maghrib }
    }

    @Test
    fun nullIshaIsPreserved() {
        assertNullPreserved("isha", canonical(isha = null)) { it.isha }
    }

    @Test
    fun nullFajrMakesImsakUnavailable() {
        // The provider derives Imsak from Fajr, so a missing Fajr must not leave
        // a stale or fabricated Imsak behind.
        val result = AstronomicalPrayerProvider().calculatePrayerTimes(
            date = date,
            latitude = 69.6492,
            longitude = 18.9553,
            zoneId = ZoneId.of("Europe/Oslo")
        )
        assertNull(result.fajr)
        assertNull(result.imsak)
    }

    @Test
    fun validPrayerTimesRemainUnchanged() {
        val result = AstronomicalPrayerProvider().calculatePrayerTimes(
            date = date,
            latitude = 42.6629,
            longitude = 21.1655,
            zoneId = zone,
            profile = PrayerCalculationProfile.MWL
        )

        assertEquals("02:31", result.imsak)
        assertEquals("02:41", result.fajr)
        assertEquals("04:57", result.sunrise)
        assertEquals("12:38", result.dhuhr)
        assertEquals("17:55", result.asr)
        assertEquals("20:17", result.maghrib)
        assertEquals("22:23", result.isha)
    }

    @Test
    fun validWinterPrayerTimesRemainUnchanged() {
        val result = AstronomicalPrayerProvider().calculatePrayerTimes(
            date = LocalDate.of(2026, 12, 21),
            latitude = 42.6629,
            longitude = 21.1655,
            zoneId = zone,
            profile = PrayerCalculationProfile.MWL
        )

        assertEquals("05:10", result.imsak)
        assertEquals("05:20", result.fajr)
        assertEquals("07:02", result.sunrise)
        assertEquals("11:34", result.dhuhr)
        assertEquals("14:23", result.asr)
        assertEquals("16:05", result.maghrib)
        assertEquals("17:41", result.isha)
    }

    @Test
    fun sharedDisplayHelperMapsMissingValuesToEmDash() {
        assertEquals("—", displayPrayerTime(null))
        assertEquals("—", displayPrayerTime(""))
        assertEquals("—", displayPrayerTime("   "))
        assertEquals("—", displayPrayerTime("00:00"))
        assertEquals("—", displayPrayerTime("09:99"))
        assertEquals("—", displayPrayerTime("not-a-time"))
        assertEquals("05:00", displayPrayerTime("05:00"))
    }

    @Test
    fun nextPrayerSkipsNullBlankMidnightAndInvalidTimes() {
        val today = listOf(
            "Imsaku" to null,
            "Sabahu" to "00:00",
            "Lindja e Diellit" to "",
            "Dreka" to "12:38",
            "Ikindia" to null,
            "Akshami" to "20:17",
            "Jacia" to "not-a-time"
        )
        val tomorrow = listOf("Sabahu" to "02:41")

        val info = NextPrayerCalculator().calculate(
            todayPrayers = today,
            tomorrowPrayers = tomorrow,
            currentTime = LocalDateTime.of(date, LocalTime.of(10, 0))
        )

        assertNotNull(info)
        assertEquals("Dreka", info!!.nextPrayerName)
        assertEquals("12:38", info.nextPrayerTimeStr)
        assertNotEquals("00:00", info.nextPrayerTimeStr)
    }

    @Test
    fun allMissingPrayersReturnNoNextPrayer() {
        val today = listOf(
            "Imsaku" to null,
            "Sabahu" to "00:00",
            "Lindja e Diellit" to "",
            "Dreka" to null,
            "Ikindia" to "09:99",
            "Akshami" to null,
            "Jacia" to "not-a-time"
        )

        assertNull(
            NextPrayerCalculator().calculate(
                todayPrayers = today,
                tomorrowPrayers = listOf("Sabahu" to "02:41"),
                currentTime = LocalDateTime.of(date, LocalTime.of(10, 0))
            )
        )
    }

    @Test
    fun afterLastPrayerWithNoValidTomorrowReturnsNoNextPrayer() {
        val today = listOf(
            "Sabahu" to "02:41",
            "Dreka" to "12:38",
            "Jacia" to "22:23"
        )
        val tomorrow = listOf(
            "Sabahu" to null,
            "Dreka" to "00:00",
            "Jacia" to "not-a-time"
        )

        assertNull(
            NextPrayerCalculator().calculate(
                todayPrayers = today,
                tomorrowPrayers = tomorrow,
                currentTime = LocalDateTime.of(date, LocalTime.of(23, 0))
            )
        )
    }

    @Test
    fun validNextPrayerCalculationIsUnchanged() {
        val today = listOf(
            "Imsaku" to "02:31",
            "Sabahu" to "02:41",
            "Lindja e Diellit" to "04:57",
            "Dreka" to "12:38",
            "Ikindia" to "17:55",
            "Akshami" to "20:17",
            "Jacia" to "22:23"
        )

        val info = NextPrayerCalculator().calculate(
            todayPrayers = today,
            tomorrowPrayers = listOf("Sabahu" to "02:41"),
            currentTime = LocalDateTime.of(date, LocalTime.of(10, 0))
        )

        assertNotNull(info)
        assertEquals("Dreka", info!!.nextPrayerName)
        assertEquals("12:38", info.nextPrayerTimeStr)
        assertEquals(LocalDateTime.of(date, LocalTime.of(12, 38)), info.nextPrayerDateTime)
    }
}
