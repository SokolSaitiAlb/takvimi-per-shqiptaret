package com.example.engine

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.LocationSettings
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.ZoneId

/**
 * Exercises the real PrayerEngine entry points with the real canonical dataset index.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CanonicalPrayerEngineIntegrationTest {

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
        engine = buildEngine(locationRepository, engineScope)
    }

    private fun buildEngine(
        locationRepository: LocationRepository,
        scope: CoroutineScope
    ): PrayerEngine = PrayerEngine(
        prayerRepository = prayerRepository,
        citySelectionRepository = citySelectionRepository,
        prayerPreferencesManager = prayerPreferencesManager,
        locationRepository = locationRepository,
        nextPrayerCalculator = NextPrayerCalculator(),
        countdownEngine = CountdownEngine(),
        prayerScheduler = PrayerScheduler(),
        notificationEngine = NotificationEngine(context),
        coroutineScope = scope
    )

    @After
    fun tearDown() {
        engineScope.cancel()
    }

    @Test
    fun homeAndOfflineCalculationsAgreeForTheSameCity() = runBlocking {
        locationRepository.setManualLocation(
            country = "xk",
            city = "prishtina",
            lat = 42.6631,
            lng = 21.1656,
            timezone = "Europe/Belgrade"
        )
        val date = LocalDate.of(2026, 6, 15)

        val home = engine.getCanonicalPrayerTimesForDate(date)!!
        val offline = engine.getPrayerTimesForCityAndDate("prishtina", date)

        assertEquals(home.imsak, offline.imsak)
        assertEquals(home.fajr, offline.fajr)
        assertEquals(home.sunrise, offline.sunrise)
        assertEquals(home.dhuhr, offline.dhuhr)
        assertEquals(home.asr, offline.asr)
        assertEquals(home.maghrib, offline.maghrib)
        assertEquals(home.isha, offline.isha)
        assertEquals(home.metadata.timezone, offline.metadata.timezone)
        assertEquals(home.metadata.latitude, offline.metadata.latitude, 0.0001)
        assertEquals(home.metadata.longitude, offline.metadata.longitude, 0.0001)
    }

    @Test
    fun manualProfileCoordinatesAndProfileOverrideStaleCitySelection() = runBlocking {
        citySelectionRepository.setSelectedCity("hamburg")
        locationRepository.setManualLocation(
            country = "xk",
            city = "Dragash",
            lat = 42.0622,
            lng = 20.6547,
            timezone = "Europe/Pristina",
            municipality = "Sharr",
            locality = "Dragash",
            selectedProfileId = "sharri"
        )

        val context = engine.getCanonicalContext()
        assertEquals(CanonicalLocationSource.MANUAL_PROFILE, context.locationSource)
        assertEquals(42.0622, context.latitude, 0.0)
        assertEquals(20.6547, context.longitude, 0.0)
        assertEquals("sharri", context.selectedProfileId)
        assertEquals("sharri", context.resolvedProfileId)
        assertEquals(ZoneId.of("Europe/Belgrade"), engine.getEffectiveZoneId())

        val coordinates = engine.getEffectiveCoordinates()!!
        assertEquals(42.0622, coordinates.first, 0.0)
        assertEquals(20.6547, coordinates.second, 0.0)

        val times = engine.getCanonicalPrayerTimesForDate(LocalDate.of(2026, 6, 15))!!
        assertEquals(42.0622, times.metadata.latitude, 0.0)
        assertEquals(20.6547, times.metadata.longitude, 0.0)
    }

    @Test
    fun liveGpsCoordinatesAreUsedInsteadOfStaleDatasetCoordinates() = runBlocking {
        locationRepository.setAutoLocationSettings(
            country = "de",
            city = "munich",
            lat = 48.137,
            lng = 11.575,
            timezone = "Europe/Berlin"
        )

        val context = engine.getCanonicalContext()
        assertEquals(CanonicalLocationSource.LIVE_LOCATION, context.locationSource)
        assertEquals(48.137, context.latitude, 0.0)
        assertEquals(11.575, context.longitude, 0.0)
        assertEquals(ZoneId.of("Europe/Berlin"), context.timezone)

        val times = engine.getCanonicalPrayerTimesForDate(LocalDate.of(2026, 6, 15))!!
        assertEquals(48.137, times.metadata.latitude, 0.0)
        assertEquals(11.575, times.metadata.longitude, 0.0)
        assertEquals("Europe/Berlin", times.metadata.timezone)
    }

    @Test
    fun automaticOnboardingModeUsesLiveCoordinates() = runBlocking {
        locationPreferencesManager.saveLocationSettings(
            mode = "AUTOMATIC",
            country = "de",
            city = "munich",
            lat = 48.137,
            lng = 11.575,
            timezone = "Europe/Berlin"
        )
        locationRepository.refreshSettings()

        val context = engine.getCanonicalContext()
        assertEquals(CanonicalLocationSource.LIVE_LOCATION, context.locationSource)
        assertEquals(48.137, context.latitude, 0.0)
        assertEquals(11.575, context.longitude, 0.0)
    }

    @Test
    fun monthCalculationReturnsEmptyWhileLocationIsUnavailable() = runBlocking {
        locationPreferencesManager.saveLocationSettings(
            mode = "AUTO",
            country = "",
            city = "hajvali",
            lat = 42.6210,
            lng = 21.1660,
            timezone = "Europe/Belgrade"
        )
        val unavailableRepository = LocationRepository(
            context,
            locationPreferencesManager,
            DatasetResolver(context)
        )
        val unavailableScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val unavailableEngine = buildEngine(unavailableRepository, unavailableScope)
        assertFalse(unavailableRepository.isReady)

        val times = unavailableEngine.getPrayerTimesForMonth(2026, 6)

        assertTrue("No prayer times may be calculated without a validated location", times.isEmpty())
        unavailableEngine.initialize() // must not throw
        // Every calculation entry point must be recoverable while the recovery surface is
        // visible. Null means "no canonical location", never a fabricated fallback.
        assertNull(unavailableEngine.getWidgetSnapshot())
        assertNull(unavailableEngine.getEffectiveCoordinates())
        assertNull(unavailableEngine.getPrayerTimesForDate(LocalDate.of(2026, 6, 15)))
        assertNull(unavailableEngine.getCanonicalPrayerTimesForDate(LocalDate.of(2026, 6, 15)))
        unavailableScope.cancel()
    }

    @Test
    fun monthCalculationReturnsEmptyWhileLocationIsLoading() = runBlocking {
        val loadingRepositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val loadingRepository = LocationRepository(
            context,
            LocationPreferencesManager(context),
            DatasetResolver(context),
            scope = loadingRepositoryScope,
            settingsFlowOverride = MutableSharedFlow<LocationSettings>()
        )
        val loadingScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val loadingEngine = buildEngine(loadingRepository, loadingScope)
        assertFalse(loadingRepository.isReady)
        assertEquals(
            com.example.data.repository.LocationInitializationState.Loading,
            loadingRepository.initializationState.value
        )

        val times = loadingEngine.getPrayerTimesForMonth(2026, 6)

        assertTrue("No prayer times may be calculated while location is Loading", times.isEmpty())
        loadingScope.cancel()
        loadingRepositoryScope.cancel()
    }

    @Test
    fun selectingADatasetCityClearsStaleProfileAndPlaceNames() = runBlocking {
        locationRepository.setManualLocation(
            country = "xk",
            city = "Dragash",
            lat = 42.0622,
            lng = 20.6547,
            timezone = "Europe/Pristina",
            municipality = "Sharr",
            locality = "Dragash",
            selectedProfileId = "sharri"
        )
        assertEquals("sharri", locationRepository.locationSettings.value.selectedProfileId)

        locationRepository.setManualLocation(
            country = "de",
            city = "hamburg",
            lat = 53.551,
            lng = 9.9941,
            timezone = "Europe/Berlin"
        )

        val settings = locationRepository.locationSettings.value
        assertNull(settings.selectedProfileId)
        assertNull(settings.municipality)
        assertNull(settings.locality)
        assertEquals("hamburg", settings.city)
        assertEquals("de", settings.country)
    }
}
