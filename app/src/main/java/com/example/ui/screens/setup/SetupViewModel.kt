package com.example.ui.screens.setup

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.datastore.OnboardingDataStore
import com.example.data.preferences.LocationPreferencesManager
import com.example.data.preferences.PrayerPreferencesManager
import com.example.data.preferences.defaultTimezoneFor
import com.example.data.repository.LocationService
import com.example.data.repository.ReverseGeocoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.TimeZone

class SetupViewModel(application: Application) : AndroidViewModel(application) {
    private val locationPreferencesManager = LocationPreferencesManager(application.applicationContext)
    private val prayerPreferencesManager = PrayerPreferencesManager(application.applicationContext)
    private val onboardingDataStore = OnboardingDataStore(application.applicationContext)
    private val locationService = LocationService(application.applicationContext)
    private val locationRepository = com.example.di.AppDependencies.locationRepository(application)

    private val _uiState = MutableStateFlow(SetupState())
    val uiState: StateFlow<SetupState> = _uiState.asStateFlow()

    fun setStep(step: Int) {
        _uiState.update { it.copy(currentStep = step.coerceIn(0, 10)) }
    }

    fun setAutoLocationEnabled(
        enabled: Boolean,
        locationName: String? = null,
        lat: Double? = null,
        lng: Double? = null,
        tz: String? = null,
        countryCode: String? = null
    ) {
        _uiState.update {
            it.copy(
                isAutoLocationEnabled = enabled,
                autoDetectedLocation = locationName ?: it.autoDetectedLocation,
                countryCode = countryCode?.lowercase() ?: it.countryCode,
                latitude = lat ?: it.latitude,
                longitude = lng ?: it.longitude,
                timezone = tz ?: it.timezone
            )
        }
    }

    fun fetchAutoLocation(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val loc = locationService.getCurrentLocation()
            // An unresolved geocode must not enable automatic location or advance the
            // flow: doing so later persisted AUTOMATIC with an empty country/city and
            // caused the cold-start failure. Stay on the location step so the user can
            // retry or choose a manual city.
            val cCode = loc?.countryCode?.trim()?.lowercase().orEmpty()
            val city = loc?.city?.trim().orEmpty()
            if (loc == null || cCode.isBlank() || city.isBlank() ||
                city == ReverseGeocoder.LIVE_POSITION_LABEL
            ) {
                Log.w("SetupViewModel", "Automatic location not resolved; keeping the location step open")
                return@launch
            }
            // The zone is resolved from the coordinates, not from the country code,
            // so a diaspora user is placed in the zone of the position they are in.
            // When the position cannot be resolved, the country default is used.
            // The bundled polygon lookup is small but non-trivial; keep it off the
            // main thread.
            val tz = withContext(Dispatchers.IO) {
                locationRepository.resolveTimezoneFor(loc.latitude, loc.longitude)?.id
            } ?: defaultTimezoneFor(cCode)
            _uiState.update {
                it.copy(
                    isAutoLocationEnabled = true,
                    autoDetectedLocation = city.replaceFirstChar { char -> char.uppercase() },
                    countryCode = cCode,
                    latitude = loc.latitude,
                    longitude = loc.longitude,
                    timezone = tz
                )
            }
            onSuccess()
        }
    }

    fun setCalculationMethod(method: String) {
        _uiState.update { it.copy(selectedCalculationMethod = method) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(notificationsEnabled = enabled) }
    }

    fun cyclePrayerSound(prayerName: String) {
        _uiState.update { state ->
            val currentMap = state.prayerNotifications.toMutableMap()
            val currentSetting = currentMap[prayerName] ?: PrayerNotificationSetting(prayerName)
            val nextSound = when (currentSetting.sound) {
                "Mute" -> "Adhan"
                "Adhan" -> "Beep"
                else -> "Mute"
            }
            currentMap[prayerName] = currentSetting.copy(sound = nextSound)
            state.copy(prayerNotifications = currentMap)
        }
    }

    fun completeSetup(onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            val state = _uiState.value
            val country = state.countryCode.trim().lowercase()
            val city = state.autoDetectedLocation.trim()
            val resolved = country.isNotBlank() && city.isNotBlank() &&
                city != ReverseGeocoder.LIVE_POSITION_LABEL &&
                state.latitude.isFinite() && state.longitude.isFinite()

            // Route every location write through the validated repository API. A direct
            // DataStore write here could persist an AUTOMATIC snapshot with unresolved
            // fields, which is rejected on the next cold start. When fields are
            // unresolved, keep the existing persisted location untouched; the recovery
            // surface remains available without clearing app data.
            if (resolved) {
                if (state.isAutoLocationEnabled) {
                    locationRepository.setAutoLocationSettings(
                        country = country,
                        city = city,
                        lat = state.latitude,
                        lng = state.longitude,
                        timezone = state.timezone
                    )
                } else {
                    locationRepository.setManualLocation(
                        country = country,
                        city = city,
                        lat = state.latitude,
                        lng = state.longitude,
                        timezone = state.timezone
                    )
                }
            } else {
                Log.w("SetupViewModel", "Skipping location write: automatic fields are unresolved")
            }
            prayerPreferencesManager.saveCalculationSettings(
                method = _uiState.value.selectedCalculationMethod,
                asr = _uiState.value.asrMadhab,
                highLat = _uiState.value.highLatitudeRule
            )
            locationPreferencesManager.completeFirstLaunch()
            onboardingDataStore.setFirstLaunchCompleted()
            onFinished()
        }
    }
}
