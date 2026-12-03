package com.example.data.repository

import com.example.data.preferences.LocationSettings
import com.example.data.preferences.isValidTimezoneId

sealed interface LocationInitializationState {
    data object Loading : LocationInitializationState
    data class Ready(val snapshot: LocationSnapshot) : LocationInitializationState
    data class Unavailable(val reason: UnavailableReason) : LocationInitializationState
}

enum class UnavailableReason {
    TIMEOUT,
    INVALID_DATA,
    NO_COLLECTOR
}

data class LocationSnapshot(
    val settings: LocationSettings,
    val datasetMatch: DatasetMatch?,
    val locationName: String
) {
    val isValid: Boolean get() = validateLocationSnapshot(this)

    companion object {
        fun validate(settings: LocationSettings, locationName: String): Boolean {
            if (settings.country.isBlank()) return false
            if (settings.city.isBlank()) return false
            // A live-position placeholder is not a resolved city. Persisting it would
            // make an unidentified place look like a valid automatic location.
            if (settings.city == ReverseGeocoder.LIVE_POSITION_LABEL) return false
            if (!settings.latitude.isFinite() || settings.latitude !in -90.0..90.0) return false
            if (!settings.longitude.isFinite() || settings.longitude !in -180.0..180.0) return false
            if (!isValidTimezoneId(settings.timezone)) return false
            return true
        }
    }
}

fun validateLocationSnapshot(snapshot: LocationSnapshot): Boolean =
    LocationSnapshot.validate(snapshot.settings, snapshot.locationName)