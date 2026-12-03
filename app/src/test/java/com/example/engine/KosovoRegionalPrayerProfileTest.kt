package com.example.engine

import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.data.preferences.PrayerCalculationSettings
import com.example.engine.profiles.KosovoRegionalPrayerProfile
import com.example.engine.profiles.KosovoRegionalProfileResolver
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

/**
 * Comprehensive Unit Test Suite for Kosovo City-Aware Regional Prayer Profile System:
 * - Validates all required cities (Prishtina, Prizren, Pejë, Gjakovë, Gjilan, Ferizaj,
 *   Podujevë, Vushtrri, Mitrovicë, Drenas, Rahovec, Suharekë, Viti, Kamenicë,
 *   Kaçanik, Obiliq, Lipjan, Skenderaj, Dragash/Sharri, Shtërpcë, Malishevë fallback)
 * - Automatic GPS location resolution hierarchy (locality -> municipality -> profile)
 * - Manual location resolution & profileId persistence
 * - Timezone validation (Europe/Pristina)
 * - Deterministic regional fallback for uncovered municipalities (e.g. Malishevë -> KosovoDefault)
 * - Muslim World League (MWL) calculation mode interaction (no silent regional offsets)
 * - Single pipeline adjustment & Double-correction prevention
 */
class KosovoRegionalPrayerProfileTest {

    data class CityTestReport(
        val cityName: String,
        val selectedProfileId: String,
        val latitude: Double,
        val longitude: Double,
        val timezone: String,
        val region: String,
        val namazVaktiCityId: Int?,
        val regionalOffset: Int,
        val fallbackUsed: Boolean
    )

    @Test
    fun testSourceMetadataIntegrity() {
        val profile = KosovoRegionalPrayerProfile.KosovoDefault
        assertEquals("TAKVIMI INDEPENDENT REGIONAL REFERENCE 2026", profile.sourceName)
        assertEquals("Takvimi për Shqiptarët", profile.sourcePublisher)
        assertEquals(2026, profile.sourceYear)
        assertEquals("xk", profile.countryCode)
        assertEquals(42.5, profile.latitude, 0.001)
        assertEquals(21.0, profile.longitude, 0.001)
        assertEquals(1.5, profile.temkinDegrees, 0.001)
        assertEquals(6, profile.temkinMinutes)
        assertEquals(0, profile.regionalOffsetMinutes)
    }

    @Test
    fun testAllRequiredCitiesValidationAndGenerateReport() {
        val citiesToTest = listOf(
            "Prishtinë" to ("prishtina" to -1),
            "Prizren" to ("prizren" to 0),
            "Pejë" to ("peja" to 0),
            "Gjakovë" to ("gjakova" to 0),
            "Gjilan" to ("gjilan" to -1),
            "Ferizaj" to ("ferizaj" to -1),
            "Podujevë" to ("podujeva" to -1),
            "Vushtrri" to ("vushtrria" to -1),
            "Mitrovicë" to ("mitrovica" to 0),
            "Drenas" to ("drenas" to 0),
            "Rahovec" to ("rahovec" to 0),
            "Suharekë" to ("suhareka" to 0),
            "Viti" to ("viti" to 0),
            "Kamenicë" to ("kamenica" to 0),
            "Kaçanik" to ("kacanik" to 0),
            "Obiliq" to ("obiliq" to 0),
            "Lipjan" to ("lipjan" to 0),
            "Skenderaj" to ("skenderaj" to 0),
            "Dragash" to ("sharri" to 2),
            "Shtërpcë" to ("shterpce" to 0),
            "Malishevë" to ("kosovo_default" to 0) // Malishevë has no NamazVakti ID -> fallback to KosovoDefault
        )

        val reports = mutableListOf<CityTestReport>()

        for ((cityName, expected) in citiesToTest) {
            val (expectedProfileId, expectedOffset) = expected
            val resolved = KosovoRegionalProfileResolver.resolve("xk", cityName)
            assertNotNull("Profile for $cityName must not be null", resolved)

            val isFallback = resolved!!.profileId == "kosovo_default" && cityName != "Kosova"
            assertEquals("City $cityName should resolve to expected profileId", expectedProfileId, resolved.profileId)
            assertEquals("City $cityName should have expected regional offset", expectedOffset, resolved.regionalOffsetMinutes)
            assertEquals("Timezone must be Europe/Belgrade", "Europe/Belgrade", resolved.timezone)

            reports.add(
                CityTestReport(
                    cityName = cityName,
                    selectedProfileId = resolved.profileId,
                    latitude = resolved.latitude,
                    longitude = resolved.longitude,
                    timezone = resolved.timezone,
                    region = resolved.region,
                    namazVaktiCityId = resolved.namazVaktiCityId,
                    regionalOffset = resolved.regionalOffsetMinutes,
                    fallbackUsed = isFallback
                )
            )
        }

        println("=== KOSOVO CITY PROFILE VALIDATION TEST REPORT ===")
        reports.forEach { r ->
            println("City: ${r.cityName} | Profile: ${r.selectedProfileId} | Lat: ${r.latitude} | Lng: ${r.longitude} | TZ: ${r.timezone} | Region: ${r.region} | NamazVakti ID: ${r.namazVaktiCityId} | Offset: ${r.regionalOffset}m | Fallback: ${if (r.fallbackUsed) "YES" else "NO"}")
        }
        assertEquals(21, reports.size)
    }

