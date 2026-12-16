package com.example.data.repository

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.LocationSettings
import com.example.data.preferences.dataStore
import com.example.data.preferences.locationCoordinatesDataStore
import com.example.di.AppDependencies
import com.example.engine.EngineLocator
import com.example.engine.PrayerEngine
import com.example.ui.viewmodels.QuranReaderViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.IOException
import java.time.ZoneId
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

/**
 * P3.6E — repository ownership, ViewModel lifecycle, DataStore resilience and
 * non-blocking initialization.
 *
 * The collector instrumentation in [LocationRepository] and [EngineLocator] exists only
 * to make ownership observable from tests; production code never reads it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class P36ERepositoryLifecycleTest {

    private lateinit var application: Application
    private lateinit var context: Context

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        context = application
        runBlocking {
            context.dataStore.edit { it.clear() }
        context.locationCoordinatesDataStore.edit { it.clear() }
            EngineLocator.resetForTests()
            AppDependencies.resetForTests()
            awaitCollectorCount(0)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            EngineLocator.resetForTests()
            AppDependencies.resetForTests()
            awaitCollectorCount(0)
        }
    }

    private suspend fun awaitCollectorCount(expected: Int) {
        withTimeout(10_000) {
            while (LocationRepository.activeSettingsCollectors.get() != expected) {
                delay(10)
            }
        }
    }

    // =======================================
    // A. Repository ownership
    // =======================================

    @Test
    fun `repeated access returns one authoritative repository and one collector`() = runBlocking {
        val startsBefore = LocationRepository.settingsCollectorStarts.get()
        val first = AppDependencies.locationRepository(context)

        repeat(50) {
            assertSame(first, AppDependencies.locationRepository(context))
        }

        awaitCollectorCount(1)
        assertEquals(startsBefore + 1, LocationRepository.settingsCollectorStarts.get())
        first.awaitInitialized()
        assertTrue(first.isInitializedForTests)
    }

    @Test
    fun `concurrent first access creates exactly one graph and one collector`() = runBlocking {
        val startsBefore = LocationRepository.settingsCollectorStarts.get()
        val repositories = Collections.synchronizedList(mutableListOf<LocationRepository>())

        val threads = (1..16).map {
            thread {
                repeat(10) {
                    repositories.add(AppDependencies.locationRepository(context))
                }
            }
        }
        threads.forEach { it.join() }

        assertEquals(1, repositories.toSet().size)
        awaitCollectorCount(1)
        assertEquals(startsBefore + 1, LocationRepository.settingsCollectorStarts.get())
    }

    @Test
    fun `concurrent first engine access creates one engine graph`() = runBlocking {
        val creationsBefore = EngineLocator.engineCreations.get()
        val engines = Collections.synchronizedList(mutableListOf<PrayerEngine>())

        val threads = (1..16).map {
            thread {
                repeat(10) {
                    engines.add(EngineLocator.getPrayerEngine(context))
                }
            }
        }
        threads.forEach { it.join() }

        assertEquals(1, engines.toSet().size)
        assertEquals(creationsBefore + 1, EngineLocator.engineCreations.get())
        assertSame(
            AppDependencies.locationRepository(context),
            EngineLocator.getLocationRepository(context)
        )
        awaitCollectorCount(1)
    }

    // =======================================
    // B. ViewModel lifecycle
    // =======================================

    @Test
    fun `fifty ViewModel create-clear cycles leave only the application collector`() = runBlocking {
        val sharedRepository = AppDependencies.locationRepository(context)
        awaitCollectorCount(1)
        assertEquals(0, P36ECollectingViewModel.activeCollections.get())

        repeat(50) { index ->
            val store = ViewModelStore()
            val provider = ViewModelProvider(store, testViewModelFactory(application))

            val quranViewModel = provider.get(QuranReaderViewModel::class.java)
            val quranScope = quranViewModel.viewModelScope
            val collectingViewModel = provider.get(P36ECollectingViewModel::class.java)
            val collectingScope = collectingViewModel.viewModelScope

            assertTrue("cycle $index: quran scope should be active", quranScope.isActive)
            assertTrue("cycle $index: collector scope should be active", collectingScope.isActive)

            withTimeout(5_000) {
                while (P36ECollectingViewModel.activeCollections.get() != 1) {
                    delay(10)
                }
            }

            store.clear()

            withTimeout(5_000) {
                while (P36ECollectingViewModel.activeCollections.get() != 0) {
                    delay(10)
                }
            }
            assertFalse("cycle $index: quran scope must be cancelled", quranScope.isActive)
            assertFalse("cycle $index: collector scope must be cancelled", collectingScope.isActive)

            assertEquals(
                "cycle $index: shared collector must stay exactly one",
                1,
                LocationRepository.activeSettingsCollectors.get()
            )
        }

        // Re-entering Quran screens must not grow the persistent collector count.
        awaitCollectorCount(1)
        assertEquals(1, LocationRepository.activeSettingsCollectors.get())
        assertSame(sharedRepository, AppDependencies.locationRepository(context))
    }

    private fun testViewModelFactory(app: Application): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return when {
                    modelClass.isAssignableFrom(QuranReaderViewModel::class.java) ->
                        QuranReaderViewModel(app) as T
                    modelClass.isAssignableFrom(P36ECollectingViewModel::class.java) ->
                        P36ECollectingViewModel(app) as T
                    else -> error("Unexpected ViewModel: ${modelClass.name}")
                }
            }
        }

    // =======================================
    // D. DataStore resilience
    // =======================================

    @Test
    fun `recoverable IOException is retried without killing the collector`() = runBlocking {
        val first = LocationSettings(
            locationMode = "AUTO",
            country = "gb",
            city = "london",
            latitude = 51.5074,
            longitude = -0.1278,
            timezone = "Europe/London"
        )
        val second = LocationSettings(
            locationMode = "AUTO",
            country = "de",
            city = "berlin",
            latitude = 52.5200,
            longitude = 13.4050,
            timezone = "Europe/Berlin"
        )

        val attempts = AtomicInteger(0)
        val source: Flow<LocationSettings> = flow {
            if (attempts.incrementAndGet() == 1) {
                emit(first)
                throw IOException("simulated DataStore read failure")
            }
            // Re-emission of the same settings after the retry must not re-resolve.
            emit(first)
            emit(second)
            awaitCancellation()
        }

        val scanner = P36ECountingDatasetScanner(context)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val repository = LocationRepository(
            context = context,
            preferencesManager = LocationPreferencesManager(context),
            datasetResolver = DatasetResolver(context, scanner),
            scope = scope,
            settingsFlowOverride = source
        )

        try {
            withTimeout(10_000) {
                repository.locationSettings.first { it.city == "berlin" }
            }

            assertEquals("first settings + new settings", 2, scanner.scans.get())
            assertFalse("dataset resolution must not run on the main thread", scanner.scannedOnMainThread)
            awaitCollectorCount(1)
        } finally {
            scope.cancel()
        }
        awaitCollectorCount(0)
    }

    @Test
    fun `cancellation propagates instead of being retried`() = runBlocking {
        val startsBefore = LocationRepository.settingsCollectorStarts.get()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val started = CompletableDeferred<Unit>()

        try {
            LocationRepository(
                context = context,
                preferencesManager = LocationPreferencesManager(context),
                datasetResolver = DatasetResolver(context),
                scope = scope,
                settingsFlowOverride = flow {
                    started.complete(Unit)
                    throw CancellationException("cancelled")
                }
            )

            withTimeout(5_000) { started.await() }
            withTimeout(5_000) {
                while (LocationRepository.activeSettingsCollectors.get() != 0) {
                    delay(10)
                }
            }
            assertEquals(startsBefore + 1, LocationRepository.settingsCollectorStarts.get())
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `a new location reaches both the engine and the UI`() = runBlocking {
        val repository = AppDependencies.locationRepository(context)
        awaitCollectorCount(1)

        repository.setManualLocation(
            country = "gb",
            city = "london",
            lat = 51.5074,
            lng = -0.1278,
            timezone = "Europe/London"
        )

        val settings = withTimeout(5_000) {
            repository.locationSettings.first { it.city == "london" }
        }
        assertEquals("Europe/London", settings.timezone)

        val engine = EngineLocator.getPrayerEngine(context)
        withTimeout(5_000) {
            while (engine.getCanonicalContext().timezone != ZoneId.of("Europe/London")) {
                delay(20)
            }
        }
        assertEquals(ZoneId.of("Europe/London"), engine.getCanonicalContext().timezone)
        assertEquals(1, LocationRepository.activeSettingsCollectors.get())
    }

    // =======================================
    // E. Main-thread safety / static guard
    // =======================================

    @Test
    fun `repository construction is non-blocking and does not wait for settings`() {
        val neverEnding = flow<LocationSettings> { awaitCancellation() }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        val startedAt = System.nanoTime()
        val repository = LocationRepository(
            context = context,
            preferencesManager = LocationPreferencesManager(context),
            datasetResolver = DatasetResolver(context),
            scope = scope,
            settingsFlowOverride = neverEnding
        )
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000

        assertFalse("construction must not wait for the first settings", repository.isInitializedForTests)
        assertTrue("construction took ${elapsedMs}ms", elapsedMs < 1_000)
        scope.cancel()
    }

    @Test
    fun `production repository flow path contains no runBlocking`() {
        val source = productionSource("app/src/main/java/com/example/data/repository/LocationRepository.kt")
        assertFalse(source.contains("import kotlinx.coroutines.runBlocking"))
        assertFalse(
            "runBlocking call found in production repository",
            Regex("""\brunBlocking\s*[({]""").containsMatchIn(source)
        )
        // The synchronous dataset helper must not call the blocking resolver.
        assertFalse(source.contains("datasetResolver.resolveDatasetPath"))

        val resolverSource = productionSource(
            "app/src/main/java/com/example/data/repository/DatasetResolver.kt"
        )
        assertFalse(resolverSource.contains("import kotlinx.coroutines.runBlocking"))
        assertFalse(
            "runBlocking call found in dataset resolution",
            Regex("""\brunBlocking\s*[({]""").containsMatchIn(resolverSource)
        )
    }

    private fun productionSource(relativePath: String): String {
        val candidates = listOf(File(relativePath), File("../$relativePath"))
        return candidates.firstOrNull { it.isFile }?.readText()
            ?: error("Cannot locate $relativePath from ${File(".").absolutePath}")
    }
}

/**
 * Test-only ViewModel that collects the shared location settings on `viewModelScope`.
 * Clearing it must cancel the collection without touching the application collector.
 */
