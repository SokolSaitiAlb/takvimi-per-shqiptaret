package com.example.engine

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.data.preferences.PrayerCalculationSettings
import org.junit.Assert.*
import org.junit.Test
import java.text.SimpleDateFormat
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

class CanonicalPrayerCalculatorTest {

    private val calculator = CanonicalPrayerCalculator()
    private val date = LocalDate.of(2026, 5, 1)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    private val prishtinaContext = CanonicalPrayerContext(
        latitude = 42.6629,
        longitude = 21.1655,
        timezone = ZoneId.of("Europe/Belgrade"),
        countryCode = "xk",
        locality = "Prishtinë",
        municipality = "Prishtinë",
        selectedProfileId = null,
        locationSource = CanonicalLocationSource.MANUAL_COORDINATES,
        regionalProfile = null
    )

    private fun prefs(
        method: String = "Muslim World League (MWL)",
        asr: String = "Standard (Shafi, Maliki, Hanbali)",
        highLatitude: String = "Middle of the night"
    ): PrayerCalculationSettings {
        return PrayerCalculationSettings(
            calculationMethod = method,
            asrMadhab = asr,
            highLatitudeRule = highLatitude
        )
    }

    @Test
    fun identicalInputsAreDeterministic() {
        val first = calculator.calculate(date, prishtinaContext, prefs())
        val second = calculator.calculate(date, prishtinaContext, prefs())

        assertEquals(first.fajr, second.fajr)
        assertEquals(first.sunrise, second.sunrise)
        assertEquals(first.dhuhr, second.dhuhr)
        assertEquals(first.asr, second.asr)
        assertEquals(first.maghrib, second.maghrib)
        assertEquals(first.isha, second.isha)
        assertEquals(first.imsak, second.imsak)
    }

    @Test
    fun differentGeographicCoordinatesProduceDistinctTimes() {
        val hamburgContext = CanonicalPrayerContext(
            latitude = 53.551,
            longitude = 9.9941,
            timezone = ZoneId.of("Europe/Berlin"),
            countryCode = "de",
            locality = "Hamburg",
            municipality = "Hamburg",
            selectedProfileId = null,
            locationSource = CanonicalLocationSource.MANUAL_COORDINATES,
            regionalProfile = null
        )

        val prishtina = calculator.calculate(date, prishtinaContext, prefs())
        val hamburg = calculator.calculate(date, hamburgContext, prefs())

        assertNotEquals(prishtina.fajr, hamburg.fajr)
        assertNotEquals(prishtina.sunrise, hamburg.sunrise)
        assertNotEquals(prishtina.maghrib, hamburg.maghrib)
    }

    @Test
    fun calculationMetadataReflectsTheCanonicalContext() {
        val result = calculator.calculate(date, prishtinaContext, prefs())

        assertEquals(prishtinaContext.latitude, result.metadata.latitude, 0.0)
        assertEquals(prishtinaContext.longitude, result.metadata.longitude, 0.0)
        assertEquals(prishtinaContext.timezone.id, result.metadata.timezone)
    }

    @Test
    fun mwlMethodAnglesArePreserved() {
        val result = calculator.calculate(date, prishtinaContext, prefs())

        assertEquals(18.0, result.metadata.fajrAngle, 0.0001)
        assertEquals(17.0, result.metadata.ishaAngle, 0.0001)
    }

    @Test
    fun regionalMethodAnglesArePreservedWithoutMinuteCorrections() {
        val result = calculator.calculate(
            date,
            prishtinaContext,
            prefs(method = "Regional Reference (Kosova)", asr = "Hanafi")
        )

        assertEquals(18.0, result.metadata.fajrAngle, 0.0001)
        assertEquals(16.5, result.metadata.ishaAngle, 0.0001)
        assertEquals("Hanafi", result.metadata.asrMadhab)
    }

