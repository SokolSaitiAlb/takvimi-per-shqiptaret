package com.example.engine

import android.util.Log
import com.example.data.models.DayPrayerTimes
import com.example.data.preferences.LocationSettings
import com.example.data.preferences.PrayerCalculationSettings
import com.example.data.preferences.PrayerPreferencesManager
import com.example.data.repository.CityAliasResolver
import com.example.data.repository.LocationInitializationState
import com.example.data.repository.LocationRepository
import com.example.engine.profiles.KosovoRegionalPrayerProfile
import com.takvimi.shqiptaret.data.CitySelectionRepository
import com.takvimi.shqiptaret.data.PrayerRepository
import com.takvimi.shqiptaret.model.CityMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone

/**
 * One coherent snapshot for widget rendering: the display name, local date, timezone and
 * prayer times all originate from the same [CanonicalPrayerContext].
 */
data class PrayerWidgetSnapshot(
    val locationName: String,
    val date: LocalDate,
    val zoneId: ZoneId,
    val prayerTimes: CanonicalDayPrayerTimes
)

class PrayerEngine(
    val prayerRepository: PrayerRepository,
    val citySelectionRepository: CitySelectionRepository,
    private val prayerPreferencesManager: PrayerPreferencesManager,
    private val locationRepository: LocationRepository,
    private val nextPrayerCalculator: NextPrayerCalculator,
    private val countdownEngine: CountdownEngine,
    private val prayerScheduler: PrayerScheduler,
    private val notificationEngine: NotificationEngine,
    private val coroutineScope: CoroutineScope
) {
    private val _prayerState = MutableStateFlow(PrayerState())
    val prayerState: StateFlow<PrayerState> = _prayerState.asStateFlow()

    private var todayData: DayPrayerTimes? = null
    private var tomorrowData: DayPrayerTimes? = null

    private val canonicalPrayerCalculator = CanonicalPrayerCalculator()
    private val dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    init {
        coroutineScope.launch {
            locationRepository.awaitInitialized()
            if (!locationRepository.isReady) return@launch
            countdownEngine.countdownState.collect { countdown ->
                if (countdown.isFinished) {
                    refreshPrayerState(LocalDateTime.now(getEffectiveZoneId()))
                } else {
                    _prayerState.value = _prayerState.value.copy(
                        remainingHours = countdown.remainingHours,
                        remainingMinutes = countdown.remainingMinutes,
                        remainingSeconds = countdown.remainingSeconds,
                        progress = countdown.progress
                    )
                }
            }
        }

        // Auto-refresh when canonical city selection changes. The calculation context itself
        // comes from the authoritative location settings, but Offline selection still needs
        // to keep the shared prayer state fresh.
        coroutineScope.launch {
            locationRepository.awaitInitialized()
            if (!locationRepository.isReady) return@launch
            citySelectionRepository.selectedCityIdFlow.collect {
                if (!locationRepository.isReady) return@collect
                val zoneId = getEffectiveZoneId()
                loadDataForDate(LocalDate.now(zoneId))
                refreshPrayerState(LocalDateTime.now(zoneId))
            }
        }

        // Auto-refresh when location settings change. A location transition must refresh
        // the canonical context and recreate the location-dependent alarms; otherwise
        // Home and the widgets would show the new place while the alarms still fire at
        // the old place's times.
        coroutineScope.launch {
            locationRepository.awaitInitialized()
            // locationSettings publishes the new values before the dataset lookup and
            // validation complete, so a calculation triggered directly from it can race
            // an Unavailable state. Only validated Ready snapshots drive calculations.
            locationRepository.initializationState
                .filterIsInstance<LocationInitializationState.Ready>()
                .map { it.snapshot.settings }
                .distinctUntilChanged()
                .collect {
                    val zoneId = getEffectiveZoneId()
                    val today = LocalDate.now(zoneId)
                    loadDataForDate(today)
                    refreshPrayerState(LocalDateTime.now(zoneId))

                    val todayPrayer = try {
                        getPrayerTimesForDate(today)
                    } catch (e: Exception) {
                        null
                    }
                    notificationEngine.rescheduleLocationDependentAlarms(zoneId, todayPrayer)
                }
        }

        // Auto-refresh when calculation settings change
        coroutineScope.launch {
            locationRepository.awaitInitialized()
            prayerPreferencesManager.preferencesFlow.collect {
                if (!locationRepository.isReady) return@collect
                val zoneId = getEffectiveZoneId()
                loadDataForDate(LocalDate.now(zoneId))
                refreshPrayerState(LocalDateTime.now(zoneId))
            }
        }
    }

    fun getEffectiveZoneId(): ZoneId {
        return getCanonicalContext().timezone
    }

    fun getEffectiveTimeZone(): TimeZone {
        return TimeZone.getTimeZone(getEffectiveZoneId())
    }

    suspend fun initialize() {
        locationRepository.awaitInitialized()
        if (!locationRepository.isReady) {
            Log.w("PrayerEngine", "Skipping initialization; location is not Ready")
            return
        }
        val zoneId = getEffectiveZoneId()
        loadDataForDate(LocalDate.now(zoneId))
        refreshPrayerState(LocalDateTime.now(zoneId))
    }

    /**
     * Resolves the one authoritative context used by Home, notifications and widgets.
     */
    fun getCanonicalContext(): CanonicalPrayerContext {
        check(locationRepository.isReady) { "Location not ready" }
        return requireCanonicalContext()
    }

    /**
     * Returns the canonical context only when the repository has a validated snapshot.
     * Startup, permission recovery and widget refreshes are asynchronous, so callers that
     * may race those transitions must use this accessor instead of assuming readiness.
     */
    private fun canonicalContextOrNull(): CanonicalPrayerContext? {
        if (!locationRepository.isReady) return null
        return requireCanonicalContext()
    }

    private fun requireCanonicalContext(): CanonicalPrayerContext {
        val settings = locationRepository.locationSettings.value
        return CanonicalPrayerContextResolver.fromSettings(
            settings = settings,
            datasetMetadata = findMatchingDatasetMetadata(settings)
        )
    }

    /**
     * Builds the widget's complete display context from one canonical location decision.
     * No legacy city-selection lookup is involved, so the title, date, timezone and
     * prayer values cannot come from different cities.
     *
     * Returns `null` when the location is not Ready so the widget can render its neutral
     * unavailable state instead of crashing or fabricating a fallback location.
     */
    suspend fun getWidgetSnapshot(clock: Clock? = null): PrayerWidgetSnapshot? {
        locationRepository.awaitInitialized()
        val context = canonicalContextOrNull() ?: run {
            Log.w("PrayerEngine", "Skipping widget snapshot; location is not Ready")
            return null
        }
        val prayerPrefs = prayerPreferencesManager.preferencesFlow.first()
        val zoneId = context.timezone
        val date = (clock?.instant() ?: Instant.now()).atZone(zoneId).toLocalDate()
        val canonical = calculateCanonicalPrayerTimes(date, context, prayerPrefs)
        return PrayerWidgetSnapshot(
            locationName = widgetLocationName(context),
            date = date,
            zoneId = zoneId,
            prayerTimes = canonical
        )
    }

    private fun widgetLocationName(context: CanonicalPrayerContext): String {
        val locality = context.locality.substringBefore(" (").trim()
        val municipality = context.municipality.trim()
        val candidate = locality.ifBlank { municipality }
        if (candidate.isBlank()) {
            val country = context.countryCode.uppercase(Locale.ROOT)
            return country.ifBlank { "Prishtinë" }
        }
        return candidate.replaceFirstChar { it.uppercaseChar() }
    }

    suspend fun getEffectiveCoordinates(): Pair<Double, Double>? {
        locationRepository.awaitInitialized()
        val context = canonicalContextOrNull() ?: return null
        return Pair(context.latitude, context.longitude)
    }

    suspend fun getPrayerTimesForDate(date: LocalDate): DayPrayerTimes? {
        locationRepository.awaitInitialized()
        val context = canonicalContextOrNull() ?: return null
        val prayerPrefs = prayerPreferencesManager.preferencesFlow.first()
        return calculateDayPrayerTimes(date, context, prayerPrefs)
    }

    suspend fun getCanonicalPrayerTimesForDate(date: LocalDate): CanonicalDayPrayerTimes? {
        locationRepository.awaitInitialized()
        val context = canonicalContextOrNull() ?: return null
        val prayerPrefs = prayerPreferencesManager.preferencesFlow.first()
        return calculateCanonicalPrayerTimes(date, context, prayerPrefs)
    }

    /**
     * Explicit-city (Offline) calculation. The requested city's complete metadata is the
     * sole source of coordinates, timezone, country and regional profile identity.
     */
    suspend fun getPrayerTimesForCityAndDate(cityId: String, date: LocalDate): CanonicalDayPrayerTimes {
        val metadata = prayerRepository.loadCityMetadata(cityId)
        val context = CanonicalPrayerContextResolver.fromExplicitCity(metadata)
        val prayerPrefs = prayerPreferencesManager.preferencesFlow.first()
        return calculateCanonicalPrayerTimes(date, context, prayerPrefs)
    }

    suspend fun getPrayerTimesForMonth(year: Int, month: Int): List<DayPrayerTimes> {
        // A caller may race startup or a location recovery. Returning no data is the
        // explicit recoverable result; throwing here would crash the app before the
        // recovery surface can be shown.
        if (!locationRepository.isReady) {
            Log.w("PrayerEngine", "Skipping month calculation; location is not Ready")
            return emptyList()
        }
        val context = getCanonicalContext()
        val prayerPrefs = prayerPreferencesManager.preferencesFlow.first()
        val daysInMonth = java.time.YearMonth.of(year, month).lengthOfMonth()
        val list = ArrayList<DayPrayerTimes>(daysInMonth)
        for (day in 1..daysInMonth) {
            val date = LocalDate.of(year, month, day)
            list.add(calculateDayPrayerTimes(date, context, prayerPrefs))
        }
        return list
    }

    fun getTodayPrayerTimes(): DayPrayerTimes? = todayData

    private suspend fun loadDataForDate(date: LocalDate) {
        val context = getCanonicalContext()
        val prayerPrefs = prayerPreferencesManager.preferencesFlow.first()
        todayData = calculateDayPrayerTimes(date, context, prayerPrefs)
        tomorrowData = calculateDayPrayerTimes(date.plusDays(1), context, prayerPrefs)
    }

    fun getActiveKosovoProfile(): KosovoRegionalPrayerProfile? {
        return getCanonicalContext().regionalProfile
    }

    fun calculateCanonicalPrayerTimes(
        date: LocalDate,
        context: CanonicalPrayerContext,
        prefs: PrayerCalculationSettings
    ): CanonicalDayPrayerTimes {
        val canonical = canonicalPrayerCalculator.calculate(date, context, prefs)

        Log.d("PrayerAudit", """
            === PRAYER CALCULATION AUDIT TRACE ===
            date: ${date.format(dateFormatter)}
            latitude: ${context.latitude}
            longitude: ${context.longitude}
            timezone: ${canonical.metadata.timezone}
            locationSource: ${context.locationSource}
            countryCode: ${context.countryCode}
            locality: ${context.locality}
            municipality: ${context.municipality}
            selectedProfileId: ${context.selectedProfileId ?: "None"}
            resolvedRegionalProfile: ${context.resolvedProfileId ?: "None"}
            calculationMethod: ${prefs.calculationMethod}
            isRegionalReference: ${canonicalPrayerCalculator.isRegionalReference(prefs)}
            profileStatus: ${if (canonicalPrayerCalculator.isRegionalReference(prefs)) "APPROXIMATION_ONLY" else "ASTRONOMICAL_MWL"}
            fajrAngle: ${canonical.metadata.fajrAngle}°
            ishaAngle: ${canonical.metadata.ishaAngle}°
            asrMadhab: ${canonical.metadata.asrMadhab}
            highLatitudeRule: ${canonical.metadata.highLatitudeRule}
            DAYPRAYERTIMES:
            Imsaku = ${canonical.imsak}
            Sabahu = ${canonical.fajr}
            Lindja e Diellit = ${canonical.sunrise}
            Dreka = ${canonical.dhuhr}
            Ikindia = ${canonical.asr}
            Akshami = ${canonical.maghrib}
            Jacia = ${canonical.isha}
        """.trimIndent())

        return canonical
    }

    fun calculateDayPrayerTimes(
        date: LocalDate,
        context: CanonicalPrayerContext,
        prefs: PrayerCalculationSettings
    ): DayPrayerTimes {
        return calculateCanonicalPrayerTimes(date, context, prefs).toDayPrayerTimes()
    }

    fun refreshPrayerState(now: LocalDateTime) {
        val today = todayData ?: return
        val tomorrow = tomorrowData ?: return

        val todayList = listOf(
            "Imsaku" to today.imsak,
            "Sabahu" to today.fajr,
            "Lindja e Diellit" to today.sunrise,
            "Dreka" to today.dhuhr,
            "Ikindia" to today.asr,
            "Akshami" to today.maghrib,
            "Jacia" to today.isha
        )

        val tomorrowList = listOf(
            "Imsaku" to tomorrow.imsak,
            "Sabahu" to tomorrow.fajr,
            "Lindja e Diellit" to tomorrow.sunrise,
            "Dreka" to tomorrow.dhuhr,
            "Ikindia" to tomorrow.asr,
            "Akshami" to tomorrow.maghrib,
            "Jacia" to tomorrow.isha
        )

        val nextPrayerInfo = nextPrayerCalculator.calculate(todayList, tomorrowList, now)

        if (nextPrayerInfo == null) {
            // No valid prayer time remains today (for example polar day/night).
            // Clear stale countdown/next-prayer state instead of retaining an old
            // time or fabricating midnight.
            countdownEngine.stop()
            _prayerState.value = _prayerState.value.copy(
                todayPrayers = todayList,
                currentPrayer = "",
                nextPrayer = "",
                nextPrayerTime = "",
                isPrayerTime = false,
                remainingHours = 0,
                remainingMinutes = 0,
                remainingSeconds = 0,
                progress = 0f,
                completedPrayers = 0,
                remainingPrayers = todayList.size,
                currentDateStr = today.date,
                isBeforeFajr = false,
                isAfterIsha = false
            )
            return
        }

        val completedPrayers = todayList.indexOfFirst { it.first == nextPrayerInfo.nextPrayerName }.takeIf { it != -1 } ?: todayList.size
        val remainingPrayers = todayList.size - completedPrayers

        _prayerState.value = _prayerState.value.copy(
            todayPrayers = todayList,
            currentPrayer = nextPrayerInfo.currentPrayerName,
            nextPrayer = nextPrayerInfo.nextPrayerName,
            nextPrayerTime = nextPrayerInfo.nextPrayerTimeStr,
            completedPrayers = completedPrayers,
            remainingPrayers = remainingPrayers,
            currentDateStr = today.date,
            isBeforeFajr = nextPrayerInfo.isBeforeFajr,
            isAfterIsha = nextPrayerInfo.isAfterIsha
        )

        countdownEngine.start(
            nextPrayerInfo.currentPrayerDateTime,
            nextPrayerInfo.nextPrayerDateTime,
            coroutineScope,
            zoneId = getEffectiveZoneId()
        )

        val midnight = now.toLocalDate().plusDays(1).atStartOfDay()
        val targetTime = if (midnight.isBefore(nextPrayerInfo.nextPrayerDateTime)) {
            midnight
        } else {
            nextPrayerInfo.nextPrayerDateTime
        }

        prayerScheduler.scheduleNextUpdate(
            targetTime,
            coroutineScope,
            onUpdateTriggered = {
                coroutineScope.launch {
                    val zoneId = getEffectiveZoneId()
                    if (targetTime == midnight) {
                        loadDataForDate(LocalDate.now(zoneId))
                        notificationEngine.scheduleAllNotifications()
                    }
                    refreshPrayerState(LocalDateTime.now(zoneId))
                }
            },
            zoneId = getEffectiveZoneId()
        )
    }

    /**
     * Finds the dataset metadata that belongs to the persisted manual country/city pair.
     * The canonical dataset index is used instead of the legacy filesystem scanner so a
     * dataset-based context always receives the complete, authoritative metadata record.
     */
    private fun findMatchingDatasetMetadata(settings: LocationSettings): CityMetadata? {
        if (settings.isLiveLocation) return null

        val cities = try {
            prayerRepository.getAvailableCities()
        } catch (e: Exception) {
            return null
        }

        val requestedCity = settings.city.trim()
        if (requestedCity.isEmpty()) return null

        val normalizedCity = CityAliasResolver.normalizeCity(requestedCity)
        val match = cities.firstOrNull {
            it.id.equals(requestedCity, ignoreCase = true) && countryMatches(it.countryCode, settings.country)
        } ?: cities.firstOrNull {
            countryMatches(it.countryCode, settings.country) &&
                CityAliasResolver.normalizeCity(it.id) == normalizedCity
        } ?: return null

        return try {
            prayerRepository.loadCityMetadata(match.id)
        } catch (e: Exception) {
            null
        }
    }

    private fun countryMatches(datasetCountryCode: String, requestedCountry: String): Boolean {
        if (datasetCountryCode.equals(requestedCountry.trim(), ignoreCase = true)) return true
        return CityAliasResolver.normalizeCountry(datasetCountryCode) ==
            CityAliasResolver.normalizeCountry(requestedCountry)
    }
}
