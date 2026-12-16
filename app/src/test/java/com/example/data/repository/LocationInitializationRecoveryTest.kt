package com.example.data.repository

import android.Manifest
import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import com.example.sensors.LocationLoadingState
import com.example.sensors.LocationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Phase 3.20 — location initialization and recovery.
 *
 * These tests pin the contract that an incomplete live fix is never persisted as a
 * valid AUTO snapshot, that a legacy invalid snapshot is recoverable without deleting
 * app data, and that permission revocation cannot turn a validated snapshot into a
 * crash.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocationInitializationRecoveryTest {

    private lateinit var context: Application
    private lateinit var preferencesManager: LocationPreferencesManager
    private lateinit var datasetResolver: DatasetResolver

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        preferencesManager = LocationPreferencesManager(context)
        datasetResolver = DatasetResolver(context, FakeDatasetScanner(context))
    }

    private fun repository(): LocationRepository =
        LocationRepository(context, preferencesManager, datasetResolver)

    private suspend fun seedInvalidAutoSnapshot() {
        preferencesManager.saveLocationSettings(
            mode = "AUTO",
            country = "",
            city = "hajvali",
            lat = 42.6210,
            lng = 21.1660,
            timezone = "Europe/Belgrade"
        )
    }

    private suspend fun seedValidAutoSnapshot() {
        preferencesManager.saveLocationSettings(
            mode = "AUTO",
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Belgrade"
        )
    }

    private suspend fun seedManualSnapshot() {
        preferencesManager.saveLocationSettings(
            mode = "MANUAL",
            country = "al",
            city = "tirane",
            lat = 41.3275,
            lng = 19.8187,
            timezone = "Europe/Tirane"
        )
    }

    @Test
    fun `blank country auto write is rejected and preserves the manual location`() = runBlocking {
        val repository = repository()
        repository.setManualLocation(
            country = "al",
            city = "tirane",
            lat = 41.3275,
            lng = 19.8187,
            timezone = "Europe/Tirane"
        )
        assertTrue(repository.isReady)

        val accepted = repository.setAutoLocationSettings(
            country = "",
            city = "hajvali",
            lat = 42.6210,
            lng = 21.1660,
            timezone = "Europe/Belgrade"
        )

        assertFalse("An unresolved country must not be persisted", accepted)
        val settings = preferencesManager.preferencesFlow.first()
        assertEquals("MANUAL", settings.locationMode)
        assertEquals("al", settings.country)
        assertEquals("tirane", settings.city)
        assertTrue("The previous manual snapshot must remain Ready", repository.isReady)
    }

    @Test
    fun `placeholder city is rejected as an automatic snapshot`() = runBlocking {
        val repository = repository()

        val accepted = repository.setAutoLocationSettings(
            country = "xk",
            city = ReverseGeocoder.LIVE_POSITION_LABEL,
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Belgrade"
        )

        assertFalse(accepted)
        assertFalse(repository.isReady)
    }

    @Test
    fun `legacy auto snapshot with blank country is unavailable and never ready`() = runBlocking {
        seedInvalidAutoSnapshot()
        val repository = repository()

        repository.refreshSettings()

        val state = repository.initializationState.value
        assertTrue(state is LocationInitializationState.Unavailable)
        assertEquals(UnavailableReason.INVALID_DATA, (state as LocationInitializationState.Unavailable).reason)
        assertFalse(repository.isReady)
    }

    @Test
    fun `invalid update does not replace an active ready snapshot`() = runBlocking {
        seedValidAutoSnapshot()
        val repository = repository()
        repository.refreshSettings()
        val before = repository.locationSettings.value

        seedInvalidAutoSnapshot()
        repository.refreshSettings()

        assertTrue(repository.isReady)
        assertEquals(before, repository.locationSettings.value)
        assertEquals("xk", repository.currentSnapshot?.settings?.country)
    }

    @Test
    fun `valid auto snapshot is ready on cold start`() = runBlocking {
        seedValidAutoSnapshot()
        val repository = repository()

        repository.refreshSettings()

        val snapshot = repository.currentSnapshot
        assertNotNull(snapshot)
        assertEquals("AUTO", snapshot!!.settings.locationMode)
        assertEquals("xk", snapshot.settings.country)
        assertEquals("prishtine", snapshot.settings.city)
        assertEquals(42.6629, snapshot.settings.latitude, 0.0)
        assertEquals(21.1655, snapshot.settings.longitude, 0.0)
    }

    @Test
    fun `a valid auto fix recovers a legacy invalid snapshot without clearing data`() = runBlocking {
        seedInvalidAutoSnapshot()
        val repository = repository()
        repository.refreshSettings()
        assertFalse(repository.isReady)

        val accepted = repository.setAutoLocationSettings(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Belgrade"
        )

        assertTrue(accepted)
        assertTrue(repository.isReady)
        assertEquals("xk", repository.currentSnapshot?.settings?.country)
    }

    @Test
    fun `revoking permission does not invalidate a validated snapshot on cold start`() = runBlocking {
        shadowOf(context).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        seedValidAutoSnapshot()
        val warmRepository = repository()
        warmRepository.refreshSettings()
        assertTrue(warmRepository.isReady)

        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        val coldRepository = repository()
        coldRepository.refreshSettings()

        assertTrue("A previously validated snapshot may be retained", coldRepository.isReady)
        assertEquals("xk", coldRepository.currentSnapshot?.settings?.country)
        assertFalse(LocationProvider(context, coldRepository).checkLocationPermission())
    }

    @Test
    fun `manual location remains ready after permission revocation`() = runBlocking {
        seedManualSnapshot()
        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )

        val repository = repository()
        repository.refreshSettings()

        assertTrue(repository.isReady)
        assertEquals("MANUAL", repository.currentSnapshot?.settings?.locationMode)
        assertEquals("al", repository.currentSnapshot?.settings?.country)
        assertEquals("tirane", repository.currentSnapshot?.settings?.city)
    }

    @Test
    fun `provider reports a recoverable error instead of writing when permission is denied`() {
        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val repository = repository()
        val provider = LocationProvider(context, repository)
        var completed = false

        provider.requestSingleLocationUpdate { _, _ -> completed = true }

        assertFalse("No location may be persisted without permission", completed)
        assertNotNull(provider.locationError.value)
        assertFalse(provider.isRequesting.value)
        assertEquals(LocationLoadingState.ERROR, provider.loadingState.value)
        assertFalse(repository.isReady)
        provider.close()
    }

    @Test
    fun `state flow exposes the denied permission transition safely`() = runBlocking {
        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val repository = repository()
        val provider = LocationProvider(context, repository)

        provider.requestSingleLocationUpdate { _, _ -> }
        val firstState = provider.loadingState.value

        provider.requestSingleLocationUpdate { _, _ -> }
        val secondState = provider.loadingState.value

        assertEquals(LocationLoadingState.ERROR, firstState)
        assertEquals(LocationLoadingState.ERROR, secondState)
        assertFalse(repository.isReady)
        provider.close()
    }

    @Test
    fun `enabling GPS before initialization is refused`() = runBlocking {
        val repository = repository()
        assertFalse(repository.isReady)

        val accepted = repository.setAutoLocation()

        assertFalse("Readiness is required before an AUTO mode flip", accepted)
        val persisted = preferencesManager.preferencesFlow.first()
        assertEquals("MANUAL", persisted.locationMode)
        assertFalse(repository.isReady)
    }

    @Test
    fun `re-enabling GPS from an unresolved snapshot is refused`() = runBlocking {
        seedInvalidAutoSnapshot()
        val repository = repository()
        repository.refreshSettings()
        assertFalse(repository.isReady)

        val accepted = repository.setAutoLocation()

        assertFalse("A mode flip is not a GPS fix", accepted)
        val persisted = preferencesManager.preferencesFlow.first()
        assertEquals("", persisted.country)
        assertFalse(repository.isReady)
    }

    @Test
    fun `reverse geocoding failure leaves an explicit recoverable state`() = runBlocking {
        seedManualSnapshot()
        val repository = repository()
        repository.refreshSettings()
        assertTrue(repository.isReady)

        // Exact unresolved geocoder shape from the Phase 3.19 device: a locality was
        // returned but no usable country. It must not become a Ready AUTO snapshot.
        val accepted = repository.setAutoLocationSettings(
            country = "",
            city = "hajvali",
            lat = 42.6210,
            lng = 21.1660,
            timezone = "Europe/Belgrade"
        )

        assertFalse(accepted)
        val persisted = preferencesManager.preferencesFlow.first()
        assertEquals("MANUAL", persisted.locationMode)
        assertEquals("al", persisted.country)
        assertTrue(repository.isReady)
        assertEquals("MANUAL", repository.currentSnapshot?.settings?.locationMode)
    }

    @Test
    fun `cold start with denied permission and legacy invalid snapshot is unavailable`() = runBlocking {
        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        seedInvalidAutoSnapshot()
        val repository = repository()

        repository.refreshSettings()

        val state = repository.initializationState.value
        assertTrue(state is LocationInitializationState.Unavailable)
        assertEquals(UnavailableReason.INVALID_DATA, (state as LocationInitializationState.Unavailable).reason)
        assertFalse(repository.isReady)
        assertNull(repository.currentSnapshot)
    }

    @Test
    fun `one time grant revocation keeps a validated snapshot ready without crash`() = runBlocking {
        shadowOf(context).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        seedValidAutoSnapshot()
        val repository = repository()
        repository.refreshSettings()
        assertTrue(repository.isReady)

        // A one-time grant is lost on process stop; simulate that revocation and try a
        // new fix. The provider must report an error without touching the snapshot.
        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val provider = LocationProvider(context, repository)
        var completed = false
        provider.requestSingleLocationUpdate { _, _ -> completed = true }

        assertFalse(completed)
        assertEquals(LocationLoadingState.ERROR, provider.loadingState.value)
        assertNotNull(provider.locationError.value)
        assertTrue(repository.isReady)
        assertEquals("xk", repository.currentSnapshot?.settings?.country)
        provider.close()
    }

    @Test
    fun `while in use grant revocation preserves the manual city`() = runBlocking {
        seedManualSnapshot()
        shadowOf(context).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val warmRepository = repository()
        warmRepository.refreshSettings()
        assertTrue(warmRepository.isReady)

        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val provider = LocationProvider(context, warmRepository)
        var completed = false
        provider.requestSingleLocationUpdate { _, _ -> completed = true }

        assertFalse(completed)
        assertEquals(LocationLoadingState.ERROR, provider.loadingState.value)
        assertTrue(warmRepository.isReady)
        assertEquals("MANUAL", warmRepository.currentSnapshot?.settings?.locationMode)
        assertEquals("tirane", warmRepository.currentSnapshot?.settings?.city)
        provider.close()
    }

    @Test
    fun `permission re grant and a valid fix recover without clearing app data`() = runBlocking {
        shadowOf(context).denyPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        seedInvalidAutoSnapshot()
        val repository = repository()
        repository.refreshSettings()
        assertFalse(repository.isReady)

        shadowOf(context).grantPermissions(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        val provider = LocationProvider(context, repository)
        assertTrue(provider.checkLocationPermission())
        val accepted = repository.setAutoLocationSettings(
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Belgrade"
        )

        assertTrue(accepted)
        assertTrue(repository.isReady)
        assertEquals("xk", repository.currentSnapshot?.settings?.country)
        provider.clearError()
        assertNull(provider.locationError.value)
        provider.close()
    }
}
