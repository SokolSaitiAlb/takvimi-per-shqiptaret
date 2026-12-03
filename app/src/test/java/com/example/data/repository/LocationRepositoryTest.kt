package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

class FakeDatasetScanner(context: Context) : DatasetScanner(context) {
    override suspend fun scanDatasets(): List<DatasetInfo> {
        return listOf(
            DatasetInfo("xk", "prishtine", "Prishtinë", 42.6629, 21.1655, "datasets/kosove/prishtine/"),
            DatasetInfo("mk", "shkup", "Shkup", 41.9965, 21.4314, "datasets/mk/shkup/"),
            DatasetInfo("diaspore", "diaspore", "Diasporë", 0.0, 0.0, "DIASPORA")
        )
    }
}

@RunWith(RobolectricTestRunner::class)
class LocationRepositoryTest {

    private lateinit var context: Context
    private lateinit var preferencesManager: LocationPreferencesManager
    private lateinit var datasetScanner: FakeDatasetScanner
    private lateinit var datasetResolver: DatasetResolver
    private lateinit var locationRepository: LocationRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        preferencesManager = LocationPreferencesManager(context)
        datasetScanner = FakeDatasetScanner(context)
        datasetResolver = DatasetResolver(context, datasetScanner)
        locationRepository = LocationRepository(context, preferencesManager, datasetResolver)
    }

    @Test
    fun `test getAvailableCities returns dataset locations`() = runBlocking {
        val cities = locationRepository.getAvailableCities()
        assertTrue(cities.isNotEmpty())
        
        // Ensure Prishtine is available
        val prishtine = cities.find { it.cityCode == "prishtine" }
        assertNotNull(prishtine)
    }

    @Test
    fun `test calculateQiblaBearing`() {
        // Test Prishtine -> Kaaba bearing
        // Prishtine approx 42.6629, 21.1655
        val bearing = locationRepository.calculateQiblaBearing(42.6629, 21.1655)
        
        // Bearing should be around 137 degrees
        assertEquals(137.0, bearing, 1.0)
    }
}
