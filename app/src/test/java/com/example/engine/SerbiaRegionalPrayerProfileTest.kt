package com.example.engine

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.example.data.repository.CityAliasResolver
import com.example.engine.profiles.RegionalProfileStatus
import com.example.engine.profiles.KosovoRegionalProfileResolver
import com.example.engine.profiles.SerbiaRegionalPrayerProfile
import com.example.engine.profiles.SerbiaRegionalProfileResolver
import com.example.engine.profiles.SerbiaStateRegion
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class SerbiaRegionalPrayerProfileTest {

    @Test
    fun testCountryResolutionForSerbia() {
        val aliases = listOf("rs", "serbia", "Serbia", "SERBIA", "srbija", "Srbija", "serbi", "lugina")
        for (alias in aliases) {
            val normalized = CityAliasResolver.normalizeCountry(alias)
            assertEquals("Country alias $alias should normalize to 'rs'", "rs", normalized)
        }

        val resolved = SerbiaRegionalProfileResolver.resolve("rs", "Beograd")
        assertNotNull("Beograd should resolve under country 'rs'", resolved)
        assertEquals("rs", resolved?.countryCode)
        assertEquals(234, resolved?.countryId)
    }

    @Test
    fun testStateRegionDistinctionPreserved() {
        assertEquals("Sırbistan", SerbiaStateRegion.SERBIA.sourceKey)
        assertEquals("Serbia", SerbiaStateRegion.SERBIA.displayName)
        assertEquals("Vukovarsko-srijemska", SerbiaStateRegion.VUKOVARSKO_SRIJEMSKA.sourceKey)
        assertEquals("Vukovarsko-srijemska", SerbiaStateRegion.VUKOVARSKO_SRIJEMSKA.displayName)
    }

    @Test
    fun testCityResolutionAndTaxonomy() {
        val totalProfiles = SerbiaRegionalPrayerProfile.ALL_PROFILES
        // 73 city entries in taxonomy
        assertTrue("Taxonomy should contain all cities from source", totalProfiles.size >= 70)

        // Test sample cities
        val citiesToVerify = listOf(
            "Aleksinac" to "aleksinac",
            "Čačak" to "cacak",
            "Kragujevac" to "kragujevac",
            "Novi Sad" to "novi_sad",
            "Subotica" to "subotica",
            "Vranje" to "vranje",
            "Sjenica" to "sjenica",
            "Niš" to "nis"
        )

        for ((inputName, expectedId) in citiesToVerify) {
            val profile = SerbiaRegionalProfileResolver.resolve("rs", inputName)
            assertNotNull("City '$inputName' must resolve to a valid Serbia profile", profile)
            assertEquals(expectedId, profile?.profileId)
            assertEquals("Europe/Belgrade", profile?.timezone)
            assertEquals("rs", profile?.countryCode)
            assertEquals(234, profile?.countryId)
        }
    }

    @Test
    fun testPreshevaSpecialHandlingAndAliases() {
        val albanianResolution = SerbiaRegionalProfileResolver.resolve("rs", "Preshevë")
        assertNotNull("Preshevë must resolve", albanianResolution)
        assertEquals("presheve", albanianResolution?.profileId)
        assertEquals("Preshevë", albanianResolution?.displayNameSq)
        assertEquals("Preševo", albanianResolution?.nativeName)

        val serbianResolution = SerbiaRegionalProfileResolver.resolve("rs", "Preševo")
        assertNotNull("Preševo must resolve", serbianResolution)
        assertEquals("presheve", serbianResolution?.profileId)

        val asciiResolution = SerbiaRegionalProfileResolver.resolve("rs", "Presevo")
        assertNotNull("Presevo must resolve", asciiResolution)
        assertEquals("presheve", asciiResolution?.profileId)

        val altAlbanian = SerbiaRegionalProfileResolver.resolve("rs", "Presheve")
        assertNotNull("Presheve must resolve", altAlbanian)
        assertEquals("presheve", altAlbanian?.profileId)
    }

    @Test
    fun testNoAccidentalKosovoRegionalOffsetApplication() {
        for (profile in SerbiaRegionalPrayerProfile.ALL_PROFILES) {
            assertEquals("Regional offset in Serbia must strictly be 0", 0, profile.regionalOffsetMinutes)
            assertEquals("Compatibility status must be ASTRONOMICAL_MWL", RegionalProfileStatus.ASTRONOMICAL_MWL, profile.compatibilityStatus)
        }

        // Kosovo resolver must NOT resolve Serbia locations
        val kosovoResolved = KosovoRegionalProfileResolver.resolve("rs", "Beograd")
        assertNull("Kosovo profile resolver must return null for Serbia location", kosovoResolved)

        // Serbia resolver must NOT resolve Kosovo locations
        val serbiaResolved = SerbiaRegionalProfileResolver.resolve("xk", "Prishtinë")
        assertNull("Serbia profile resolver must return null for Kosovo location", serbiaResolved)
    }

    @Test
    fun testMissingCoordinatesHandlingWithoutGuessing() {
        val unresolvedProfiles = SerbiaRegionalPrayerProfile.ALL_PROFILES.filter { !it.hasValidCoordinates }
        // Verify unresolved artifacts (e.g. "How much", "HE", "Semi-Market")
        assertTrue("Should identify unresolved source artifacts", unresolvedProfiles.isNotEmpty())
        val profileIds = unresolvedProfiles.map { it.profileId }
        assertTrue("How much must be flagged as missing coordinates", profileIds.contains("how_much"))
        assertTrue("HE must be flagged as missing coordinates", profileIds.contains("he_entry"))
        assertTrue("Semi-Market must be flagged as missing coordinates", profileIds.contains("semi_market"))

        for (unresolved in unresolvedProfiles) {
            assertNull("Latitude must be null for unresolved profile ${unresolved.profileId}", unresolved.latitude)
            assertNull("Longitude must be null for unresolved profile ${unresolved.profileId}", unresolved.longitude)
        }
    }

    @Test
    fun testMwlCalculationPathForSerbia() {
        val beograd = SerbiaRegionalPrayerProfile.SerbiaDefault
        val coordinates = Coordinates(beograd.latitude!!, beograd.longitude!!)
        val dateComponents = DateComponents(2026, 4, 15)
        val params = CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
        params.fajrAngle = 18.0
        params.ishaAngle = 17.0
        params.adjustments = PrayerAdjustments(0, 0, 0, 0, 0, 0)

        val times = PrayerTimes(coordinates, dateComponents, params)
        assertNotNull(times.fajr)
        assertNotNull(times.sunrise)
        assertNotNull(times.dhuhr)
        assertNotNull(times.asr)
        assertNotNull(times.maghrib)
        assertNotNull(times.isha)

        assertTrue(times.sunrise.time > times.fajr.time)
        assertTrue(times.dhuhr.time > times.sunrise.time)
        assertTrue(times.asr.time > times.dhuhr.time)
        assertTrue(times.maghrib.time > times.asr.time)
        assertTrue(times.isha.time > times.maghrib.time)
    }

    @Test
    fun testTimezoneAndDstForBelgrade() {
        val tz = TimeZone.getTimeZone("Europe/Belgrade")
        assertEquals("Europe/Belgrade", tz.id)

        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply {
            timeZone = tz
        }

        // Winter test
        val winterTimes = PrayerTimes(
            Coordinates(44.7866, 20.4489),
            DateComponents(2026, 1, 15),
            CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
        )
        assertNotNull(formatter.format(winterTimes.dhuhr))

        // Summer test
        val summerTimes = PrayerTimes(
            Coordinates(44.7866, 20.4489),
            DateComponents(2026, 7, 15),
            CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
        )
        assertNotNull(formatter.format(summerTimes.dhuhr))

        // Verify DST offset exists between winter and summer
        val winterOffset = tz.getOffset(winterTimes.dhuhr.time)
        val summerOffset = tz.getOffset(summerTimes.dhuhr.time)
        assertEquals(3600000, summerOffset - winterOffset) // 1 hour DST difference (CET +1 -> CEST +2)
    }

    @Test
    fun testValidateSerbiaDatasetFiles() {
        val candidateDirs = listOf(
            File("/app/src/main/assets/datasets/beograd"),
            File("/app/applet/app/src/main/assets/datasets/beograd"),
            File("src/main/assets/datasets/beograd"),
            File("../app/src/main/assets/datasets/beograd")
        )
        val baseDir = candidateDirs.firstOrNull { it.exists() }
        assertNotNull("Beograd dataset directory must exist in one of candidate locations", baseDir)
        if (baseDir == null) return

        val manifestFile = File(baseDir, "manifest.json")
        assertTrue("Manifest must exist", manifestFile.exists())
        val manifestText = manifestFile.readText()
        

        val metadataFile = File(baseDir, "metadata.json")
        assertTrue("Metadata must exist", metadataFile.exists())
        val metadataText = metadataFile.readText()
        assertTrue("Metadata must contain ASTRONOMICAL_MWL", metadataText.contains("ASTRONOMICAL_MWL"))
        assertTrue("Metadata must have country rs", metadataText.contains("\"countryCode\": \"RS\""))

        val qiblaFile = File(baseDir, "qibla.json")
        assertTrue("Qibla must exist", qiblaFile.exists())
        
        val prayersFile = File(baseDir, "prayers_2026.json")
        assertTrue("Prayers file must exist", prayersFile.exists())
        val prayersText = prayersFile.readText()
        assertTrue("Prayers file must contain fajr entries", prayersText.contains("\"fajr\":"))
        assertTrue("Prayers file must contain maghrib entries", prayersText.contains("\"maghrib\":"))
    }

    @Test
    fun testPublishedModeIsolationFromSerbia() {
        // Kosovo resolver returns null for Serbia country code
        val resolved = KosovoRegionalProfileResolver.resolve("rs", "beograd")
        assertNull("Kosovo resolver must return null for Serbia country code", resolved)

        // Kosovo resolver returns null for Preshevë under Serbia
        val resolvedPresheve = KosovoRegionalProfileResolver.resolve("rs", "presheve")
        assertNull("Kosovo resolver must return null for Preshevë under 'rs' country", resolvedPresheve)

        // Verifying status compatibility
        assertEquals(RegionalProfileStatus.ASTRONOMICAL_MWL, SerbiaRegionalPrayerProfile.SerbiaDefault.compatibilityStatus)
        assertNotEquals(RegionalProfileStatus.EXACT_PUBLISHED_TABLE, SerbiaRegionalPrayerProfile.SerbiaDefault.compatibilityStatus)
    }
}