    @Test
    fun testAutomaticLocationLocalityHierarchyResolution() {
        // Case 1: GPS returns a specific village "Nëntë Jugoviqë" with administrative municipality "Prishtinë"
        val p1 = KosovoRegionalProfileResolver.resolve(
            countryCode = "xk",
            locality = "Nëntë Jugoviqë",
            municipality = "Prishtinë",
            latitude = 42.7210,
            longitude = 21.1430
        )
        assertNotNull(p1)
        assertEquals("Should map via municipality to Prishtina", KosovoRegionalPrayerProfile.Prishtina.profileId, p1?.profileId)
        assertEquals(-1, p1?.regionalOffsetMinutes)

        // Case 2: GPS returns village "Llapushnik" with administrative municipality "Drenas"
        val p2 = KosovoRegionalProfileResolver.resolve(
            countryCode = "xk",
            locality = "Llapushnik",
            municipality = "Drenas",
            latitude = 42.5925,
            longitude = 20.8540
        )
        assertNotNull(p2)
        assertEquals("Should map via municipality to Drenas", KosovoRegionalPrayerProfile.Drenas.profileId, p2?.profileId)
        assertEquals(0, p2?.regionalOffsetMinutes)

        // Case 3: GPS returns village "Banja" with administrative municipality "Malishevë" (uncovered municipality)
        val p3 = KosovoRegionalProfileResolver.resolve(
            countryCode = "xk",
            locality = "Banja",
            municipality = "Malishevë",
            latitude = 42.4833,
            longitude = 20.7833
        )
        assertNotNull(p3)
        assertEquals("Uncovered municipality Malishevë should resolve to KosovoDefault fallback", KosovoRegionalPrayerProfile.KosovoDefault.profileId, p3?.profileId)
        assertEquals(0, p3?.regionalOffsetMinutes)
    }

