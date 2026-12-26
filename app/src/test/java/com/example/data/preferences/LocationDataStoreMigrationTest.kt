package com.example.data.preferences

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import java.io.File
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocationDataStoreMigrationTest {
    private fun isolatedContext(testName: String): Context {
        val base: Context = ApplicationProvider.getApplicationContext()
        val isolatedFilesDir = base.getDir("location-migration-$testName", Context.MODE_PRIVATE)
        return object : ContextWrapper(base) {
            override fun getApplicationContext(): Context = this

            override fun getFilesDir(): File = isolatedFilesDir

            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
                base.getSharedPreferences("location-migration-$testName-$name", mode)
        }
    }

    @Test
    fun `legacy regional values and coordinates migrate into separate stores`() = runBlocking {
        val context = isolatedContext("legacy-regional")
        context.legacyLocationDataStore.edit {
            it.clear()
            it[LocationPreferencesManager.LOCATION_MODE] = "AUTO"
            it[LocationPreferencesManager.COUNTRY] = "gb"
            it[LocationPreferencesManager.CITY] = "london"
            it[LocationPreferencesManager.LATITUDE] = 51.5074
            it[LocationPreferencesManager.LONGITUDE] = -0.1278
            it[LocationPreferencesManager.TIMEZONE] = "Europe/London"
            it[LocationPreferencesManager.TIMEZONE_SOURCE] = TimezoneSource.AUTO
            it[LocationPreferencesManager.IS_FIRST_LAUNCH] = false
        }

        val migrated = LocationPreferencesManager(context).preferencesFlow.first()
        assertEquals("gb", migrated.country)
        assertEquals("london", migrated.city)
        assertEquals(51.5074, migrated.latitude, 0.000001)
        assertEquals(-0.1278, migrated.longitude, 0.000001)
        assertEquals("Europe/London", migrated.timezone)

        val regional = context.dataStore.data.first()
        val coordinates = context.locationCoordinatesDataStore.data.first()
        val legacy = context.legacyLocationDataStore.data.first()
        assertFalse(regional.contains(LocationPreferencesManager.LATITUDE))
        assertFalse(regional.contains(LocationPreferencesManager.LONGITUDE))
        assertEquals(51.5074, coordinates[LocationPreferencesManager.LATITUDE]!!, 0.000001)
        assertEquals(-0.1278, coordinates[LocationPreferencesManager.LONGITUDE]!!, 0.000001)
        assertFalse(legacy.contains(LocationPreferencesManager.COUNTRY))
        assertFalse(legacy.contains(LocationPreferencesManager.LATITUDE))
        assertFalse(legacy.contains(LocationPreferencesManager.LONGITUDE))
    }

    @Test
    fun `saving location keeps coordinates out of regional preferences`() = runBlocking {
        val context = isolatedContext("save-separation")
        context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        val manager = LocationPreferencesManager(context)

        manager.saveLocationSettings(
            mode = "MANUAL",
            country = "xk",
            city = "prishtine",
            lat = 42.6629,
            lng = 21.1655,
            timezone = "Europe/Belgrade",
            timezoneSource = TimezoneSource.MANUAL
        )

        val regional = context.dataStore.data.first()
        val coordinates = context.locationCoordinatesDataStore.data.first()
        assertNull(regional[LocationPreferencesManager.LATITUDE])
        assertNull(regional[LocationPreferencesManager.LONGITUDE])
        assertEquals(42.6629, coordinates[LocationPreferencesManager.LATITUDE]!!, 0.000001)
        assertEquals(21.1655, coordinates[LocationPreferencesManager.LONGITUDE]!!, 0.000001)
    }

    @Test
    fun `repeated migration access preserves migrated values and remains idempotent`() = runBlocking {
        val context = isolatedContext("idempotent-migration")
        context.legacyLocationDataStore.edit {
            it.clear()
            it[LocationPreferencesManager.COUNTRY] = "al"
            it[LocationPreferencesManager.CITY] = "tirane"
            it[LocationPreferencesManager.LATITUDE] = 41.3275
            it[LocationPreferencesManager.LONGITUDE] = 19.8187
        }

        val manager = LocationPreferencesManager(context)
        repeat(3) { manager.preferencesFlow.first() }
        assertEquals("al", context.dataStore.data.first()[LocationPreferencesManager.COUNTRY])
        assertEquals(41.3275, context.locationCoordinatesDataStore.data.first()[LocationPreferencesManager.LATITUDE]!!, 0.000001)
        assertTrue(context.legacyLocationDataStore.data.first().asMap().isEmpty())
    }
    @Test
    fun `legacy SharedPreferences GPS coordinates migrate and are removed without deleting regional metadata`() = runBlocking {
        val context = isolatedContext("legacy-shared-preferences")
        context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        context.legacyLocationDataStore.edit { it.clear() }
        val legacyPrefs = context.getSharedPreferences("location_prefs", Context.MODE_PRIVATE)
        assertTrue(
            legacyPrefs.edit()
                .putString("selected_region_name", "Prishtina")
                .putFloat("gps_lat", 42.6629f)
                .putFloat("gps_lng", 21.1655f)
                .commit()
        )

        val migrated = LocationPreferencesManager(context).getGPSCoordinates()
        assertEquals(42.6629, migrated!!.first, 0.000001)
        assertEquals(21.1655, migrated.second, 0.000001)
        assertFalse(legacyPrefs.contains("gps_lat"))
        assertFalse(legacyPrefs.contains("gps_lng"))
        assertEquals("Prishtina", legacyPrefs.getString("selected_region_name", null))
    }

}