    @Test
    fun mwlBuiltInDhuhrAdjustmentIsNotErased() {
        assertEquals(
            "Adhan 1.2.1 MWL owns a +1 minute Dhuhr method adjustment",
            1,
            CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters.methodAdjustments.dhuhr
        )

        val result = calculator.calculate(date, prishtinaContext, prefs())

        val mwlParameters = CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters.apply {
            fajrAngle = 18.0
            ishaAngle = 17.0
            madhab = Madhab.SHAFI
            highLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT
        }
        val expectedMwl = directTimes(mwlParameters)

        val zeroedParameters = CalculationMethod.OTHER.parameters.apply {
            fajrAngle = 18.0
            ishaAngle = 17.0
            madhab = Madhab.SHAFI
            highLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            adjustments = PrayerAdjustments(0, 0, 0, 0, 0, 0)
        }
        val zeroed = directTimes(zeroedParameters)

        assertEquals("Provider must preserve the MWL method's built-in Dhuhr adjustment", expectedMwl, result.dhuhr)
        assertNotEquals("Zeroing all adjustments would visibly change Dhuhr", zeroed, result.dhuhr)
    }

    @Test
    fun asrShadowFactorPreservesHanafiAndStandard() {
        val standard = calculator.calculate(date, prishtinaContext, prefs(asr = "Standard (Shafi, Maliki, Hanbali)"))
        val hanafi = calculator.calculate(date, prishtinaContext, prefs(asr = "Hanafi"))

        val standardAsr = LocalTime.parse(standard.asr, timeFormatter)
        val hanafiAsr = LocalTime.parse(hanafi.asr, timeFormatter)

        assertTrue("Hanafi Asr must be later than Standard Asr", hanafiAsr.isAfter(standardAsr))
        assertEquals("Standard (Shafi'i)", standard.metadata.asrMadhab)
        assertEquals("Hanafi", hanafi.metadata.asrMadhab)
    }

    @Test
    fun imsakRemainsExactlyTenMinutesBeforeFajr() {
        val result = calculator.calculate(date, prishtinaContext, prefs())

        val imsak = LocalTime.parse(result.imsak, timeFormatter)
        val fajr = LocalTime.parse(result.fajr, timeFormatter)
        assertEquals(10L, Duration.between(imsak, fajr).toMinutes())
        assertEquals(10, result.metadata.imsakOffsetMinutes)
    }

    @Test
    fun ummAlQuraIshaIntervalRemainsNinetyMinutes() {
        val result = calculator.calculate(
            date,
            prishtinaContext,
            prefs(method = "Umm Al-Qura University, Makkah")
        )

        val maghrib = LocalTime.parse(result.maghrib, timeFormatter)
        val isha = LocalTime.parse(result.isha, timeFormatter)
        assertEquals(90L, Duration.between(maghrib, isha).toMinutes())
    }

    @Test
    fun highLatitudeRuleIsMappedAndAffectsHighLatitudeResults() {
        val hamburgContext = CanonicalPrayerContext(
            latitude = 53.551,
            longitude = 9.9941,
            timezone = ZoneId.of("Europe/Berlin"),
            countryCode = "de",
            locality = "Hamburg",
            municipality = "Hamburg",
            selectedProfileId = null,
            locationSource = CanonicalLocationSource.MANUAL_COORDINATES,
            regionalProfile = null
        )
        val summerDate = LocalDate.of(2026, 6, 21)

        val middle = calculator.calculate(
            summerDate,
            hamburgContext,
            prefs(highLatitude = "Middle of the night")
        )
        val seventh = calculator.calculate(
            summerDate,
            hamburgContext,
            prefs(highLatitude = "Seventh of the night")
        )

        assertEquals("Middle of the night", middle.metadata.highLatitudeRule)
        assertEquals("Seventh of the night", seventh.metadata.highLatitudeRule)
        assertNotEquals(middle.fajr, seventh.fajr)
        assertNotEquals(middle.isha, seventh.isha)
    }

    private fun directTimes(parameters: com.batoulapps.adhan.CalculationParameters): String {
        val coordinates = Coordinates(prishtinaContext.latitude, prishtinaContext.longitude)
        val dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val times = PrayerTimes(coordinates, dateComponents, parameters)
        val formatter = SimpleDateFormat("HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(prishtinaContext.timezone)
        }
        return formatter.format(times.dhuhr)
    }
}
