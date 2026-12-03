package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LocationInitializationStateTest {

    private lateinit var context: Context
    private lateinit var preferencesManager: LocationPreferencesManager
    private lateinit var datasetResolver: DatasetResolver
    private lateinit var locationRepository: LocationRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        preferencesManager = LocationPreferencesManager(context)
        val scanner = FakeDatasetScanner(context)
        datasetResolver = DatasetResolver(context, scanner)
        locationRepository = LocationRepository(context, preferencesManager, datasetResolver)
    }

    @Test
    fun `initial state is Loading`() {
        assertEquals(LocationInitializationState.Loading, locationRepository.initializationState.value)
    }

    @Test
    fun `valid snapshot transitions to Ready`() = runBlocking {
        locationRepository.refreshSettings()
        val state = locationRepository.initializationState.value
        assertTrue(state is LocationInitializationState.Ready)
        val snap = (state as LocationInitializationState.Ready).snapshot
        assertTrue(snap.isValid)
    }

    @Test
    fun `isReady reflects state`() = runBlocking {
        assertFalse(locationRepository.isReady)
        locationRepository.refreshSettings()
        assertTrue(locationRepository.isReady)
    }

    @Test
    fun `no placeholder snapshot in Ready requires valid fields`() {
        // validate rejects blank country/city
        assertFalse(LocationSnapshot.validate(
            com.example.data.preferences.LocationSettings(
                locationMode = "MANUAL", country = "", city = "x",
                latitude = 1.0, longitude = 2.0, timezone = "Europe/Belgrade"
            ), "name"
        ))
    }
}