class P36ECollectingViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        /** Test instrumentation: ViewModel-owned collectors alive right now. */
        val activeCollections = AtomicInteger(0)
    }

    val collectionStarted = CompletableDeferred<Unit>()

    init {
        viewModelScope.launch {
            activeCollections.incrementAndGet()
            try {
                AppDependencies.locationRepository(application).locationSettings.collect {
                    collectionStarted.complete(Unit)
                }
            } finally {
                activeCollections.decrementAndGet()
            }
        }
    }
}

/**
 * Counts dataset resolutions and records whether they ran on the main thread. The
 * production scanner caches its result, so this override deliberately does not.
 */
class P36ECountingDatasetScanner(context: Context) : DatasetScanner(context) {
    val scans = AtomicInteger(0)

    @Volatile
    var scannedOnMainThread: Boolean = false

    override suspend fun scanDatasets(): List<DatasetInfo> {
        scans.incrementAndGet()
        scannedOnMainThread = Looper.myLooper() == Looper.getMainLooper()
        return listOf(
            DatasetInfo("xk", "prishtina", "Prishtinë", 42.6629, 21.1655, "datasets/kosove/prishtina/"),
            DatasetInfo("gb", "london", "London", 51.5074, -0.1278, "datasets/gb/london/"),
            DatasetInfo("de", "berlin", "Berlin", 52.5200, 13.4050, "datasets/de/berlin/"),
            DatasetInfo("diaspore", "diaspore", "Diasporë", 0.0, 0.0, "DIASPORA")
        )
    }
}
