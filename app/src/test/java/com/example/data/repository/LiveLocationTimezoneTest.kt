package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import com.example.data.preferences.defaultTimezoneFor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId

/**
 * P3.6C — live-location timezone integrity.
 *
 * The project has no reliable coordinate-to-IANA-timezone source (the Android
 * geocoder address exposes no timezone and no timezone dataset is bundled), so this
 * suite pins the safety guarantees that must hold until such a source exists:
 *
 *  - a resolved, valid timezone is persisted and reaches the canonical context,
 *  - a failed or invalid resolution never persists a guessed timezone,
 *  - a newly resolved timezone replaces a previously resolved one,
 *  - a manually selected timezone keeps its precedence over live-location updates.
 */
@RunWith(RobolectricTestRunner::class)
class LiveLocationTimezoneTest {

    private lateinit var context: Context
    private lateinit var preferencesManager: LocationPreferencesManager
    private lateinit var datasetScanner: FakeDatasetScanner
    private lateinit var locationRepository: LocationRepository

    @Before
    fun setup() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        // Each test starts from a clean persisted state; otherwise the timezone source
        // from a previous test (manual vs automatic) would leak into the next one.
        context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        preferencesManager = LocationPreferencesManager(context)
        datasetScanner = FakeDatasetScanner(context)
        locationRepository = LocationRepository(context, preferencesManager, DatasetResolver(context, datasetScanner))
    }

    @Test
    fun `a resolved valid timezone is persisted for a live location`() = runBlocking {
        locationRepository.setAutoLocationSettings(
            country = "de",
            city = "hamburg",
            lat = 53.5511,
            lng = 9.9937,
            timezone = "Europe/Berlin"
        )

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals("Europe/Berlin", settings.timezone)
        assertEquals(ZoneId.of("Europe/Berlin"), ZoneId.of(settings.timezone))
        assertTrue("Live location must be recorded as an automatic location", settings.isLiveLocation)
    }

    @Test
    fun `a failed resolution does not persist a guessed timezone`() = runBlocking {
        // A location is established first.
        locationRepository.setAutoLocationSettings(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Belgrade"
        )

        // A subsequent live update without a resolved timezone must not invent one.
        locationRepository.setAutoLocationSettings(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = null
        )

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals(
            "No timezone may be invented when the resolution fails",
            "Europe/Belgrade",
            settings.timezone
        )
    }

    @Test
    fun `an invalid resolved timezone is never persisted`() = runBlocking {
        locationRepository.setAutoLocationSettings(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Pristina"
        )

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals(
            "An invalid zone identifier must never be persisted",
            defaultTimezoneFor("xk"),
            settings.timezone
        )
        assertNotNull(ZoneId.of(settings.timezone))
    }

    @Test
    fun `a newly resolved timezone replaces the previously resolved one`() = runBlocking {
        locationRepository.setAutoLocationSettings(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Belgrade"
        )

        locationRepository.setAutoLocationSettings(
            country = "de",
            city = "hamburg",
            lat = 53.5511,
            lng = 9.9937,
            timezone = "Europe/Berlin"
        )

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals("Europe/Berlin", settings.timezone)
    }

    @Test
    fun `a manually selected timezone keeps its precedence over live location updates`() = runBlocking {
        locationRepository.setManualLocation(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Berlin"
        )

        // A live update without a resolved timezone must not destroy the manual choice.
        locationRepository.setAutoLocationSettings(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = null
        )

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals("Europe/Berlin", settings.timezone)
    }

    @Test
    fun `enabling live location hands timezone control back to the resolver`() = runBlocking {
        locationRepository.setManualLocation(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Berlin"
        )

        // A live fix is an explicit hand-back: the zone resolved from the new
        // coordinates replaces the manual zone.
        locationRepository.setAutoLocationSettings(
            country = "gb",
            city = "london",
            lat = 51.5074,
            lng = -0.1278,
            timezone = "Europe/London"
        )

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals("Europe/London", settings.timezone)
        assertTrue(settings.isLiveLocation)
    }

    @Test
    fun `a manual location without an explicit timezone keeps the persisted value`() = runBlocking {
        locationRepository.setManualLocation(
            country = "al",
            city = "tirane",
            lat = 41.3275,
            lng = 19.8187,
            timezone = "Europe/Tirane"
        )

        locationRepository.setManualLocation(
            country = "al",
            city = "tirane",
            lat = 41.3275,
            lng = 19.8187
        )

        val settings = preferencesManager.preferencesFlow.first()

        assertEquals("Europe/Tirane", settings.timezone)
    }

    @Test
    fun `the persisted timezone always resolves to a valid IANA zone`() = runBlocking {
        listOf("xk", "al", "mk", "me", "rs", "de", "diaspora").forEach { country ->
            locationRepository.setAutoLocationSettings(
                country = country,
                city = "prishtine",
                lat = 42.6629,
                lng = 21.1655,
                timezone = null
            )

            val settings = preferencesManager.preferencesFlow.first()

            assertNotNull(
                "Persisted timezone for '$country' must be a valid zone id",
                runCatching { ZoneId.of(settings.timezone) }.getOrNull()
            )
        }
    }
}