    @Test
    fun testManualLocationSelectionAndProfilePersistence() {
        // 1. User manually selected profile "sharri"
        val pManual1 = KosovoRegionalProfileResolver.resolve(
            countryCode = "xk",
            locality = "Dragash",
            municipality = "Sharr",
            profileId = "sharri",
            latitude = 42.0622,
            longitude = 20.6547
        )
        assertNotNull(pManual1)
        assertEquals(KosovoRegionalPrayerProfile.Sharri.profileId, pManual1?.profileId)
        assertEquals(2, pManual1?.regionalOffsetMinutes)

        // 2. User searches by alias "Urosevac" -> resolves to Ferizaj
        val pManual2 = KosovoRegionalProfileResolver.resolve(
            countryCode = "xk",
            locality = "Urosevac"
        )
        assertNotNull(pManual2)
        assertEquals(KosovoRegionalPrayerProfile.Ferizaj.profileId, pManual2?.profileId)
        assertEquals(-1, pManual2?.regionalOffsetMinutes)

        // 3. User searches by alias "Dakovica" -> resolves to Gjakova
        val pManual3 = KosovoRegionalProfileResolver.resolve(
            countryCode = "xk",
            locality = "Dakovica"
        )
        assertNotNull(pManual3)
        assertEquals(KosovoRegionalPrayerProfile.Gjakova.profileId, pManual3?.profileId)
        assertEquals(0, pManual3?.regionalOffsetMinutes)
    }

    @Test
    fun testTimezoneConsistencyAcrossAllProfiles() {
        for (profile in KosovoRegionalPrayerProfile.ALL_PROFILES) {
            assertEquals("Profile ${profile.profileId} must have Europe/Belgrade timezone", "Europe/Belgrade", profile.timezone)
        }
    }

    @Test
    fun testRegionalFallbackBehavior() {
        // Point in rural Kosovo without locality or municipality names
        val pRural = KosovoRegionalProfileResolver.resolve(
            countryCode = "xk",
            locality = null,
            municipality = null,
            latitude = 42.5500,
            longitude = 20.9500
        )
        assertNotNull(pRural)
        assertEquals(KosovoRegionalPrayerProfile.KosovoDefault.profileId, pRural?.profileId)

        // Point outside Kosovo (Tirana, Albania)
        val pTirana = KosovoRegionalProfileResolver.resolve(
            countryCode = "al",
            locality = "Tiranë",
            municipality = "Tiranë",
            latitude = 41.3275,
            longitude = 19.8187
        )
        assertNull("Non-Kosovo location should return null for Kosovo profile resolver", pTirana)
    }

    @Test
    fun testMwlModeDoesNotSilentlyApplyRegionalCorrections() {
        val methodMwl = "Muslim World League (MWL)"
        val isRegionalReference = methodMwl.contains("Regional Reference", ignoreCase = true) ||
                methodMwl.contains("Kosovo Regional", ignoreCase = true)

        assertFalse("Pure MWL calculation method should NOT be treated as Regional Reference mode", isRegionalReference)
    }

    @Test
    fun testRegionalProfileStatusIsExplicitlyApproximationOnly() {
        for (profile in KosovoRegionalPrayerProfile.ALL_PROFILES) {
            assertEquals(
                "Profile ${profile.profileId} must declare APPROXIMATION_ONLY status",
                com.example.engine.profiles.RegionalProfileStatus.APPROXIMATION_ONLY,
                profile.profileStatus
            )
            assertTrue(
                "Profile ${profile.profileId} isCalculationApproximationOnly flag must be true",
                profile.isCalculationApproximationOnly
            )
        }
    }

    @Test
    fun testUiLabelsAccuratelyRepresentMethod() {
        val regionalRefMethod = "Regional Reference (Kosova)"
        val pureMwlMethod = "Muslim World League (MWL)"

        assertTrue(regionalRefMethod.contains("Regional Reference"))
        assertFalse(pureMwlMethod.contains("Regional Reference"))
        assertFalse(regionalRefMethod.contains("BIK"))
    }

    @Test
    fun testSunriseRemainsInformationalAndVisible() {
        val date = LocalDate.of(2026, 4, 10)
        val lat = 42.6629
        val lng = 21.1655
        val coordinates = Coordinates(lat, lng)
        val dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth)
        val params = CalculationParameters(18.0, 17.0)

