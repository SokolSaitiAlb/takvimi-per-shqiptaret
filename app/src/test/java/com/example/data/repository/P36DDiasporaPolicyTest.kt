package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId

/**
 * P3.6D — diaspora dataset and context policy.
 *
 * Rules under test:
 *  - the canonical `assets/datasets/index.json` is the source of truth;
 *  - bundled cities resolve exactly, aliases resolve to the documented dataset id;
 *  - an unknown city inside a bundled country is marked as a fallback;
 *  - an unrecognized country resolves to the explicitly identified diaspora marker,
 *    never to Kosovo;
 *  - a fallback is never offered as a selectable city and never donates coordinates
 *    or a timezone to the user.
 */
@RunWith(RobolectricTestRunner::class)
class P36DDiasporaPolicyTest {

    private lateinit var context: Context
    private lateinit var preferencesManager: LocationPreferencesManager
    private lateinit var resolver: DatasetResolver
    private lateinit var repository: LocationRepository

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        preferencesManager = LocationPreferencesManager(context)
        resolver = DatasetResolver(context)
        repository = LocationRepository(context, preferencesManager, resolver)
    }

    // =======================================
    // Canonical index and exact matches
    // =======================================

    @Test
    fun `scanner reads every bundled city from the canonical index`() = runBlocking {
        val datasets = DatasetScanner(context).scanDatasets().filterNot { it.isFallback }

        assertEquals(6, datasets.size)

        val expected = mapOf(
            "prishtina" to ("xk" to "Europe/Belgrade"),
            "tirane" to ("al" to "Europe/Tirane"),
            "skopje" to ("mk" to "Europe/Skopje"),
            "beograd" to ("rs" to "Europe/Belgrade"),
            "hamburg" to ("de" to "Europe/Berlin"),
            "katun" to ("me" to "Europe/Podgorica")
        )

        expected.forEach { (cityId, countryAndZone) ->
            val dataset = datasets.firstOrNull { it.cityCode == cityId }
            assertNotNull("Missing bundled city $cityId", dataset)
            assertEquals(countryAndZone.first, dataset!!.countryCode)
            assertEquals(countryAndZone.second, dataset.timezone)
            assertEquals(ZoneId.of(countryAndZone.second), ZoneId.of(dataset.timezone))
            assertTrue("Coordinates for $cityId must be real", dataset.latitude != 0.0)
        }
    }

    @Test
    fun `bundled cities resolve exactly and are not marked as fallbacks`() = runBlocking {
        val bundled = listOf(
            "xk" to "prishtina",
            "al" to "tirane",
            "mk" to "skopje",
            "rs" to "beograd",
            "de" to "hamburg",
            "me" to "katun"
        )

        bundled.forEach { (country, city) ->
            val match = resolver.resolveDatasetMatch(country, city)
            assertEquals("$country/$city must be exact", DatasetMatchKind.EXACT, match.kind)
            assertFalse(match.isFallback)
            assertEquals(city, match.dataset.cityCode)
        }
    }

    @Test
    fun `kosovo dataset uses the canonical Belgrade zone`() = runBlocking {
        val match = resolver.resolveDatasetMatch("xk", "prishtina")
        assertEquals("Europe/Belgrade", match.dataset.timezone)
        assertNotEquals("Europe/Pristina", match.dataset.timezone)
    }

    // =======================================
    // Documented aliases
    // =======================================

    @Test
    fun `documented city aliases resolve to the canonical dataset id`() = runBlocking {
        assertEquals("prishtina", resolver.resolveDatasetMatch("xk", "prishtine").dataset.cityCode)
        assertEquals("prishtina", resolver.resolveDatasetMatch("xk", "Prishtina").dataset.cityCode)
        assertEquals("skopje", resolver.resolveDatasetMatch("mk", "shkup").dataset.cityCode)
        assertEquals("skopje", resolver.resolveDatasetMatch("mk", "Skopje").dataset.cityCode)
        assertEquals("katun", resolver.resolveDatasetMatch("me", "podgorice").dataset.cityCode)
        assertEquals("katun", resolver.resolveDatasetMatch("me", "Podgorica").dataset.cityCode)
    }

    // =======================================
    // Country fallback is explicit
    // =======================================

    @Test
    fun `an unknown city in a bundled country is marked as a country fallback`() = runBlocking {
        val match = resolver.resolveDatasetMatch("de", "munich")

        assertEquals(DatasetMatchKind.COUNTRY_FALLBACK, match.kind)
        assertTrue(match.isFallback)
        assertEquals("hamburg", match.dataset.cityCode)
        assertEquals("Europe/Berlin", match.dataset.timezone)
    }

    @Test
    fun `an unrecognized country resolves to the diaspora marker not to Kosovo`() = runBlocking {
        listOf("us" to "newyork", "gb" to "london", "ch" to "zurich", "" to "").forEach { (country, city) ->
            val match = resolver.resolveDatasetMatch(country, city)
            assertEquals(
                "Country '$country' must resolve to the diaspora marker",
                DatasetMatchKind.DIASPORA,
                match.kind
            )
            assertTrue(match.isFallback)
            assertEquals("DIASPORA", match.dataset.path)
            assertNotEquals("prishtina", match.dataset.cityCode)
        }
    }

    @Test
    fun `an unknown city is never resolved through a city in another country`() = runBlocking {
        // Hamburg exists in Germany, but a US request must not adopt it.
        val match = resolver.resolveDatasetMatch("us", "hamburg")
        assertEquals(DatasetMatchKind.DIASPORA, match.kind)
        assertNotEquals("hamburg", match.dataset.cityCode)
    }

    // =======================================
    // Fallbacks never become the user's location
    // =======================================

    @Test
    fun `the diaspora marker is never offered as a selectable city`() = runBlocking {
        val cities = repository.getAvailableCities()

        assertEquals(6, cities.size)
        assertTrue(cities.none { it.cityCode == "diaspore" })
        assertTrue(cities.none { it.name == "Diasporë" })
        assertTrue(cities.all { it.latitude != 0.0 || it.longitude != 0.0 })
        assertTrue(
            cities.all {
                it.timezone != null && runCatching { ZoneId.of(it.timezone!!) }.isSuccess
            }
        )
    }

    @Test
    fun `a manual dataset city persists the dataset timezone as a manual choice`() = runBlocking {
        repository.selectManualCity("de", "hamburg")

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals("Europe/Berlin", settings.timezone)
        assertEquals("hamburg", settings.city)
        assertFalse(settings.isLiveLocation)
    }

    @Test
    fun `a fallback manual selection never persists the fallback coordinates`() = runBlocking {
        repository.setManualLocation(
            country = "xk",
            city = "prishtina",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Belgrade"
        )

        repository.selectManualCity("de", "munich")

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals("The fallback city's coordinates must never replace the real ones", 42.6629, settings.latitude, 0.0001)
        assertEquals(21.1655, settings.longitude, 0.0001)
        assertEquals("Europe/Belgrade", settings.timezone)
    }

    @Test
    fun `a fallback is not displayed as the user's city`() = runBlocking {
        preferencesManager.saveLocationSettings(
            mode = "MANUAL",
            country = "de",
            city = "munich",
            lat = 48.1351,
            lng = 11.5820
        )
        repository.refreshSettings()

        assertEquals("munich", repository.currentLocationName.value)
        assertNotEquals("Hamburg", repository.currentLocationName.value)
    }

    @Test
    fun `getSelectedCity describes the persisted position for a fallback`() = runBlocking {
        preferencesManager.saveLocationSettings(
            mode = "MANUAL",
            country = "de",
            city = "munich",
            lat = 48.1351,
            lng = 11.5820,
            timezone = "Europe/Berlin"
        )
        repository.refreshSettings()

        val selected = repository.getSelectedCity()

        assertEquals("munich", selected.name)
        assertEquals(48.1351, selected.latitude, 0.0001)
        assertEquals(11.5820, selected.longitude, 0.0001)
        assertEquals("Europe/Berlin", selected.timezone)
        assertNotEquals("Hamburg", selected.name)
        assertNotEquals(53.5511, selected.latitude, 0.0001)
    }

    @Test
    fun `live mode always describes the real GPS position`() = runBlocking {
        repository.setAutoLocationSettings(
            country = "de",
            city = "munich",
            lat = 48.1351,
            lng = 11.5820,
            timezone = "Europe/Berlin"
        )

        val selected = repository.getSelectedCity()

        assertEquals("Pozita Live (GPS)", selected.name)
        assertEquals(48.1351, selected.latitude, 0.0001)
        assertEquals(11.5820, selected.longitude, 0.0001)
        assertEquals("Europe/Berlin", selected.timezone)
    }
}
