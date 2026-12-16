package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.TimezoneSource
import com.example.data.preferences.LocationSettings
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import com.example.engine.CanonicalLocationSource
import com.example.engine.CanonicalPrayerContextResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId

/**
 * P3.6D — location transitions.
 *
 * A location change must move every consumer to the same canonical context. The UI and
 * the prayer engine own separate repository instances, so each instance must observe
 * the persisted settings instead of keeping the values from process start.
 */
@RunWith(RobolectricTestRunner::class)
class P36DLocationTransitionTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        runBlocking {
            context = ApplicationProvider.getApplicationContext()
            context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        }
    }

    @Test
    fun `every repository instance follows a live location transition`() = runBlocking {
        // P3.6E: production has one shared repository, but the transition semantics must
        // still hold for every consumer that collects it. A shared scope models the
        // application-owned collector; both instances must converge on the new settings.
        val sharedScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val uiRepository = LocationRepository(
                context,
                LocationPreferencesManager(context),
                DatasetResolver(context),
                scope = sharedScope
            )
            val engineRepository = LocationRepository(
                context,
                LocationPreferencesManager(context),
                DatasetResolver(context),
                scope = sharedScope
            )

            uiRepository.setAutoLocationSettings(
                country = "de",
                city = "berlin",
                lat = 52.5200,
                lng = 13.4050,
                timezone = "Europe/Berlin"
            )
            uiRepository.setAutoLocationSettings(
                country = "gb",
                city = "london",
                lat = 51.5074,
                lng = -0.1278,
                timezone = "Europe/London"
            )

            val synced = withTimeout(5_000) {
                engineRepository.locationSettings.first { it.timezone == "Europe/London" }
            }

            assertEquals("london", synced.city)
            assertEquals(51.5074, synced.latitude, 0.0)
            assertEquals(-0.1278, synced.longitude, 0.0)
        } finally {
            sharedScope.cancel()
        }
    }

    @Test
    fun `the canonical context follows the transitioned GPS position and zone`() {
        val settings = LocationSettings(
            locationMode = "AUTO",
            country = "gb",
            city = "london",
            latitude = 51.5074,
            longitude = -0.1278,
            timezone = "Europe/London"
        )

        // The engine passes no dataset metadata for live locations.
        val canonical = CanonicalPrayerContextResolver.fromSettings(settings, datasetMetadata = null)

        assertEquals(ZoneId.of("Europe/London"), canonical.timezone)
        assertEquals(51.5074, canonical.latitude, 0.0)
        assertEquals(-0.1278, canonical.longitude, 0.0)
        assertEquals(CanonicalLocationSource.LIVE_LOCATION, canonical.locationSource)
        assertEquals("london", canonical.locality)
    }

    @Test
    fun `a live transition replaces a previously resolved zone`() = runBlocking {
        val repository = LocationRepository(
            context,
            LocationPreferencesManager(context),
            DatasetResolver(context)
        )

        repository.setAutoLocationSettings(
            country = "de",
            city = "berlin",
            lat = 52.5200,
            lng = 13.4050,
            timezone = "Europe/Berlin"
        )
        assertEquals(
            "Europe/Berlin",
            repository.locationSettings.first { it.timezone == "Europe/Berlin" }.timezone
        )

        repository.setAutoLocationSettings(
            country = "gb",
            city = "london",
            lat = 51.5074,
            lng = -0.1278,
            timezone = "Europe/London"
        )

        val settings = withTimeout(5_000) {
            repository.locationSettings.first { it.timezone == "Europe/London" }
        }
        assertEquals("Europe/London", settings.timezone)
        assertNotEquals("Europe/Berlin", settings.timezone)
    }

    @Test
    fun `a failed resolution keeps the previous zone instead of guessing`() = runBlocking {
        val preferencesManager = LocationPreferencesManager(context)
        val repository = LocationRepository(
            context,
            preferencesManager,
            DatasetResolver(context)
        )

        repository.setAutoLocationSettings(
            country = "gb",
            city = "london",
            lat = 51.5074,
            lng = -0.1278,
            timezone = "Europe/London"
        )

        // Provenance before the failed resolution: GPS-resolved override present.
        val persistedBefore = context.dataStore.data.first()
        assertEquals(
            "Europe/London",
            persistedBefore[LocationPreferencesManager.TIMEZONE]
        )
        assertEquals(
            TimezoneSource.AUTO,
            persistedBefore[LocationPreferencesManager.TIMEZONE_SOURCE]
        )

        repository.setAutoLocationSettings(
            country = "gb",
            city = "london",
            lat = 51.5074,
            lng = -0.1278,
            timezone = null
        )

        // The failed resolution must keep the last valid resolved zone and its GPS
        // provenance instead of dropping to a country guess. A bounded wait keeps
        // the test deterministic and diagnostically useful.
        val settings = withTimeout(5_000) {
            repository.locationSettings.first { it.timezone == "Europe/London" }
        }
        assertEquals("Europe/London", settings.timezone)

        val persistedAfter = context.dataStore.data.first()
        assertEquals(
            "The failed resolution must preserve the resolved zone",
            "Europe/London",
            persistedAfter[LocationPreferencesManager.TIMEZONE]
        )
        assertEquals(
            "GPS provenance must survive a failed resolution at the same location",
            TimezoneSource.AUTO,
            persistedAfter[LocationPreferencesManager.TIMEZONE_SOURCE]
        )
    }
}
