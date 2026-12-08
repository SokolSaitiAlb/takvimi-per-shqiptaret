package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.data.models.QiblaConfig
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.LocationSettings
import com.example.data.preferences.TimezoneSource
import com.example.data.timezone.BundledTimezoneResolver
import com.example.data.timezone.TimezoneResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.io.IOException
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.*

data class CityLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String,
    val cityCode: String,
    /** IANA zone declared by the dataset, or `null` when the dataset does not declare one. */
    val timezone: String? = null
)

class LocationRepository(
    private val context: Context,
    private val preferencesManager: LocationPreferencesManager,
    private val datasetResolver: DatasetResolver,
    private val timezoneResolver: TimezoneResolver = BundledTimezoneResolver(context),
    /**
     * Owner of the settings collector. `null` means this instance does not collect
     * settings (tests and one-shot callers); callers must invoke [refreshSettings]
     * before reading [locationSettings]. The production instance receives the
     * application-owned scope from `AppDependencies`.
     */
    private val scope: CoroutineScope? = null,
    /**
     * Test-only injection point for the settings source. Production always uses
     * [preferencesManager]. It exists so the DataStore resilience tests can simulate
     * recoverable `IOException`s without replacing the real DataStore.
     */
    private val settingsFlowOverride: Flow<LocationSettings>? = null
) {
    private val prefs: SharedPreferences = context.getSharedPreferences("location_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val TAG = "LocationRepository"
        private const val INITIALIZATION_TIMEOUT_MS = 10_000L
        private const val MAX_RETRY_DELAY_MS = 30_000L

        /** Test instrumentation: persistent settings collectors alive right now. */
        internal val activeSettingsCollectors = AtomicInteger(0)

        /** Test instrumentation: collectors launched over the process lifetime. */
        internal val settingsCollectorStarts = AtomicInteger(0)

        // We will fetch these from qibla.json dynamically, but keep as fallback just in case
        private var dynamicKaabaLat = 21.422487
        private var dynamicKaabaLng = 39.826206
    }

    private val _currentLocationName = MutableStateFlow("")
    val currentLocationName: StateFlow<String> = _currentLocationName.asStateFlow()

    private val _locationSettings = MutableStateFlow(LocationSettings("MANUAL", "xk", "prishtine"))
    val locationSettings: StateFlow<LocationSettings> = _locationSettings.asStateFlow()

    /** Explicit initialization state. Never represents placeholder/invalid data as Ready. */
    private val _initializationState = MutableStateFlow<LocationInitializationState>(LocationInitializationState.Loading)
    val initializationState: StateFlow<LocationInitializationState> = _initializationState.asStateFlow()

    val isReady: Boolean
        get() = _initializationState.value is LocationInitializationState.Ready

    /**
     * Authoritative readiness gate. Throws if the repository is not Ready.
     * "awaitInitialized()" completing does NOT imply Ready.
     */
    fun requireReady() {
        check(isReady) { "Location repository is not Ready: ${_initializationState.value}" }
    }

    val currentSnapshot: LocationSnapshot?
        get() = (_initializationState.value as? LocationInitializationState.Ready)?.snapshot

    /** Completes after the first successful settings application. */
    private val initialized = CompletableDeferred<Unit>()

    /**
     * Dataset match for the settings currently exposed by [locationSettings]. It is
     * computed off the main thread by the settings collector and cached so the
     * synchronous query helpers never need `runBlocking`.
     */
    @Volatile
    private var cachedDatasetMatch: DatasetMatch? = null

    @Volatile
    private var cachedDatasetMatchSettings: LocationSettings? = null

    private val settingsFlow: Flow<LocationSettings>
        get() = settingsFlowOverride ?: preferencesManager.preferencesFlow

    init {
        val owner = scope
        if (owner != null) {
            owner.launch {
                activeSettingsCollectors.incrementAndGet()
                settingsCollectorStarts.incrementAndGet()
                try {
                    settingsFlow
                        .distinctUntilChanged()
                        .retryWhen { cause, attempt ->
                            if (cause is CancellationException) throw cause
                            if (cause is IOException) {
                                Log.w(TAG, "Location settings read failed; retrying", cause)
                                delay(retryDelayMillis(attempt))
                                true
                            } else {
                                Log.e(TAG, "Location settings flow failed", cause)
                                false
                            }
                        }
                        .catch { cause ->
                            if (cause is CancellationException) throw cause
                            Log.e(TAG, "Location settings collector stopped", cause)
                        }
                        .collect { settings -> applySettings(settings) }
                } finally {
                    activeSettingsCollectors.decrementAndGet()
                }
            }
            // Repository-owned 10-second initialization watchdog. Belongs to the single
            // authoritative repository flow; produces an explicit Unavailable state on
            // timeout. Late recovery remains possible: applySettings can still transition
            // Unavailable -> Ready when a valid snapshot arrives.
            owner.launch {
                delay(INITIALIZATION_TIMEOUT_MS)
                if (_initializationState.value is LocationInitializationState.Loading) {
                    Log.w(TAG, "Location initialization timed out after $INITIALIZATION_TIMEOUT_MS ms")
                    _initializationState.value = LocationInitializationState.Unavailable(UnavailableReason.TIMEOUT)
                    if (!initialized.isCompleted) initialized.complete(Unit)
                }
            }
        } else {
            // No collector owner (one-shot callers). State stays Loading until
            // refreshSettings() is invoked by the caller.
            _initializationState.value = LocationInitializationState.Loading
        }
    }

    private fun retryDelayMillis(attempt: Long): Long {
        val exponent = attempt.coerceIn(0L, 5L).toInt()
        return (1_000L shl exponent).coerceAtMost(MAX_RETRY_DELAY_MS)
    }

    /**
     * Applies one settings snapshot. Settings are published before the dataset lookup
     * so consumers see a location transition immediately; the name/path cache follows
     * on the same coroutine.
     */
    private suspend fun applySettings(settings: LocationSettings) {
        // A manual refresh may race the collector. Re-applying the same settings must
        // not resolve the dataset a second time.
        if (settings == cachedDatasetMatchSettings && cachedDatasetMatch != null) {
            _locationSettings.value = settings
            publishInitializationState(settings, cachedDatasetMatch, _currentLocationName.value)
            if (!initialized.isCompleted) initialized.complete(Unit)
            return
        }

        // A valid snapshot may be retained, but it must never be mixed with invalid
        // settings. If an invalid update arrives while Ready, keep both the published
        // settings and the snapshot on the last validated location. A cold start after
        // such a write still resolves to Unavailable(INVALID_DATA) and the recovery UI.
        if (_initializationState.value is LocationInitializationState.Ready &&
            !LocationSnapshot.validate(settings, "")
        ) {
            Log.w(TAG, "Ignoring invalid location settings update; retaining the last Ready snapshot")
            if (!initialized.isCompleted) initialized.complete(Unit)
            return
        }

        _locationSettings.value = settings

        val match = try {
            datasetResolver.resolveDatasetMatch(settings.country, settings.city)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unable to resolve the dataset for the active location", e)
            null
        }

        cachedDatasetMatch = match
        cachedDatasetMatchSettings = settings
        val name = resolveLocationName(settings, match)
        _currentLocationName.value = name
        publishInitializationState(settings, match, name)
        if (!initialized.isCompleted) initialized.complete(Unit)
    }

    /**
     * Validates the resolved snapshot and emits the corresponding initialization
     * state. A valid snapshot transitions to Ready (including late recovery from
     * Unavailable). An invalid snapshot never replaces an existing Ready snapshot.
     */
    private fun publishInitializationState(
        settings: LocationSettings,
        match: DatasetMatch?,
        locationName: String
    ) {
        val valid = LocationSnapshot.validate(settings, locationName)
        if (valid) {
            val snapshot = LocationSnapshot(settings, match, locationName)
            // Late recovery / normal update: a valid snapshot replaces Loading or
            // Unavailable. An existing Ready snapshot is also refreshed with the new
            // validated data (location changes must propagate).
            _initializationState.value = LocationInitializationState.Ready(snapshot)
        } else {
            // Never replace a valid snapshot with invalid data.
            if (_initializationState.value !is LocationInitializationState.Ready) {
                _initializationState.value = LocationInitializationState.Unavailable(UnavailableReason.INVALID_DATA)
            }
        }
    }

    private fun resolveLocationName(settings: LocationSettings, match: DatasetMatch?): String {
        if (settings.isLiveLocation) return "Pozita Live (GPS)"
        return if (match == null || match.isFallback) {
            // A fallback dataset is not the user's city. Show the place name the user
            // actually selected instead of the fallback city's title.
            settings.locality?.takeIf { it.isNotBlank() }
                ?: settings.city.takeIf { it.isNotBlank() }
                ?: match?.dataset?.title
                ?: ""
        } else {
            match.dataset.title
        }
    }

    suspend fun refreshSettings() {
        applySettings(settingsFlow.first())
    }

    /**
     * Suspends until the shared collector has applied the persisted settings once.
     *
     * A repository without a collector (tests / one-shot callers) performs an explicit
     * [refreshSettings] instead. The timeout prevents a broken DataStore from blocking
     * callers forever; the repository keeps retrying in the background.
     */
    suspend fun awaitInitialized() {
        if (_initializationState.value !is LocationInitializationState.Loading) {
            if (!initialized.isCompleted) initialized.complete(Unit)
            return
        }
        if (scope == null) {
            try { refreshSettings() } catch (e: Exception) { Log.e(TAG, "refreshSettings failed", e) }
            if (!initialized.isCompleted) initialized.complete(Unit)
            return
        }
        val completed = withTimeoutOrNull(INITIALIZATION_TIMEOUT_MS) {
            _initializationState.first { it !is LocationInitializationState.Loading }
        }
        if (completed == null) {
            Log.w(TAG, "Location settings did not initialize within $INITIALIZATION_TIMEOUT_MS ms")
            if (_initializationState.value is LocationInitializationState.Loading) {
                _initializationState.value = LocationInitializationState.Unavailable(UnavailableReason.TIMEOUT)
            }
        }
        if (!initialized.isCompleted) initialized.complete(Unit)
    }

    /** Test instrumentation: whether the first settings snapshot has been applied. */
    internal val isInitializedForTests: Boolean
        get() = initialized.isCompleted

    fun isAutoGPSEnabled(): Boolean {
        return _locationSettings.value.isLiveLocation
    }

    suspend fun getAvailableCities(): List<CityLocation> {
        val datasets = datasetResolver.datasetScanner.scanDatasets()
        return datasets
            // The diaspora entry is a marker, not a selectable city. It carries no real
            // coordinates and must never be offered as a manual location.
            .filterNot { it.isFallback }
            .map {
                CityLocation(
                    name = it.title,
                    latitude = it.latitude,
                    longitude = it.longitude,
                    countryCode = it.countryCode,
                    cityCode = it.cityCode,
                    timezone = it.timezone
                )
            }
    }

    /**
     * Changes the location mode. Enabling AUTO is refused when the currently published
     * settings cannot form a valid snapshot: a mode flip alone is not a GPS fix and must
     * never turn an unresolved (possibly legacy) location into a Ready AUTO snapshot.
     * The actual live fix is written by [setAutoLocationSettings], which validates every
     * resolved field and the coordinate-derived timezone.
     */
    suspend fun setUseGPS(enabled: Boolean): Boolean {
        if (enabled) {
            val current = _locationSettings.value
            if (!isReady || !current.isLiveLocation || !LocationSnapshot.validate(current, "")) {
                Log.w(TAG, "Refusing to enable AUTO without a validated live snapshot: $current")
                return false
            }
        }
        val mode = if (enabled) "AUTO" else "MANUAL"
        val current = _locationSettings.value
        // Preserve the resolved timezone on a mode change. A null-timezone live write
        // would strip TIMEZONE (the Phase 3.19 defect), so the current zone is carried
        // through explicitly instead of being dropped and re-defaulted.
        preferencesManager.saveLocationSettings(
            mode, current.country, current.city, current.latitude, current.longitude,
            timezone = current.timezone
        )
        refreshSettings()
        return true
    }

    suspend fun setAutoLocation(): Boolean = setUseGPS(true)

    /**
     * Stores a live location together with the timezone that was resolved from its
     * coordinates.
     *
     * The timezone is resolved from the coordinates themselves, never from the country
     * code alone, so a diaspora user receives the zone of the position they are in. The
     * resolved zone is stored together with the coordinates that produced it, so the
     * two can never describe different places.
     *
     * A timezone the user selected manually keeps its precedence and is not replaced
     * by an automatic update.
     */
    suspend fun setAutoLocationSettings(
        country: String,
        city: String,
        lat: Double,
        lng: Double,
        timezone: String? = null,
        municipality: String? = null,
        locality: String? = null
    ): Boolean {
        // A live coordinate fix without a resolved country/place must never overwrite a
        // valid snapshot (or the persisted manual selection) with an auto snapshot that
        // LocationSnapshot.validate() will reject on the next cold start.
        if (country.isBlank() || city.isBlank() ||
            city == ReverseGeocoder.LIVE_POSITION_LABEL ||
            !lat.isFinite() || lat !in -90.0..90.0 ||
            !lng.isFinite() || lng !in -180.0..180.0
        ) {
            Log.w(
                TAG,
                "Rejecting live location with unresolved fields: " +
                    "country='$country', city='$city', lat=$lat, lng=$lng"
            )
            return false
        }

        preferencesManager.saveLocationSettings(
            mode = "AUTO",
            country = country,
            city = city,
            lat = lat,
            lng = lng,
            timezone = timezone,
            timezoneSource = if (timezone != null) TimezoneSource.AUTO else null,
            municipality = municipality,
            locality = locality,
            selectedProfileId = null
        )
        refreshSettings()
        return true
    }

    /**
     * Resolves the IANA zone that applies at a coordinate pair using the bundled
     * offline boundary data. Returns `null` when the position cannot be resolved, so
     * the caller can keep the existing canonical fallback instead of guessing.
     */
    fun resolveTimezoneFor(lat: Double, lng: Double): ZoneId? =
        timezoneResolver.resolve(lat, lng)

    suspend fun setManualLocation(
        country: String,
        city: String,
        lat: Double,
        lng: Double,
        timezone: String? = null,
        municipality: String? = null,
        locality: String? = null,
        selectedProfileId: String? = null
    ) {
        preferencesManager.saveLocationSettings(
            mode = "MANUAL",
            country = country,
            city = city,
            lat = lat,
            lng = lng,
            timezone = timezone,
            timezoneSource = if (timezone != null) TimezoneSource.MANUAL else null,
            municipality = municipality,
            locality = locality,
            selectedProfileId = selectedProfileId
        )
        refreshSettings()
    }

    suspend fun completeFirstLaunch() {
        preferencesManager.completeFirstLaunch()
        refreshSettings()
    }

    suspend fun getSelectedCity(): CityLocation {
        awaitInitialized()
        val settings = _locationSettings.value
        if (settings.isLiveLocation) {
            // Live mode always describes the actual GPS position. A fallback dataset's
            // coordinates must never stand in for the user's real location.
            return CityLocation(
                name = "Pozita Live (GPS)",
                latitude = settings.latitude,
                longitude = settings.longitude,
                countryCode = settings.country,
                cityCode = settings.city,
                timezone = settings.timezone
            )
        }
        val match = cachedDatasetMatch?.takeIf { cachedDatasetMatchSettings == settings }
        if (match == null || match.isFallback) {
            // A fallback dataset is not the user's city. Describe the position that was
            // actually persisted instead of the fallback city's title and coordinates.
            return CityLocation(
                name = settings.locality?.takeIf { it.isNotBlank() }
                    ?: settings.city.takeIf { it.isNotBlank() }
                    ?: match?.dataset?.title
                    ?: "",
                latitude = settings.latitude,
                longitude = settings.longitude,
                countryCode = settings.country,
                cityCode = settings.city,
                timezone = settings.timezone
            )
        }
        return CityLocation(
            name = match.dataset.title,
            latitude = match.dataset.latitude,
            longitude = match.dataset.longitude,
            countryCode = match.dataset.countryCode,
            cityCode = match.dataset.cityCode,
            timezone = match.dataset.timezone
        )
    }

    suspend fun selectManualCity(countryCode: String, cityCode: String) {
        awaitInitialized()
        val match = datasetResolver.resolveDatasetMatch(countryCode, cityCode)
        if (match.isFallback) {
            // Unknown city: keep the persisted coordinates (never invent a position) and
            // record only the requested names. The caller must supply real coordinates
            // through setManualLocation for a city that is not bundled.
            val current = _locationSettings.value
            preferencesManager.saveLocationSettings(
                "MANUAL",
                countryCode,
                cityCode,
                current.latitude,
                current.longitude
            )
            refreshSettings()
            return
        }

        val dsInfo = match.dataset
        preferencesManager.saveLocationSettings(
            mode = "MANUAL",
            country = countryCode,
            city = cityCode,
            lat = dsInfo.latitude,
            lng = dsInfo.longitude,
            timezone = dsInfo.timezone,
            timezoneSource = TimezoneSource.MANUAL
        )
        refreshSettings()

        prefs.edit().putString("selected_region_name", dsInfo.title).apply()
    }

    fun saveGPSLocation(latitude: Double, longitude: Double) {
        prefs.edit()
            .putFloat("gps_lat", latitude.toFloat())
            .putFloat("gps_lng", longitude.toFloat())
            .apply()
    }

    fun getGPSLocation(): Pair<Double, Double>? {
        if (!prefs.contains("gps_lat") || !prefs.contains("gps_lng")) return null
        return Pair(
            prefs.getFloat("gps_lat", 0f).toDouble(),
            prefs.getFloat("gps_lng", 0f).toDouble()
        )
    }

    fun resolveCurrentDatasetPath(): String {
        val settings = _locationSettings.value
        val match = cachedDatasetMatch?.takeIf { cachedDatasetMatchSettings == settings }
            ?: return ""
        return if (match.dataset.path == "DIASPORA") "DIASPORA" else match.dataset.path
    }

    suspend fun getDatasetPath(country: String, city: String): String {
        val dataset = datasetResolver.resolveDataset(country, city)
        return if (dataset.path == "DIASPORA") "DIASPORA" else dataset.path
    }

    suspend fun getActiveQiblaConfig(): QiblaConfig {
        awaitInitialized()
        val settings = _locationSettings.value
        val path = resolveCurrentDatasetPath()
        val city = getSelectedCity()
        
        // 1. First parse qibla.json to get Kaaba coordinates and see if it has location data
        var qiblaJson: JSONObject? = null
        try {
            val qiblaStr = if (path.isNotEmpty() && path != "DIASPORA") {
                val manifestStr = context.assets.open("${path}manifest.json").bufferedReader().use { it.readText() }
                val manifest = org.json.JSONObject(manifestStr)
                val qiblaFile = manifest.optString("qibla", "qibla.json")
                context.assets.open("$path$qiblaFile").bufferedReader().use { it.readText() }
            } else {
                context.assets.open("Qibla.json").bufferedReader().use { it.readText() }
            }
            qiblaJson = org.json.JSONObject(qiblaStr)
            
            val kaabaObj = qiblaJson.optJSONObject("kaaba")
            if (kaabaObj != null) {
                dynamicKaabaLat = kaabaObj.optDouble("latitude", 21.422487)
                dynamicKaabaLng = kaabaObj.optDouble("longitude", 39.826206)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // 2. Resolve final coordinates and bearing
        if (isAutoGPSEnabled()) {
            val lat = settings.latitude
            val lng = settings.longitude
            val degrees = calculateQiblaBearing(lat, lng)
            return QiblaConfig(
                latitude = lat,
                longitude = lng,
                name = "Pozita Live (GPS)",
                degreesFromNorth = degrees
            )
        }
        
        if (qiblaJson != null && qiblaJson.has("location")) {
            try {
                val locObj = qiblaJson.getJSONObject("location")
                val coords = locObj.getJSONObject("coordinates")
                val qiblaInfo = locObj.getJSONObject("qibla")
                return QiblaConfig(
                    latitude = coords.getDouble("latitude"),
                    longitude = coords.getDouble("longitude"),
                    name = city.name,
                    degreesFromNorth = qiblaInfo.getDouble("fromTrueNorth")
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // Fallback to calculation
        val degrees = calculateQiblaBearing(city.latitude, city.longitude)
        return QiblaConfig(
            latitude = city.latitude,
            longitude = city.longitude,
            name = city.name,
            degreesFromNorth = degrees
        )
    }

    fun calculateQiblaBearing(lat: Double, lng: Double): Double {
        val lat1Rad = Math.toRadians(lat)
        val lng1Rad = Math.toRadians(lng)
        val lat2Rad = Math.toRadians(dynamicKaabaLat)
        val lng2Rad = Math.toRadians(dynamicKaabaLng)
        val dLon = lng2Rad - lng1Rad
        val y = sin(dLon) * cos(lat2Rad)
        val x = cos(lat1Rad) * sin(lat2Rad) - sin(lat1Rad) * cos(lat2Rad) * cos(dLon)
        var bearing = Math.toDegrees(atan2(y, x))
        bearing = (bearing + 360) % 360
        return bearing
    }
}
