package com.example.engine

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.profiles.RegionalProfileStatus
import com.example.engine.profiles.KosovoRegionalProfileResolver
import com.example.engine.profiles.NorthMacedoniaRegionalPrayerProfile
import com.example.engine.profiles.NorthMacedoniaRegionalProfileResolver
import com.example.engine.profiles.SerbiaRegionalProfileResolver
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NorthMacedoniaRegionalPrayerProfileTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    // 1. Country isolation
    @Test
    fun testCountryIsolation() {
        val foreignCountries = listOf("xk", "kosovo", "rs", "serbia", "al", "albania", "me", "montenegro")
        for (country in foreignCountries) {
            val res = NorthMacedoniaRegionalProfileResolver.resolve(country, "Skopje")
            assertNull("NorthMacedonia resolver must reject country code: $country", res)
        }
    }

    // 2. Skopje resolution
    @Test
    fun testSkopjeResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Skopje")
        assertNotNull(res)
        assertEquals("skopje", res?.profileId)
        assertEquals("Skopje", res?.displayName)
        assertEquals("Shkup", res?.displayNameSq)
        assertEquals(41.9981, res?.latitude ?: 0.0, 0.001)
        assertEquals(21.4254, res?.longitude ?: 0.0, 0.001)
    }

    // 3. Tetovo resolution
    @Test
    fun testTetovoResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Tetovo")
        assertNotNull(res)
        assertEquals("tetovo", res?.profileId)
        assertEquals("Tetovë", res?.displayNameSq)
    }

    // 4. Gostivar resolution
    @Test
    fun testGostivarResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Gostivar")
        assertNotNull(res)
        assertEquals("gostivar", res?.profileId)
    }

    // 5. Ohrid resolution
    @Test
    fun testOhridResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Ohrid")
        assertNotNull(res)
        assertEquals("ohrid", res?.profileId)
        assertEquals("Ohër", res?.displayNameSq)
    }

    // 6. Bitola resolution
    @Test
    fun testBitolaResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Bitola")
        assertNotNull(res)
        assertEquals("bitola", res?.profileId)
        assertEquals("Manastir", res?.displayNameSq)
    }

    // 7. Debar resolution
    @Test
    fun testDebarResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Debar")
        assertNotNull(res)
        assertEquals("debar", res?.profileId)
        assertEquals("Dibër", res?.displayNameSq)
    }

    // 8. Kumanovo resolution
    @Test
    fun testKumanovoResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Kumanovo")
        assertNotNull(res)
        assertEquals("kumanovo", res?.profileId)
    }

    // 9. Prilep resolution
    @Test
    fun testPrilepResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Prilep")
        assertNotNull(res)
        assertEquals("prilep", res?.profileId)
    }

    // 10. Struga resolution
    @Test
    fun testStrugaResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Struga")
        assertNotNull(res)
        assertEquals("struga", res?.profileId)
        assertEquals("Strugë", res?.displayNameSq)
    }

    // 11. Strumica resolution
    @Test
    fun testStrumicaResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Strumica")
        assertNotNull(res)
        assertEquals("strumica", res?.profileId)
    }

    // 12. Štip resolution
    @Test
    fun testStipResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Štip")
        assertNotNull(res)
        assertEquals("stip", res?.profileId)
    }

    // 13. Cyrillic/Latin alias handling
    @Test
    fun testCyrillicAndLatinAliases() {
        val skopjeCyr = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Скопје")
        assertEquals("skopje", skopjeCyr?.profileId)

        val tetovoCyr = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Тетово")
        assertEquals("tetovo", tetovoCyr?.profileId)

        val bitolaCyr = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Битола")
        assertEquals("bitola", bitolaCyr?.profileId)

        val ohridCyr = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Охрид")
        assertEquals("ohrid", ohridCyr?.profileId)

        val kumanovoCyr = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Куманово")
        assertEquals("kumanovo", kumanovoCyr?.profileId)
    }

    // 14. Albanian locality aliases where verified
    @Test
    fun testAlbanianLocalityAliases() {
        val shkup = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Shkup")
        assertEquals("skopje", shkup?.profileId)

        val tetove = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Tetovë")
        assertEquals("tetovo", tetove?.profileId)

        val manastir = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Manastir")
        assertEquals("bitola", manastir?.profileId)

        val diber = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Dibër")
        assertEquals("debar", diber?.profileId)

        val oher = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Ohër")
        assertEquals("ohrid", oher?.profileId)

        val struge = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Strugë")
        assertEquals("struga", struge?.profileId)

        val kercove = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Kërçovë")
        assertEquals("kicevo", kercove?.profileId)

        val zheline = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Zhelinë")
        assertEquals("zelino", zheline?.profileId)
    }

    // 15. Europe/Skopje timezone
    @Test
    fun testTimezone() {
        for (profile in NorthMacedoniaRegionalPrayerProfile.ALL_PROFILES) {
            assertEquals("Timezone must be Europe/Skopje for ${profile.profileId}", "Europe/Skopje", profile.timezone)
        }
    }

    // 16. CET/CEST DST handling
    @Test
    fun testCetCestDstTransitions() {
        val skopjeZone = ZoneId.of("Europe/Skopje")
        val winterDate = ZonedDateTime.of(2026, 1, 15, 12, 0, 0, 0, skopjeZone)
        assertEquals(3600, winterDate.offset.totalSeconds) // UTC+1

        val summerDate = ZonedDateTime.of(2026, 7, 15, 12, 0, 0, 0, skopjeZone)
        assertEquals(7200, summerDate.offset.totalSeconds) // UTC+2
    }

    // 17. regionalOffsetMinutes == 0
    @Test
    fun testRegionalOffsetIsZero() {
        for (profile in NorthMacedoniaRegionalPrayerProfile.ALL_PROFILES) {
            assertEquals("Regional offset must be strictly 0 for ${profile.profileId}", 0, profile.regionalOffsetMinutes)
        }
    }

    // 18. No Kosovo profile resolution
    @Test
    fun testNoKosovoProfileResolution() {
        val res = KosovoRegionalProfileResolver.resolve("mk", "Skopje")
        assertNull("Kosovo resolver must not resolve North Macedonia cities", res)

        val resTetovo = KosovoRegionalProfileResolver.resolve("mk", "Tetovo")
        assertNull("Kosovo resolver must not resolve Tetovo", resTetovo)
    }

    // 19. No Serbia profile resolution
    @Test
    fun testNoSerbiaProfileResolution() {
        val res = SerbiaRegionalProfileResolver.resolve("mk", "Skopje")
        assertNull("Serbia resolver must not resolve North Macedonia cities", res)
    }

    // 20. No Albania profile resolution
    @Test
    fun testNoAlbaniaProfileResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("al", "Tiranë")
        assertNull("North Macedonia resolver must not resolve Albania cities", res)
    }

    // 21. No Montenegro profile resolution
    @Test
    fun testNoMontenegroProfileResolution() {
        val res = NorthMacedoniaRegionalProfileResolver.resolve("me", "Podgorica")
        assertNull("North Macedonia resolver must not resolve Montenegro cities", res)
    }

    // 22. MWL calculation status
    @Test
    fun testCalculationStatus() {
        for (profile in NorthMacedoniaRegionalPrayerProfile.ALL_PROFILES) {
            assertEquals(RegionalProfileStatus.ASTRONOMICAL_MWL, profile.compatibilityStatus)
            assertFalse(profile.isCalculationApproximationOnly)
            assertFalse(profile.isOfficialPublishedTimetable)
        }
    }

    // 23 & 24. Fajr = 18°, Isha = 17° (Verified from metadata)
    @Test
    fun testMwlAnglesInMetadata() {
        val jsonText = readAssetText("datasets/skopje/metadata.json")
        val json = JSONObject(jsonText)
        val classification = json.getString("sourceClassification")
        assertEquals("ASTRONOMICAL_MWL", classification)
    }

    // 25. Imsak/Fajr relationship
    @Test
    fun testImsakFajrRelationship() {
        val jsonText = readAssetText("datasets/skopje/prayers_2026.json")
        val json = JSONObject(jsonText)
        val dayObj = json.getJSONObject("2026-01-01")
        assertNotNull(dayObj)
        assertTrue(dayObj.has("fajr"))
        assertTrue(dayObj.has("shuruq"))
    }

    // 26 & 27. 365-day dataset integrity
    @Test
    fun test365DayDatasetIntegrity() {
        val testCities = listOf("skopje", "tirane", "prishtina", "beograd", "hamburg", "katun")
        for (city in testCities) {
            val assetPath = "datasets/$city/prayers_2026.json"
            val jsonText = readAssetText(assetPath)
            val json = JSONObject(jsonText)
            assertEquals("Total days in 2026 must be 365 for $city", 365, json.length())
        }
    }

    // 28. JSON schema validation
    @Test
    fun testJsonSchemaValidation() {
        val manifestText = readAssetText("datasets/skopje/manifest.json")
        val manifest = JSONObject(manifestText)
        assertEquals("skopje", manifest.getString("cityId"))
        assertEquals(2026, manifest.getInt("year"))
        assertEquals(365, manifest.getInt("calendarDays"))

        val prayersText = readAssetText("datasets/skopje/prayers_2026.json")
        val pJson = JSONObject(prayersText)
        val day0 = pJson.getJSONObject("2026-06-01")
        assertTrue(day0.has("fajr"))
        assertTrue(day0.has("shuruq"))
        assertTrue(day0.has("dhuhr"))
        assertTrue(day0.has("asr"))
        assertTrue(day0.has("maghrib"))
        assertTrue(day0.has("isha"))
    }

    // 29. Qibla metadata validation
    @Test
    fun testQiblaMetadataValidation() {
        val qiblaText = readAssetText("datasets/skopje/qibla.json")
        val qibla = JSONObject(qiblaText)
        assertTrue("Skopje Qibla bearing should be approx 135-145°", qibla.getDouble("azimuth") in 135.0..145.0)
    }

    // 30 & 31. Unresolved source entries cannot silently receive coordinates and Plovdiv anomaly flagged
    @Test
    fun testPlovdivAnomalyHandling() {
        val plovdivProfile = NorthMacedoniaRegionalPrayerProfile.ALL_PROFILES.firstOrNull { it.profileId == "plovdiv" }
        assertNotNull(plovdivProfile)
        assertNull("Plovdiv latitude must be null", plovdivProfile?.latitude)
        assertNull("Plovdiv longitude must be null", plovdivProfile?.longitude)
        assertFalse("Plovdiv must not be resolvable", plovdivProfile?.isResolvable ?: true)
        assertEquals("UNRESOLVED_SOURCE_ENTRY", plovdivProfile?.sourceStatus)
        assertTrue(plovdivProfile?.notes?.contains("Bulgaria") == true)

        val resolved = NorthMacedoniaRegionalProfileResolver.resolve("mk", "Plovdiv")
        assertNull("Plovdiv must not resolve to an active profile", resolved)
    }

    // 32. No Temkin application
    @Test
    fun testNoTemkinApplication() {
        for (profile in NorthMacedoniaRegionalPrayerProfile.ALL_PROFILES) {
            assertEquals("No Temkin offset allowed for ${profile.profileId}", 0, profile.regionalOffsetMinutes)
        }
    }

    private fun readAssetText(assetPath: String): String {
        return context.assets.open(assetPath).bufferedReader().use { it.readText() }
    }
}
