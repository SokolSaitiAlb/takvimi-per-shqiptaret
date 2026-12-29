package com.example.sensors

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.repository.LocationRepository
import com.example.data.repository.ReverseGeocoder
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

enum class LocationLoadingState {
    IDLE,
    CHECKING_PERMISSION,
    GETTING_GPS,
    REVERSE_GEOCODING,
    RESOLVING_DATASET,
    LOADING_PRAYER_DATA,
    COMPLETED,
    ERROR
}

class LocationProvider(
    private val context: Context,
    private val locationRepository: LocationRepository
) {
    private companion object {
        const val TAG = "LocationProvider"
    }

    private val fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)
    private val reverseGeocoder = ReverseGeocoder(context)

    /**
     * P3.6E — owned scope for the one-shot GPS/reverse-geocode work. Its owner is the
     * component that owns this provider (AppViewModel), which calls [close] in
     * `onCleared`. No unowned scopes are created per request.
     */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isRequesting = MutableStateFlow(false)
    val isRequesting: StateFlow<Boolean> = _isRequesting.asStateFlow()
    
    private val _loadingState = MutableStateFlow(LocationLoadingState.IDLE)
    val loadingState: StateFlow<LocationLoadingState> = _loadingState.asStateFlow()

    private val _locationError = MutableStateFlow<String?>(null)
    val locationError: StateFlow<String?> = _locationError.asStateFlow()

    private val _locationSuccess = MutableStateFlow(false)
    val locationSuccess: StateFlow<Boolean> = _locationSuccess.asStateFlow()

    /**
     * Returns the most recent cached Android location without reverse geocoding or
     * changing the user's prayer-location settings. Intended for latency-sensitive,
     * local proximity features.
     */
    @SuppressLint("MissingPermission")
    suspend fun getLastKnownLocation(): Location? {
        if (!checkLocationPermission()) return null
        return suspendCancellableCoroutine { continuation ->
            fusedLocationClient.lastLocation
                .addOnSuccessListener { location ->
                    if (continuation.isActive) continuation.resume(location)
                }
                .addOnFailureListener {
                    if (continuation.isActive) continuation.resume(null)
                }
        }
    }

    /**
     * Requests one balanced-power location fix. This returns raw coordinates only;
     * callers decide whether/how to persist or reverse geocode them.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentBalancedLocation(): Location? {
        if (!checkLocationPermission()) return null
        return suspendCancellableCoroutine { continuation ->
            val cancellationTokenSource = CancellationTokenSource()
            continuation.invokeOnCancellation { cancellationTokenSource.cancel() }
            fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                cancellationTokenSource.token
            ).addOnSuccessListener { location ->
                if (continuation.isActive) continuation.resume(location)
            }.addOnFailureListener {
                if (continuation.isActive) continuation.resume(null)
            }.addOnCanceledListener {
                if (continuation.isActive) continuation.resume(null)
            }
        }
    }

    fun checkLocationPermission(): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    @SuppressLint("MissingPermission")
    fun requestSingleLocationUpdate(onComplete: (latitude: Double, longitude: Double) -> Unit) {
        _loadingState.value = LocationLoadingState.CHECKING_PERMISSION
        if (!checkLocationPermission()) {
            _locationError.value = "Lejet e lokacionit nuk janë dhënë."
            _locationSuccess.value = false
            _isRequesting.value = false
            _loadingState.value = LocationLoadingState.ERROR
            return
        }

        _isRequesting.value = true
        _locationError.value = null
        _locationSuccess.value = false
        _loadingState.value = LocationLoadingState.GETTING_GPS

        val cancellationTokenSource = CancellationTokenSource()
        
        // Priority.PRIORITY_BALANCED_POWER_ACCURACY is usually sufficient and faster
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellationTokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    scope.launch {
                        persistLiveLocation(location.latitude, location.longitude, onComplete)
                    }
                } else {
                    // Fallback to last location if current is unavailable
                    fusedLocationClient.lastLocation.addOnSuccessListener { lastLocation ->
                        if (lastLocation != null) {
                            scope.launch {
                                persistLiveLocation(lastLocation.latitude, lastLocation.longitude, onComplete)
                            }
                        } else {
                            fail("Nuk mund të përcaktohet pozita. Provoni të aktivizoni GPS.")
                        }
                    }.addOnFailureListener { e ->
                        fail("Gabim gjatë leximit të pozitës: ${e.localizedMessage}")
                    }
                }
            }.addOnFailureListener { e ->
                fail("Gabim gjatë leximit të pozitës: ${e.localizedMessage}")
            }
    }

    /**
     * Resolves and persists one live fix. The snapshot is written only when the
     * geocoder returned a country and place and the coordinate resolver returned a
     * valid IANA zone; incomplete data produces an explicit recoverable error instead
     * of an AUTO snapshot that would be rejected on the next cold start.
     */
    private suspend fun persistLiveLocation(
        latitude: Double,
        longitude: Double,
        onComplete: (latitude: Double, longitude: Double) -> Unit
    ) {
        val errorMessage = try {
            _loadingState.value = LocationLoadingState.REVERSE_GEOCODING
            val resolved = reverseGeocoder.reverseGeocode(latitude, longitude)
            if (!resolved.isResolved) {
                context.getString(R.string.location_error_unresolved)
            } else {
                _loadingState.value = LocationLoadingState.RESOLVING_DATASET
                val resolvedTimezone = locationRepository
                    .resolveTimezoneFor(latitude, longitude)
                    ?.id

                if (resolvedTimezone == null) {
                    context.getString(R.string.location_error_timezone)
                } else {
                    _loadingState.value = LocationLoadingState.LOADING_PRAYER_DATA
                    val persisted = locationRepository.setAutoLocationSettings(
                        country = resolved.countryCode,
                        city = resolved.cityCode,
                        lat = latitude,
                        lng = longitude,
                        timezone = resolvedTimezone
                    )
                    if (!persisted) context.getString(R.string.location_error_unresolved) else null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Unable to persist the live location", e)
            context.getString(R.string.location_error_unresolved)
        }

        if (errorMessage != null) {
            fail(errorMessage)
            return
        }

        _isRequesting.value = false
        _locationSuccess.value = true
        _loadingState.value = LocationLoadingState.COMPLETED
        onComplete(latitude, longitude)
    }

    private fun fail(message: String) {
        _locationError.value = message
        _locationSuccess.value = false
        _isRequesting.value = false
        _loadingState.value = LocationLoadingState.ERROR
    }

    /**
     * Clears a recoverable location error, for example after the user chooses a manual
     * city instead of retrying GPS.
     */
    fun clearError() {
        _locationError.value = null
        if (_loadingState.value == LocationLoadingState.ERROR) {
            _loadingState.value = LocationLoadingState.IDLE
        }
    }

    fun cancelActiveRequest() {
        _isRequesting.value = false
        _loadingState.value = LocationLoadingState.IDLE
    }

    /**
     * Cancels all in-flight location work. Called by the owning ViewModel when it is
     * cleared; the shared [LocationRepository] is not touched.
     */
    fun close() {
        scope.cancel()
    }
}
