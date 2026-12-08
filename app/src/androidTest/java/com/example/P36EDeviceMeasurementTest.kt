package com.example

import android.app.Application
import android.content.Intent
import android.os.Debug
import android.os.StrictMode
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.notifications.AppNotificationScheduler
import com.example.data.notifications.NotificationPublisherReceiver
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.TimezoneSource
import com.example.di.AppDependencies
import com.example.engine.EngineLocator
import com.example.data.repository.LocationRepository
import com.example.ui.viewmodels.QuranHomeViewModel
import com.example.ui.viewmodels.QuranReaderViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicInteger

/**
 * P3.6E — physical-device measurements on the Pixel 8a.
 *
 * This is a measurement harness, not a CI assertion suite: every metric is logged with
 * the `P36EMeasure` tag so the report can quote real values from `adb logcat`.
 */
@RunWith(AndroidJUnit4::class)
class P36EDeviceMeasurementTest {

    private lateinit var application: Application

    @Before
    fun setUp() {
        application = InstrumentationRegistry.getInstrumentation()
            .targetContext.applicationContext as Application
    }

    private fun log(metric: String, value: String) {
        Log.i("P36EMeasure", "$metric=$value")
    }

    private fun usedHeapBytes(): Long {
        System.gc()
        Thread.sleep(150)
        System.gc()
        val runtime = Runtime.getRuntime()
        return runtime.totalMemory() - runtime.freeMemory()
    }

    private fun activeCollectors(): Int = LocationRepository.activeSettingsCollectors.get()

