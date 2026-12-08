package com.takvimi.shqiptaret

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.takvimi.shqiptaret.data.CitySelectionRepository
import com.takvimi.shqiptaret.data.CitySelectionRepositoryImpl
import com.takvimi.shqiptaret.data.PrayerRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CitySelectionTest {

    private lateinit var context: Context
    private lateinit var prayerRepository: PrayerRepository
    private lateinit var selectionRepository: CitySelectionRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        prayerRepository = PrayerRepository(context)
        selectionRepository = CitySelectionRepositoryImpl(context, prayerRepository)
    }

    @Test
    fun testSelectedCityPersists() = runBlocking {
        selectionRepository.setSelectedCity("hamburg")
        val selected = selectionRepository.getSelectedCityId()
        assertEquals("hamburg", selected)

        selectionRepository.setSelectedCity("skopje")
        val updated = selectionRepository.getSelectedCityId()
        assertEquals("skopje", updated)
    }

    @Test
    fun testSelectedCityCannotBeSetToUnknownCity() = runBlocking {
        try {
            selectionRepository.setSelectedCity("atlantis_city_fake")
            fail("Expected IllegalArgumentException when selecting unknown city")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message?.contains("unknown city") == true)
        }
    }

    @Test
    fun testFallbackToFirstValidDatasetCityWhenUnset() = runBlocking {
        val fallback = selectionRepository.getOrFallbackCityId()
        assertNotNull(fallback)
        val available = prayerRepository.getAvailableCities()
        assertTrue(available.any { it.id == fallback })
    }
}