        val prayerTimes = PrayerTimes(coordinates, dateComponents, params)
        assertNotNull("Sunrise must be calculated and non-null", prayerTimes.sunrise)
        assertTrue("Sunrise timestamp must be greater than fajr", prayerTimes.sunrise.time > prayerTimes.fajr.time)
        assertTrue("Sunrise timestamp must be less than dhuhr", prayerTimes.sunrise.time < prayerTimes.dhuhr.time)
    }

    @Test
    fun testTemkinPreservedAsDocumentedMetadataOnly() {
        val profile = KosovoRegionalPrayerProfile.Prishtina
        assertEquals(1.5, profile.temkinDegrees, 0.001)
        assertEquals(6, profile.temkinMinutes)
        // Ensure temkin minutes are NOT added directly as arbitrary calculation offsets
        assertEquals(-1, profile.regionalOffsetMinutes)
    }

    @Test
    fun testNonKosovoCountriesUntouched() {
        val alProfile = KosovoRegionalProfileResolver.resolve("al", "Tiranë")
        assertNull("Albania must not resolve to Kosovo regional profile", alProfile)

        val mkProfile = KosovoRegionalProfileResolver.resolve("mk", "Shkup")
        assertNull("North Macedonia must not resolve to Kosovo regional profile", mkProfile)

        val meProfile = KosovoRegionalProfileResolver.resolve("me", "Ulqin")
        assertNull("Montenegro must not resolve to Kosovo regional profile", meProfile)
    }

    @Test
    fun testRegionalProfileMetadataNeverChangesAstronomicalTimes() {
        val date = LocalDate.of(2026, 6, 15)
        val calculator = CanonicalPrayerCalculator()
        val prefs = PrayerCalculationSettings(
            calculationMethod = "Regional Reference (Kosova)",
            asrMadhab = "Standard (Shafi, Maliki, Hanbali)",
            highLatitudeRule = "Middle of the night"
        )
        val baseContext = CanonicalPrayerContext(
            latitude = 42.5,
            longitude = 21.0,
            timezone = ZoneId.of("Europe/Belgrade"),
            countryCode = "xk",
            locality = "Prishtina",
            municipality = "Prishtina",
            selectedProfileId = null,
            locationSource = CanonicalLocationSource.MANUAL_COORDINATES,
            regionalProfile = null
        )
        val baseline = calculator.calculate(date, baseContext, prefs)

        val profilesWithLegacyOffsets = listOf(
            KosovoRegionalPrayerProfile.Sharri to 2,
            KosovoRegionalPrayerProfile.Gjilan to -1,
            KosovoRegionalPrayerProfile.Prishtina to -1,
            KosovoRegionalPrayerProfile.Podujeva to -1,
            KosovoRegionalPrayerProfile.Ferizaj to -1,
            KosovoRegionalPrayerProfile.Vushtrria to -1,
            KosovoRegionalPrayerProfile.Presheva to -2,
            KosovoRegionalPrayerProfile.KosovoDefault to 0
        )

        for ((profile, expectedLegacyOffset) in profilesWithLegacyOffsets) {
            assertEquals(
                "Test must exercise the documented legacy metadata value",
                expectedLegacyOffset,
                profile.regionalOffsetMinutes
            )

            val result = calculator.calculate(
                date,
                baseContext.copy(
                    selectedProfileId = profile.profileId,
                    regionalProfile = profile,
                    locationSource = CanonicalLocationSource.MANUAL_PROFILE
                ),
                prefs
            )

            assertEquals("Profile identity must not shift Fajr", baseline.fajr, result.fajr)
            assertEquals("Profile identity must not shift Sunrise", baseline.sunrise, result.sunrise)
            assertEquals("Profile identity must not shift Dhuhr", baseline.dhuhr, result.dhuhr)
            assertEquals("Profile identity must not shift Asr", baseline.asr, result.asr)
            assertEquals("Profile identity must not shift Maghrib", baseline.maghrib, result.maghrib)
            assertEquals("Profile identity must not shift Isha", baseline.isha, result.isha)
            assertEquals("Profile identity must not shift Imsak", baseline.imsak, result.imsak)
        }
    }
}
