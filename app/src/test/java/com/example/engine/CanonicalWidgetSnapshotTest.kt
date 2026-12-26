package com.example.engine

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.PrayerPreferencesManager
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import com.example.data.preferences.prayerDataStore
import com.example.data.repository.DatasetResolver
import com.example.data.repository.LocationRepository
import com.takvimi.shqiptaret.data.CitySelectionRepositoryImpl
import com.takvimi.shqiptaret.data.PrayerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Verifies that the widget receives one coherent canonical context: display name, date,
 * timezone and prayer values all come from the same location decision.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CanonicalWidgetSnapshotTest {

    private lateinit var context: Context
    private lateinit var prayerRepository: PrayerRepository
    private lateinit var citySelectionRepository: CitySelectionRepositoryImpl
    private lateinit var locationPreferencesManager: LocationPreferencesManager
    private lateinit var locationRepository: LocationRepository
    private lateinit var prayerPreferencesManager: PrayerPreferencesManager
    private lateinit var engineScope: CoroutineScope
    private lateinit var engine: PrayerEngine

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
        context.prayerDataStore.edit { it.clear() }

        prayerRepository = PrayerRepository(context)
        citySelectionRepository = CitySelectionRepositoryImpl(context, prayerRepository)
        locationPreferencesManager = LocationPreferencesManager(context)
        locationRepository = LocationRepository(
            context,
            locationPreferencesManager,
            DatasetResolver(context)
        )
        prayerPreferencesManager = PrayerPreferencesManager(context)
        prayerPreferencesManager.saveCalculationSettings(
            method = "Muslim World League (MWL)",
            asr = "Standard (Shafi, Maliki, Hanbali)",
            highLat = "Middle of the night"
        )
        citySelectionRepository.setSelectedCity("prishtina")

        engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        engine = PrayerEngine(
            prayerRepository = prayerRepository,
            citySelectionRepository = citySelectionRepository,
            prayerPreferencesManager = prayerPreferencesManager,
            locationRepository = locationRepository,
            nextPrayerCalculator = NextPrayerCalculator(),
            countdownEngine = CountdownEngine(),
            prayerScheduler = PrayerScheduler(),
            notificationEngine = NotificationEngine(context),
            coroutineScope = engineScope
        )
    }

    @After
    fun tearDown() {
        engineScope.cancel()
    }

    @Test
    fun widgetSnapshotUsesCanonicalContextInsteadOfLegacyCitySelection() = runBlocking {
        citySelectionRepository.setSelectedCity("hamburg")
        locationRepository.setManualLocation(
            country = "xk",
            city = "prishtina",
            lat = 42.6631,
            lng = 21.1656,
            timezone = "Europe/Belgrade"
        )

        val canonicalContext = engine.getCanonicalContext()
        val before = LocalDate.now(canonicalContext.timezone)
        val snapshot = engine.getWidgetSnapshot()!!
        val after = LocalDate.now(canonicalContext.timezone)

        assertEquals("Prishtinë", snapshot.locationName)
        assertEquals(canonicalContext.timezone, snapshot.zoneId)
        assertTrue(snapshot.date == before || snapshot.date == after)
        assertEquals(snapshot.date, snapshot.prayerTimes.date)
        assertEquals(canonicalContext.latitude, snapshot.prayerTimes.metadata.latitude, 0.0001)
        assertEquals(canonicalContext.longitude, snapshot.prayerTimes.metadata.longitude, 0.0001)
        assertEquals(canonicalContext.timezone.id, snapshot.prayerTimes.metadata.timezone)
    }

    @Test
    fun widgetSnapshotPrayerValuesMatchCanonicalDailyCalculation() = runBlocking {
        locationRepository.setManualLocation(
            country = "xk",
            city = "prishtina",
            lat = 42.6631,
            lng = 21.1656,
            timezone = "Europe/Belgrade"
        )

        val snapshot = engine.getWidgetSnapshot()!!
        val canonical = engine.getCanonicalPrayerTimesForDate(snapshot.date)!!

        assertEquals(canonical.imsak, snapshot.prayerTimes.imsak)
        assertEquals(canonical.fajr, snapshot.prayerTimes.fajr)
        assertEquals(canonical.sunrise, snapshot.prayerTimes.sunrise)
        assertEquals(canonical.dhuhr, snapshot.prayerTimes.dhuhr)
        assertEquals(canonical.asr, snapshot.prayerTimes.asr)
        assertEquals(canonical.maghrib, snapshot.prayerTimes.maghrib)
        assertEquals(canonical.isha, snapshot.prayerTimes.isha)
    }

    @Test
    fun widgetSnapshotDateUsesCanonicalZoneAtYearBoundary() = runBlocking {
        locationRepository.setManualLocation(
            country = "xk",
            city = "prishtina",
            lat = 42.6631,
            lng = 21.1656,
            timezone = "Europe/Belgrade"
        )
        val clock = Clock.fixed(Instant.parse("2025-12-31T23:30:00Z"), ZoneId.of("UTC"))

        val snapshot = engine.getWidgetSnapshot(clock)!!

        assertEquals(LocalDate.of(2026, 1, 1), snapshot.date)
        assertEquals(ZoneId.of("Europe/Belgrade"), snapshot.zoneId)
        assertEquals(LocalDate.of(2026, 1, 1), snapshot.prayerTimes.date)
    }

    @Test
    fun widgetSnapshotFollowsLiveLocationContext() = runBlocking {
        locationRepository.setAutoLocationSettings(
            country = "de",
            city = "munich",
            lat = 48.137,
            lng = 11.575,
            timezone = "Europe/Berlin"
        )

        val snapshot = engine.getWidgetSnapshot()!!

        assertEquals("Munich", snapshot.locationName)
        assertEquals(ZoneId.of("Europe/Berlin"), snapshot.zoneId)
        assertEquals(48.137, snapshot.prayerTimes.metadata.latitude, 0.0)
        assertEquals(11.575, snapshot.prayerTimes.metadata.longitude, 0.0)
        assertEquals("Europe/Berlin", snapshot.prayerTimes.metadata.timezone)
    }
}
