package com.example

import com.example.data.kmsh.KmshCountdownCalculator
import com.example.data.kmsh.KmshPrayerTimes
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression tests for BACKEND-03.22: KMSH countdown consistency.
 *
 * Ensures the unavailable/invalid states never produce a misleading "00:00:00"
 * sentinel that could be rendered as "0 sek" alongside a Regional next prayer.
 */
class KmshCountdownConsistencyTest {

    private fun suppliedSchedule(): KmshPrayerTimes = KmshPrayerTimes(
        date = "2026-12-29", countryCode = "xk", cityKey = "xk-746-prishtine-15126",
        cityName = "Prishtine", timezone = "Europe/Belgrade",
        fajr = "05:19", sunrise = "07:01", dhuhr = "11:42",
        asr = "14:02", maghrib = "16:18", isha = "17:57"
    )

    private fun at(hour: Int, minute: Int): ZonedDateTime =
        ZonedDateTime.of(2026, 12, 29, hour, minute, 0, 0, ZoneId.of("Europe/Belgrade"))

    @Test
    fun dhuhrBoundary_at1142_nextIsIkindiaAt1402() {
        val result = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(11, 42))
        assertNotNull(result)
        val (name, time, remaining) = result!!
        assertEquals("Ikindia", name)
        assertEquals("14:02", time)
        // 14:02 - 11:42 = 2h20m = 8400s
        assertEquals(8400L, remaining)
    }

    @Test
    fun dhuhrBoundary_before1142_nextIsDrekaAt1142() {
        val result = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(11, 41))
        assertNotNull(result)
        val (name, time, remaining) = result!!
        assertEquals("Dreka", name)
        assertEquals("11:42", time)
        assertEquals(60L, remaining)
    }

    @Test
    fun dhuhrBoundary_after1142_countdownNonNegative() {
        val result = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(11, 42))
        assertNotNull(result)
        assertTrue(result!!.third >= 0)
    }

    @Test
    fun malformedTimes_returnsNull_notSentinel() {
        val bad = suppliedSchedule().copy(fajr = "not-a-time")
        assertNull(KmshCountdownCalculator.computeNext(bad, at(10, 0)))
    }

    @Test
    fun missingTime_returnsNull_notSentinel() {
        val bad = suppliedSchedule().copy(isha = "")
        assertNull(KmshCountdownCalculator.computeNext(bad, at(10, 0)))
    }

    @Test
    fun validSchedule_neverReturnsZeroSentinelString() {
        // computeNext returns null or a real remaining count; it never emits "00:00:00".
        // The "00:00:00" sentinel lives only in the ViewModel flow and is now removed.
        val result = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(10, 0))
        assertNotNull(result)
        val countdown = KmshCountdownCalculator.formatCountdown(result!!.third)
        // A valid mid-morning countdown must not be the ambiguous all-zero sentinel
        // unless remaining is genuinely 0 (not the case here at 10:00).
        assertTrue(countdown != "00:00:00")
    }

    @Test
    fun ishaRollover_nextDayFajr_nonNegative() {
        // After Isha (17:57), next becomes Fajri of next day with positive countdown.
        val result = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(18, 0))
        assertNotNull(result)
        val (name, time, remaining) = result!!
        assertEquals("Fajri", name)
        assertEquals("05:19", time)
        assertTrue(remaining > 0)
    }

    @Test
    fun injectedDateIsUsedEvenWhenDifferentFromMachineDate() {
        val result = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(10, 0))
        assertNotNull(result)
        val (name, time, remaining) = result!!
        assertEquals("Dreka", name)
        assertEquals("11:42", time)
        assertEquals(6120L, remaining)
    }

    @Test
    fun tomorrowFajrUsesDateRelativeToInjectedNow() {
        val result = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(18, 0))
        assertNotNull(result)
        val (name, time, remaining) = result!!
        assertEquals("Fajri", name)
        assertEquals("05:19", time)
        assertEquals(40740L, remaining)
    }

    @Test
    fun midnightBoundaryUsesInjectedDate() {
        val result = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(0, 0))
        assertNotNull(result)
        val (name, time, remaining) = result!!
        assertEquals("Fajri", name)
        assertEquals("05:19", time)
        assertEquals(19140L, remaining)
    }

    @Test
    fun calculationIsDeterministicAcrossRepeatedRuns() {
        val first = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(10, 30))
        val second = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(10, 30))
        val third = KmshCountdownCalculator.computeNext(suppliedSchedule(), at(10, 30))
        assertNotNull(first)
        assertEquals(first, second)
        assertEquals(first, third)
    }
}