package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.TimezoneSource
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import com.example.data.preferences.defaultTimezoneFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.ZoneId

/**
 * Phase 3.23 — timezone provenance regression coverage.
 *
 * Covers null-tz mode-only writes, null-tz live writes, previous-zone preservation where
 * required, explicit replacement, country fallback, GPS provenance, manual preservation,
 * scope-less vs scoped repositories, and cold-start/DataStore reload. No frozen schema change.
 */
@RunWith(RobolectricTestRunner::class)
class TimezoneProvenanceRegressionTest {

    private lateinit var context: Context
    private lateinit var preferencesManager: LocationPreferencesManager

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        preferencesManager = LocationPreferencesManager(context)
    }

    private fun scopelessRepo() = LocationRepository(context, preferencesManager, DatasetResolver(context))

    private fun scopedRepo(scope: CoroutineScope) =
        LocationRepository(context, preferencesManager, DatasetResolver(context), scope = scope)

    @Test
    fun `null-tz live write preserves the zone when coordinates are unchanged`() = runBlocking {
        val repo = scopelessRepo()
        repo.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, "Europe/London")
        repo.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, null)

        val persisted = context.dataStore.data.first()
        assertEquals("Europe/London", persisted[LocationPreferencesManager.TIMEZONE])
        assertEquals(TimezoneSource.AUTO, persisted[LocationPreferencesManager.TIMEZONE_SOURCE])
        assertEquals("Europe/London", repo.locationSettings.first { true }.timezone)
    }

    @Test
    fun `null-tz live write removes a stale zone when coordinates change`() = runBlocking {
        val repo = scopelessRepo()
        repo.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, "Europe/London")
        // Different place, unresolved timezone: must not keep London.
        repo.setAutoLocationSettings("de", "berlin", 52.5200, 13.4050, null)

        val persisted = context.dataStore.data.first()
        // Stale GPS zone + provenance dropped on a changed, unresolved fix.
        assertNull(persisted[LocationPreferencesManager.TIMEZONE_SOURCE])
        assertNull(persisted[LocationPreferencesManager.TIMEZONE])
        // The repository's resolved view falls back to the country default (valid IANA).
        val resolved = repo.locationSettings.first { true }
        assertNotNull(ZoneId.of(resolved.timezone))
        assertEquals("Europe/Berlin", resolved.timezone)
    }

    @Test
    fun `null-tz live write preserves a manually selected zone regardless of coordinates`() = runBlocking {
        val repo = scopelessRepo()
        repo.setManualLocation("xk", "prishtine", 42.6629, 21.1655, "Europe/Berlin")
        repo.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, null)

        val persisted = context.dataStore.data.first()
        assertEquals("Europe/Berlin", persisted[LocationPreferencesManager.TIMEZONE])
        assertEquals(TimezoneSource.MANUAL, persisted[LocationPreferencesManager.TIMEZONE_SOURCE])
    }

    @Test
    fun `explicit timezone replacement overwrites the previous zone and source`() = runBlocking {
        val repo = scopelessRepo()
        repo.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, "Europe/London")
        repo.setAutoLocationSettings("de", "berlin", 52.5200, 13.4050, "Europe/Berlin")

        val persisted = context.dataStore.data.first()
        assertEquals("Europe/Berlin", persisted[LocationPreferencesManager.TIMEZONE])
        assertEquals(TimezoneSource.AUTO, persisted[LocationPreferencesManager.TIMEZONE_SOURCE])
    }

    @Test
    fun `mode-only write preserves the resolved timezone and provenance`() = runBlocking {
        val repo = scopelessRepo()
        repo.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, "Europe/London")
        assertTrue(repo.setUseGPS(true))

        val persisted = context.dataStore.data.first()
        assertEquals("Europe/London", persisted[LocationPreferencesManager.TIMEZONE])
        assertEquals(TimezoneSource.AUTO, persisted[LocationPreferencesManager.TIMEZONE_SOURCE])
    }

    @Test
    fun `country fallback uses a valid IANA zone and gb maps to London`() {
        assertEquals("Europe/London", defaultTimezoneFor("gb"))
        assertEquals("Europe/Belgrade", defaultTimezoneFor("us"))
        assertEquals("Europe/Belgrade", defaultTimezoneFor(""))
        assertEquals("Europe/Belgrade", defaultTimezoneFor(null))
        assertTrue(defaultTimezoneFor("gb") == "Europe/London")
    }

    @Test
    fun `gps provenance is recorded for a live write with a resolved zone`() = runBlocking {
        val repo = scopelessRepo()
        repo.setAutoLocationSettings("de", "hamburg", 53.5511, 9.9937, "Europe/Berlin")

        val persisted = context.dataStore.data.first()
        assertEquals("Europe/Berlin", persisted[LocationPreferencesManager.TIMEZONE])
        assertEquals(TimezoneSource.AUTO, persisted[LocationPreferencesManager.TIMEZONE_SOURCE])
    }

    @Test
    fun `manual preference preservation survives a null-tz live write at the same place`() = runBlocking {
        val repo = scopelessRepo()
        repo.setManualLocation("xk", "prishtine", 42.6629, 21.1655, "Europe/Berlin")
        repo.setAutoLocationSettings("xk", "prishtine", 42.6629, 21.1655, null)

        val persisted = context.dataStore.data.first()
        assertEquals("Europe/Berlin", persisted[LocationPreferencesManager.TIMEZONE])
        assertEquals(TimezoneSource.MANUAL, persisted[LocationPreferencesManager.TIMEZONE_SOURCE])
    }

    @Test
    fun `scoped and scope-less repositories converge on the persisted timezone`() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val scoped = scopedRepo(scope)
            val scopeless = scopelessRepo()

            scopeless.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, "Europe/London")
            scoped.refreshSettings()

            val synced = withTimeout(5_000) {
                scoped.locationSettings.first { it.timezone == "Europe/London" }
            }
            assertEquals("Europe/London", synced.timezone)
            assertEquals("Europe/London", scopeless.locationSettings.first { true }.timezone)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `cold start reloads the persisted timezone and source from DataStore`() = runBlocking {
        val repo1 = scopelessRepo()
        repo1.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, "Europe/London")

        // New repository + manager over the same DataStore (simulates process restart).
        val manager2 = LocationPreferencesManager(context)
        val repo2 = LocationRepository(context, manager2, DatasetResolver(context))
        repo2.refreshSettings()

        val settings = repo2.locationSettings.first { true }
        assertEquals("Europe/London", settings.timezone)
        val persisted = context.dataStore.data.first()
        assertEquals("Europe/London", persisted[LocationPreferencesManager.TIMEZONE])
        assertEquals(TimezoneSource.AUTO, persisted[LocationPreferencesManager.TIMEZONE_SOURCE])
    }

    @Test
    fun `null-tz live write at unchanged coordinates leaves a valid IANA zone`() = runBlocking {
        val repo = scopelessRepo()
        repo.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, "Europe/London")
        repo.setAutoLocationSettings("gb", "london", 51.5074, -0.1278, null)

        val settings = repo.locationSettings.first { true }
        assertNotNull(ZoneId.of(settings.timezone))
        assertEquals("Europe/London", settings.timezone)
    }
}