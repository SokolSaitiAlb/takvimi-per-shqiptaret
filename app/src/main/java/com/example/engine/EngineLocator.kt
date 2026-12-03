package com.example.engine

import android.content.Context
import com.example.data.preferences.PrayerPreferencesManager
import com.example.data.repository.LocationRepository
import com.example.di.AppDependencies
import com.takvimi.shqiptaret.data.CitySelectionRepository
import com.takvimi.shqiptaret.data.CitySelectionRepositoryImpl
import com.takvimi.shqiptaret.data.PrayerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.util.concurrent.atomic.AtomicInteger

/**
 * P3.6E — process-lifetime engine locator.
 *
 * [prayerEngine] is initialized with double-checked locking so concurrent first access
 * cannot create duplicate engine graphs or duplicate location collectors. The engine
 * shares the application-level [LocationRepository] from [AppDependencies]; it never
 * constructs a repository of its own.
 */
object EngineLocator {
    @Volatile
    private var prayerEngine: PrayerEngine? = null

    /** Test instrumentation: how many engine graphs were created. */
    internal val engineCreations = AtomicInteger(0)

    @Volatile
    var engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private set

    fun getLocationRepository(context: Context): LocationRepository =
        AppDependencies.locationRepository(context)

    fun getPrayerEngine(context: Context): PrayerEngine {
        prayerEngine?.let { return it }
        return synchronized(this) {
            prayerEngine ?: createPrayerEngine(context.applicationContext).also {
                prayerEngine = it
            }
        }
    }

    private fun createPrayerEngine(appCtx: Context): PrayerEngine {
        engineCreations.incrementAndGet()
        val canonicalPrayerRepository = PrayerRepository(appCtx)
        val citySelectionRepository = CitySelectionRepositoryImpl(appCtx, canonicalPrayerRepository)
        val prayerPreferencesManager = PrayerPreferencesManager(appCtx)
        val locationRepository = AppDependencies.locationRepository(appCtx)

        val nextPrayerCalculator = NextPrayerCalculator()
        val countdownEngine = CountdownEngine()
        val prayerScheduler = PrayerScheduler()
        val notificationEngine = NotificationEngine(appCtx)

        return PrayerEngine(
            prayerRepository = canonicalPrayerRepository,
            citySelectionRepository = citySelectionRepository,
            prayerPreferencesManager = prayerPreferencesManager,
            locationRepository = locationRepository,
            nextPrayerCalculator = nextPrayerCalculator,
            countdownEngine = countdownEngine,
            prayerScheduler = prayerScheduler,
            notificationEngine = notificationEngine,
            coroutineScope = engineScope
        )
    }

    /**
     * Test-only reset. The production graph is process-lifetime and is never reset.
     */
    internal fun resetForTests() {
        prayerEngine = null
        engineScope.cancel()
        engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
