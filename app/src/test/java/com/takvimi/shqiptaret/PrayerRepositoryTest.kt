package com.takvimi.shqiptaret

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.takvimi.shqiptaret.data.PrayerRepository
import com.takvimi.shqiptaret.util.DatasetLoadException
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: PrayerRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repository = PrayerRepository(context)
    }

    @Test
    fun testPrishtinaResolvesAndLoadsPrayerTimes() {
        val prayers = repository.loadPrayerTimes("prishtina")
        assertNotNull(prayers)
        assertEquals("Total days in 2026 dataset must be 365", 365, prayers.size)
        
        val jan1 = prayers["2026-01-01"]
        assertNotNull("Jan 1 prayer time must exist", jan1)
        assertTrue("Fajr must match HH:mm", jan1!!.fajr.matches(Regex("^\\d{2}:\\d{2}$")))
        assertTrue("Shuruq must match HH:mm", jan1.shuruq.matches(Regex("^\\d{2}:\\d{2}$")))
        assertTrue("Dhuhr must match HH:mm", jan1.dhuhr.matches(Regex("^\\d{2}:\\d{2}$")))
        assertTrue("Asr must match HH:mm", jan1.asr.matches(Regex("^\\d{2}:\\d{2}$")))
        assertTrue("Maghrib must match HH:mm", jan1.maghrib.matches(Regex("^\\d{2}:\\d{2}$")))
        assertTrue("Isha must match HH:mm", jan1.isha.matches(Regex("^\\d{2}:\\d{2}$")))
    }

    @Test
    fun testTiranaResolves() {
        val prayers = repository.loadPrayerTimes("tirane")
        assertNotNull(prayers)
        assertEquals(365, prayers.size)
        val meta = repository.loadCityMetadata("tirane")
        assertEquals("AL", meta.countryCode)
        assertEquals("Tiranë", meta.name)
        assertEquals("Europe/Tirane", meta.timezone)
    }

    @Test
    fun testSkopjeResolves() {
        val prayers = repository.loadPrayerTimes("skopje")
        assertNotNull(prayers)
        assertEquals(365, prayers.size)
        val meta = repository.loadCityMetadata("skopje")
        assertEquals("MK", meta.countryCode)
        assertEquals("Skopje", meta.name)
        assertEquals("Europe/Skopje", meta.timezone)
    }

    @Test
    fun testMissingCityFailsCorrectlyWithDatasetLoadException() {
        try {
            repository.loadPrayerTimes("non_existent_city_xyz")
            fail("Expected DatasetLoadException for missing city")
        } catch (e: DatasetLoadException) {
            assertEquals("non_existent_city_xyz", e.cityId)
            assertTrue(e.reason.contains("not found"))
        }
    }

    @Test
    fun testPrayerDateResolvesForSpecificLocalDate() {
        val testDate = LocalDate.of(2026, 6, 15)
        val prayerTime = repository.getPrayerTimesForDate("tirane", testDate)
        assertNotNull("Prayer time must resolve for 2026-06-15", prayerTime)
        assertNotNull(prayerTime?.fajr)
        assertNotNull(prayerTime?.shuruq)
        assertNotNull(prayerTime?.dhuhr)
        assertNotNull(prayerTime?.asr)
        assertNotNull(prayerTime?.maghrib)
        assertNotNull(prayerTime?.isha)
    }
}