    @Test
    fun measureRepositoryLifecycleAndTransitions() = runBlocking {
        val heapBefore = usedHeapBytes()
        log("heap_before_bytes", heapBefore.toString())

        // --- Main-thread construction latency + StrictMode disk I/O -----------------
        var constructionMs = -1L
        val mainThreadDiskViolations = AtomicInteger(0)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val policy = StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .penaltyListener(application.mainExecutor) { mainThreadDiskViolations.incrementAndGet() }
                .build()
            StrictMode.setThreadPolicy(policy)
            val startedAt = System.nanoTime()
            AppDependencies.graph(application)
            constructionMs = (System.nanoTime() - startedAt) / 1_000_000
            StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.LAX)
        }
        log("main_thread_construction_ms", constructionMs.toString())
        log("main_thread_disk_violations", mainThreadDiskViolations.get().toString())

        val repository = AppDependencies.locationRepository(application)
        val startsBefore = LocationRepository.settingsCollectorStarts.get()
        repository.awaitInitialized()
        log("initialized", repository.isInitializedForTests.toString())
        log("collectors_after_graph", activeCollectors().toString())

        // --- 50 repeated repository accesses ---------------------------------------
        val accessStart = System.nanoTime()
        repeat(50) {
            assertSame(repository, AppDependencies.locationRepository(application))
        }
        val accessMs = (System.nanoTime() - accessStart) / 1_000_000
        log("fifty_repository_accesses_ms", accessMs.toString())
        log("collectors_after_50_accesses", activeCollectors().toString())

        // --- 50 ViewModel create/clear cycles --------------------------------------
        val baselineVmCollectors = DeviceCollectingViewModel.active.get()
        val vmStart = System.nanoTime()
        repeat(50) { index ->
            val store = ViewModelStore()
            val provider = ViewModelProvider(store, factory(application))
            val quran = provider.get(QuranReaderViewModel::class.java)
            val quranScope = quran.viewModelScope
            val collector = provider.get(DeviceCollectingViewModel::class.java)
            val collectorScope = collector.viewModelScope

            withTimeout(5_000) {
                while (DeviceCollectingViewModel.active.get() != baselineVmCollectors + 1) {
                    delay(5)
                }
            }
            store.clear()
            withTimeout(5_000) {
                while (DeviceCollectingViewModel.active.get() != baselineVmCollectors) {
                    delay(5)
                }
            }
            assertTrue("cycle $index quran scope", !quranScope.isActive)
            assertTrue("cycle $index collector scope", !collectorScope.isActive)
            assertEquals(1, activeCollectors())
        }
        val vmMs = (System.nanoTime() - vmStart) / 1_000_000
        log("fifty_viewmodel_cycles_ms", vmMs.toString())
        log("collectors_after_50_viewmodels", activeCollectors().toString())

        // --- Repeated Quran screen entry/exit --------------------------------------
        val quranStart = System.nanoTime()
        repeat(50) {
            val store = ViewModelStore()
            val provider = ViewModelProvider(store, factory(application))
            provider.get(QuranHomeViewModel::class.java)
            store.clear()
        }
        val quranMs = (System.nanoTime() - quranStart) / 1_000_000
        log("fifty_quran_entry_exit_ms", quranMs.toString())
        log("collectors_after_quran_cycles", activeCollectors().toString())

        // --- 30 location transitions -----------------------------------------------
        val transitions = listOf(
            Triple("xk", "prishtine", "Europe/Belgrade") to Triple(42.6629, 21.1655, "Prishtinë"),
            Triple("al", "tirane", "Europe/Tirane") to Triple(41.3275, 19.8187, "Tiranë")
        )
        val transitionStart = System.nanoTime()
        var lastZone = "Europe/Belgrade"
        repeat(30) { index ->
            val (identity, position) = transitions[index % transitions.size]
            val (country, city, zone) = identity
            val (lat, lng, _) = position
            repository.setManualLocation(
                country = country,
                city = city,
                lat = lat,
                lng = lng,
                timezone = zone
            )
            lastZone = zone
        }
        withTimeout(10_000) {
            repository.locationSettings.first { it.timezone == lastZone }
        }
        val transitionMs = (System.nanoTime() - transitionStart) / 1_000_000
        log("thirty_location_transitions_ms", transitionMs.toString())
        log("final_repository_zone", repository.locationSettings.value.timezone)

        val engine = EngineLocator.getPrayerEngine(application)
        withTimeout(10_000) {
            while (engine.getCanonicalContext().timezone != ZoneId.of(lastZone)) {
                delay(20)
            }
        }
        log("final_engine_zone", engine.getCanonicalContext().timezone.id)
        log("engine_creations", EngineLocator.engineCreations.get().toString())

        // --- DataStore propagation latency -----------------------------------------
        val manager = LocationPreferencesManager(application)
        val propagationStart = System.nanoTime()
        manager.saveLocationSettings(
            mode = "MANUAL",
            country = "gb",
            city = "london",
            lat = 51.5074,
            lng = -0.1278,
            timezone = "Europe/London",
            timezoneSource = TimezoneSource.MANUAL
        )
        withTimeout(10_000) {
            repository.locationSettings.first {
                it.city == "london" && it.timezone == "Europe/London"
            }
        }
        val propagationMs = (System.nanoTime() - propagationStart) / 1_000_000
        log("datastore_propagation_ms", propagationMs.toString())

        // --- Repeated alarm scheduling ---------------------------------------------
        val scheduler = AppNotificationScheduler(application)
        val scheduleStart = System.nanoTime()
        repeat(3) {
            scheduler.scheduleTodayAlarmsSuspending()
        }
        val scheduleMs = (System.nanoTime() - scheduleStart) / 1_000_000
        log("three_schedule_runs_ms", scheduleMs.toString())
        log("collectors_after_scheduling", activeCollectors().toString())
        assertEquals(1, activeCollectors())
        assertEquals(startsBefore + 1, LocationRepository.settingsCollectorStarts.get())

        // --- Receiver scope termination --------------------------------------------
        repeat(3) {
            NotificationPublisherReceiver().onReceive(
                application,
                Intent(application, NotificationPublisherReceiver::class.java).apply {
                    putExtra(
                        NotificationPublisherReceiver.EXTRA_TYPE,
                        NotificationPublisherReceiver.TYPE_PRAYER_ALERT
                    )
                    putExtra(NotificationPublisherReceiver.EXTRA_PRAYER_NAME, "Fajr")
                    putExtra(NotificationPublisherReceiver.EXTRA_PRAYER_TIME, "05:00")
                }
            )
        }
        withTimeout(10_000) {
            while (NotificationPublisherReceiver.activeReceiverScopes.get() != 0) {
                delay(10)
            }
        }
        log("receiver_scopes_after", NotificationPublisherReceiver.activeReceiverScopes.get().toString())

        val heapAfter = usedHeapBytes()
        log("heap_after_bytes", heapAfter.toString())
        log("heap_delta_bytes", (heapAfter - heapBefore).toString())
        log("native_heap_bytes", Debug.getNativeHeapAllocatedSize().toString())
        log("collectors_final", activeCollectors().toString())
        assertEquals(1, activeCollectors())
    }

    private fun factory(app: Application): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(QuranReaderViewModel::class.java) ->
                        QuranReaderViewModel(app) as T
                    modelClass.isAssignableFrom(QuranHomeViewModel::class.java) ->
                        QuranHomeViewModel(app) as T
                    modelClass.isAssignableFrom(DeviceCollectingViewModel::class.java) ->
                        DeviceCollectingViewModel(app) as T
                    else -> error("Unexpected ViewModel: ${modelClass.name}")
                }
            }
        }
}

class DeviceCollectingViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        val active = AtomicInteger(0)
    }

    init {
        viewModelScope.launch {
            active.incrementAndGet()
            try {
                AppDependencies.locationRepository(application).locationSettings.collect { }
            } finally {
                active.decrementAndGet()
            }
        }
    }
}
