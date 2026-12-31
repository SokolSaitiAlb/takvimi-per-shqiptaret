package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.cache.NearestMosqueCache
import com.example.data.cache.NearestMosqueSnapshot
import com.example.data.repositories.MosqueRepositoryImpl
import com.example.sensors.LocationProvider
import com.example.util.GeoDistance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AkshamiQuickUiState(
    val nearestMosque: NearestMosqueSnapshot? = null,
    val isRefreshingLocation: Boolean = false,
    val locationMessage: String? = null,
    val errorMessage: String? = null
)

class AkshamiQuickViewModel(application: Application) : AndroidViewModel(application) {
    private val cache = NearestMosqueCache(application)
    private val mosqueRepository = MosqueRepositoryImpl(application)

    private val _uiState = MutableStateFlow(AkshamiQuickUiState())
    val uiState: StateFlow<AkshamiQuickUiState> = _uiState.asStateFlow()

    @Volatile
    private var locationProvider: LocationProvider? = null
    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            cache.snapshot.collect { snapshot ->
                _uiState.value = _uiState.value.copy(nearestMosque = snapshot)
            }
        }
    }

    fun attachLocationProvider(provider: LocationProvider) {
        locationProvider = provider
    }

    /**
     * Called only after the sheet has been made visible. Cached UI state is already
     * collected independently; location and Room work run asynchronously.
     */
    fun refreshNearestMosque() {
        // Cancel any in-flight refresh instead of silently dropping the request,
        // so a hung previous refresh cannot block retries.
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isRefreshingLocation = true,
                errorMessage = null
            )
            try {
                val provider = locationProvider
                if (provider == null) {
                    _uiState.value = _uiState.value.copy(
                        isRefreshingLocation = false,
                        locationMessage = "Lokacioni i ruajtur po përdoret."
                    )
                    return@launch
                }

                val now = System.currentTimeMillis()
                val lastKnown = provider.getLastKnownLocation()
                val lastIsUsable = lastKnown != null &&
                    GeoDistance.isValidCoordinate(lastKnown.latitude, lastKnown.longitude) &&
                    lastKnown.time > 0L &&
                    now >= lastKnown.time &&
                    now - lastKnown.time <= MAX_CACHED_LOCATION_AGE_MS &&
                    (!lastKnown.hasAccuracy() || lastKnown.accuracy <= MAX_ACCEPTABLE_ACCURACY_METERS)

                val selectedLocation = if (lastIsUsable) {
                    lastKnown
                } else {
                    // Bound the balanced fix so a hung GPS request cannot block
                    // the refresh job indefinitely.
                    kotlinx.coroutines.withTimeoutOrNull(BALANCED_LOCATION_TIMEOUT_MS) {
                        provider.getCurrentBalancedLocation()
                    } ?: lastKnown
                }

                if (selectedLocation == null ||
                    !GeoDistance.isValidCoordinate(selectedLocation.latitude, selectedLocation.longitude)
                ) {
                    _uiState.value = _uiState.value.copy(
                        isRefreshingLocation = false,
                        locationMessage = "GPS nuk është i disponueshëm; po ruhet rezultati i fundit."
                    )
                    return@launch
                }

                val places = withContext(Dispatchers.IO) {
                    mosqueRepository.getMosquesWithProximity(
                        userLat = selectedLocation.latitude,
                        userLng = selectedLocation.longitude,
                        radiusMeters = Int.MAX_VALUE,
                        categoryFilter = "MOSQUE",
                        selectedCity = "ALL"
                    )
                }
                val nearest = places.firstOrNull()
                if (nearest == null) {
                    _uiState.value = _uiState.value.copy(
                        isRefreshingLocation = false,
                        locationMessage = "Nuk u gjet xhami në dataset-in lokal."
                    )
                    return@launch
                }

                val locationTimestamp = selectedLocation.time.takeIf { it > 0L } ?: now
                val snapshot = NearestMosqueSnapshot(
                    mosqueId = nearest.id,
                    mosqueName = nearest.name,
                    mosqueLatitude = nearest.latitude,
                    mosqueLongitude = nearest.longitude,
                    userLatitude = selectedLocation.latitude,
                    userLongitude = selectedLocation.longitude,
                    distanceMeters = nearest.distanceMeters,
                    locationAccuracyMeters = if (selectedLocation.hasAccuracy()) selectedLocation.accuracy else null,
                    locationTimestampMillis = locationTimestamp,
                    calculatedAtMillis = now
                )
                cache.save(snapshot)

                val isFreshFix = selectedLocation !== lastKnown
                _uiState.value = _uiState.value.copy(
                    isRefreshingLocation = false,
                    locationMessage = if (isFreshFix) "Lokacioni u rifreskua." else "Distanca bazohet në lokacionin e ruajtur."
                )
            } catch (error: SecurityException) {
                _uiState.value = _uiState.value.copy(
                    isRefreshingLocation = false,
                    locationMessage = "Leja e lokacionit nuk është dhënë."
                )
            } catch (error: Exception) {
                _uiState.value = _uiState.value.copy(
                    isRefreshingLocation = false,
                    errorMessage = error.localizedMessage ?: "Përditësimi i xhamisë dështoi."
                )
            }
        }
    }

    companion object {
        private const val MAX_CACHED_LOCATION_AGE_MS = 30 * 60 * 1000L
        private const val MAX_ACCEPTABLE_ACCURACY_METERS = 200f
        private const val BALANCED_LOCATION_TIMEOUT_MS = 10_000L
    }
}
