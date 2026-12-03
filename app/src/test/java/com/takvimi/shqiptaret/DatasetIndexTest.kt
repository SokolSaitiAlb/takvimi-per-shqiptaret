package com.takvimi.shqiptaret

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.takvimi.shqiptaret.data.PrayerRepository
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatasetIndexTest {

    private lateinit var context: Context
    private lateinit var repository: PrayerRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = PrayerRepository(context)
    }

    @Test
    fun testIndexLoadsSuccessfully() {
        val index = repository.loadDatasetIndex()
        assertNotNull(index)
        assertEquals(1, index.schemaVersion)
        assertEquals("2026.1", index.datasetVersion)
        assertTrue(index.cities.isNotEmpty())
    }

    @Test
    fun testCityListIsDiscoveredDynamically() {
        val cities = repository.getAvailableCities()
        assertTrue("Available cities must be discovered dynamically from index.json", cities.size >= 6)
        val cityIds = cities.map { it.id }
        assertTrue(cityIds.contains("prishtina"))
        assertTrue(cityIds.contains("tirane"))
        assertTrue(cityIds.contains("skopje"))
        assertTrue(cityIds.contains("beograd"))
        assertTrue(cityIds.contains("hamburg"))
        assertTrue(cityIds.contains("katun"))
    }

    @Test
    fun testPreservesTimezoneAndCountryMetadata() {
        val cities = repository.getAvailableCities()
        val prishtina = cities.first { it.id == "prishtina" }
        assertEquals("Kosovo", prishtina.country)
        assertEquals("XK", prishtina.countryCode)
        assertEquals("Europe/Belgrade", prishtina.timezone)

        val tirane = cities.first { it.id == "tirane" }
        assertEquals("Albania", tirane.country)
        assertEquals("AL", tirane.countryCode)
        assertEquals("Europe/Tirane", tirane.timezone)

        val skopje = cities.first { it.id == "skopje" }
        assertEquals("North Macedonia", skopje.country)
        assertEquals("MK", skopje.countryCode)
        assertEquals("Europe/Skopje", skopje.timezone)
    }
}
