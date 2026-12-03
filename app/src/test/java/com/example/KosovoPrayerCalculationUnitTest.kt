package com.example

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.ui.screens.setup.SetupState
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class KosovoPrayerCalculationUnitTest {

    @Test
    fun testKosovoCanonicalAdhanParameters() {
        val parameters = CalculationMethod.OTHER.parameters.also {
            it.fajrAngle = 18.0
            it.ishaAngle = 16.5
            it.madhab = Madhab.HANAFI
        }

        assertEquals("Fajr angle for Kosovo must be 18.0°", 18.0, parameters.fajrAngle, 0.001)
        assertEquals("Isha angle for Kosovo must be 16.5°", 16.5, parameters.ishaAngle, 0.001)
        assertEquals("Asr madhab for Kosovo must be HANAFI", Madhab.HANAFI, parameters.madhab)
    }

    @Test
    fun testKosovoPrayerTimesCalculation() {
        val parameters = CalculationMethod.OTHER.parameters.also {
            it.fajrAngle = 18.0
            it.ishaAngle = 16.5
            it.madhab = Madhab.HANAFI
        }

        // Prishtina coordinates
        val coordinates = Coordinates(42.6629, 21.1655)
        val dateComponents = DateComponents(2026, 3, 20)

        val prayerTimes = PrayerTimes(coordinates, dateComponents, parameters)

        assertNotNull("Calculated prayer times must not be null", prayerTimes)
        assertNotNull("Fajr must not be null", prayerTimes.fajr)
        assertNotNull("Sunrise must not be null", prayerTimes.sunrise)
        assertNotNull("Dhuhr must not be null", prayerTimes.dhuhr)
        assertNotNull("Asr must not be null", prayerTimes.asr)
        assertNotNull("Maghrib must not be null", prayerTimes.maghrib)
        assertNotNull("Isha must not be null", prayerTimes.isha)

        // Chronological order verification
        assertTrue("Fajr must precede sunrise", prayerTimes.fajr.before(prayerTimes.sunrise))
        assertTrue("Sunrise must precede dhuhr", prayerTimes.sunrise.before(prayerTimes.dhuhr))
        assertTrue("Dhuhr must precede asr", prayerTimes.dhuhr.before(prayerTimes.asr))
        assertTrue("Asr must precede maghrib", prayerTimes.asr.before(prayerTimes.maghrib))
        assertTrue("Maghrib must precede isha", prayerTimes.maghrib.before(prayerTimes.isha))
    }

    @Test
    fun testHanafiAsrIsStrictlyLaterThanShafiAsr() {
        val coordinates = Coordinates(42.6629, 21.1655)
        val dateComponents = DateComponents(2026, 6, 21) // Summer solstice

        val hanafiParams = CalculationMethod.OTHER.parameters.also {
            it.fajrAngle = 18.0
            it.ishaAngle = 16.5
            it.madhab = Madhab.HANAFI
        }
        val shafiParams = CalculationMethod.OTHER.parameters.also {
            it.fajrAngle = 18.0
            it.ishaAngle = 16.5
            it.madhab = Madhab.SHAFI
        }

        val hanafiTimes = PrayerTimes(coordinates, dateComponents, hanafiParams)
        val shafiTimes = PrayerTimes(coordinates, dateComponents, shafiParams)

        assertTrue(
            "Hanafi Asr must occur after Shafi Asr due to 2x shadow length rule",
            hanafiTimes.asr.after(shafiTimes.asr)
        )
    }

    @Test
    fun testSetupStatePreservesCanonicalCountryCode() {
        val kosovoState = SetupState(
            autoDetectedLocation = "Prishtinë",
            countryCode = "XK",
            customAnglesFajr = 18.0,
            customAnglesIsha = 16.5,
            asrMadhab = "Hanafi"
        )
        assertEquals("XK", kosovoState.countryCode)
        assertEquals(18.0, kosovoState.customAnglesFajr, 0.001)
        assertEquals(16.5, kosovoState.customAnglesIsha, 0.001)
        assertEquals("Hanafi", kosovoState.asrMadhab)

        val albaniaState = SetupState(
            autoDetectedLocation = "Tiranë",
            countryCode = "AL"
        )
        assertEquals("AL", albaniaState.countryCode)

        val macedoniaState = SetupState(
            autoDetectedLocation = "Shkup",
            countryCode = "MK"
        )
        assertEquals("MK", macedoniaState.countryCode)

        val montenegroState = SetupState(
            autoDetectedLocation = "Ulqin",
            countryCode = "ME"
        )
        assertEquals("ME", montenegroState.countryCode)

        val serbiaState = SetupState(
            autoDetectedLocation = "Preshevë",
            countryCode = "RS"
        )
        assertEquals("RS", serbiaState.countryCode)

        val diasporaState = SetupState(
            autoDetectedLocation = "Gjenevë",
            countryCode = "CH"
        )
        assertEquals("CH", diasporaState.countryCode)
    }
}
