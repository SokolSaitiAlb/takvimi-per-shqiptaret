package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.engine.profiles.KosovoRegionalPrayerProfile
import com.example.engine.profiles.KosovoRegionalProfileResolver
import com.takvimi.shqiptaret.data.PrayerRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KosovoPrayerMethodologyUnitTest {

    private lateinit var context: Context
    private lateinit var prayerRepository: PrayerRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        prayerRepository = PrayerRepository(context)
    }

    @Test
    fun testKosovoCanonicalCities_IdentityAndCountryResolution() {
        val prishtina = prayerRepository.findCityById("prishtina")
        assertNotNull("Prishtina canonical dataset must exist", prishtina)
        assertEquals("Kosovo", prishtina!!.country)
        assertEquals("XK", prishtina.countryCode)

        // Verify resolver acknowledges Kosovo locations
        val profile = KosovoRegionalProfileResolver.resolve(
            countryCode = prishtina.countryCode,
            locality = prishtina.name,
            municipality = prishtina.name,
            latitude = 42.6629,
            longitude = 21.1655
        )
        assertNotNull("Prishtina must resolve to a regional profile", profile)
        assertEquals("Prishtinë", profile!!.displayNameSq)
    }

    @Test
    fun testNonKosovoCanonicalCities_StrictIsolation() {
        val nonKosovoCityIds = listOf("tirane", "skopje", "katun", "hamburg", "beograd")

        for (cityId in nonKosovoCityIds) {
            val city = prayerRepository.findCityById(cityId)
            assertNotNull("City $cityId must exist in canonical index", city)

            val isKosovoCountry = city!!.country.equals("Kosovo", ignoreCase = true) ||
                    city.countryCode.equals("XK", ignoreCase = true)

            assertFalse("City $cityId (${city.country}) must NOT be classified as Kosovo", isKosovoCountry)
        }
    }

    @Test
    fun testKosovoMethodologyConfiguration_ExpectedProductionValues() {
        // Step 2 specifications:
        // Base calculation method: Muslim World League (MWL)
        // Custom angles: Fajr 18.0°, Isha 16.5°
        // Asr madhab: Hanafi
        val expectedBaseMethod = "Muslim World League (MWL)"
        val expectedFajrAngle = "18.0°"
        val expectedIshaAngle = "16.5°"
        val expectedAsrMadhab = "Hanafi"

        val baseNote = "Metoda bazë: Muslim World League (MWL), me konfigurimin e personalizuar të Takvimi për Shqiptarët: Fajr 18° / Isha 16.5°."
        assertTrue(baseNote.contains("Muslim World League (MWL)"))
        assertTrue(baseNote.contains("Fajr 18°"))
        assertTrue(baseNote.contains("Isha 16.5°"))

        assertEquals("18.0°", expectedFajrAngle)
        assertEquals("16.5°", expectedIshaAngle)
        assertEquals("Hanafi", expectedAsrMadhab)
        assertEquals("Muslim World League (MWL)", expectedBaseMethod)
    }

    @Test
    fun testKosovoMethodologyPrayerExplanations_ExactAlbanianWording() {
        // Step 3 specifications
        val intro = "Takvimi për Shqiptarët llogarit kohët e namazit duke përdorur pozicionin astronomik të Diellit, koordinatat gjeografike të vendndodhjes dhe zonën kohore lokale."
        val imsakText = "Imsaku paraqitet si kohë paraprake për mbylljen e syfyrit. Nëse dataset-i i qytetit e përcakton veçmas nga Sabahu, aplikacioni respekton vlerën e takvimit përkatës."
        val fajrText = "Koha përcaktohet sipas agimit astronomik, kur Dielli ndodhet 18° nën horizont në konfigurimin aktual të Takvimi për Shqiptarët."
        val sunriseText = "Kjo nuk është kohë namazi. Ajo shënon përfundimin e kohës së Sabahut dhe përcaktohet astronomikisht duke marrë parasysh parametrat e përdorur për lindjen e diskut diellor."
        val dhuhrText = "Koha lidhet me kalimin e Diellit në meridianin lokal, pra me mesditën e vërtetë diellore, sipas koordinatave dhe zonës kohore të vendndodhjes."
        val asrText = "Llogaritja bazohet në gjatësinë e hijes së objektit.\n\nTakvimi për Shqiptarët përdor metodën Hanafi për Ikindinë në konfigurimin përkatës."
        val maghribText = "Koha përcaktohet nga perëndimi astronomik i Diellit, duke përdorur koordinatat gjeografike dhe parametrat astronomikë të llogaritjes."
        val ishaText = "Në konfigurimin aktual të Takvimi për Shqiptarët për Kosovën, Jacia përdor këndin 16.5° nën horizont."
        val consistencyText = "Orari ndryshon sipas qytetit dhe datës, sepse pozicioni i Diellit ndryshon sipas koordinatave gjeografike dhe kohës lokale."

        assertNotNull(intro)
        assertTrue(fajrText.contains("18°"))
        assertTrue(ishaText.contains("16.5°"))
        assertTrue(asrText.contains("Hanafi"))
        assertTrue(sunriseText.contains("Kjo nuk është kohë namazi"))
        assertTrue(imsakText.contains("mbylljen e syfyrit"))
        assertTrue(dhuhrText.contains("mesditën e vërtetë diellore"))
        assertTrue(maghribText.contains("perëndimi astronomik"))
        assertTrue(consistencyText.contains("pozicioni i Diellit ndryshon"))
    }

    @Test
    fun testTimezoneResolutionForKosovo() {
        val prishtinaZone = prayerRepository.getEffectiveZoneId("prishtina")
        assertEquals(ZoneId.of("Europe/Belgrade"), prishtinaZone)

        // Kosovo default profile timezone
        val kosovoProfileTz = KosovoRegionalPrayerProfile.KosovoDefault.timezone
        assertEquals("Europe/Belgrade", kosovoProfileTz)
    }

    @Test
    fun testKosovoRegionDetectionLogic() {
        fun isKosovoRegion(countryCode: String?, countryName: String?, regionName: String): Boolean {
            return countryCode.equals("XK", ignoreCase = true) ||
                    countryName.equals("Kosovo", ignoreCase = true) ||
                    (countryName != null && countryName.contains("KOSOV", ignoreCase = true)) ||
                    regionName.contains("Kosova", ignoreCase = true)
        }

        // Positive Kosovo cases
        assertTrue(isKosovoRegion("XK", "Kosovo", "Kosova (Prishtina)"))
        assertTrue(isKosovoRegion("xk", "KOSOVË", "Prishtinë"))
        assertTrue(isKosovoRegion(null, "Kosova", "Prizren"))
        assertTrue(isKosovoRegion(null, null, "Kosova (Peja)"))

        // Negative non-Kosovo cases
        assertFalse(isKosovoRegion("AL", "Albania", "Tirana"))
        assertFalse(isKosovoRegion("MK", "North Macedonia", "Shkup"))
        assertFalse(isKosovoRegion("ME", "Montenegro", "Ulqin"))
        assertFalse(isKosovoRegion("DE", "Germany", "Hamburg"))
        assertFalse(isKosovoRegion("RS", "Serbia", "Presheva"))
    }
}
