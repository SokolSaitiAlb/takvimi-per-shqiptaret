package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.ZoneId

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "location_settings")

class LocationPreferencesManager(private val context: Context) {
    companion object {
        val LOCATION_MODE = stringPreferencesKey("locationMode")
        val COUNTRY = stringPreferencesKey("country")
        val CITY = stringPreferencesKey("city")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE = stringPreferencesKey("timezone")
        val IS_FIRST_LAUNCH = booleanPreferencesKey("isFirstLaunch")
        val MUNICIPALITY = stringPreferencesKey("municipality")
        val LOCALITY = stringPreferencesKey("locality")
        val SELECTED_PROFILE_ID = stringPreferencesKey("selectedProfileId")
        val TIMEZONE_SOURCE = stringPreferencesKey("timezoneSource")
    }

    val preferencesFlow: Flow<LocationSettings> = context.dataStore.data.map { preferences ->
        val country = preferences[COUNTRY] ?: "xk"
        val tzDefault = defaultTimezoneFor(country)
        // An invalid persisted identifier must never survive into the canonical context.
        val persistedTimezone = preferences[TIMEZONE]?.takeIf { isValidTimezoneId(it) }
        LocationSettings(
            locationMode = preferences[LOCATION_MODE] ?: "MANUAL",
            country = country,
            city = preferences[CITY] ?: "prishtine",
            latitude = preferences[LATITUDE] ?: 42.6629,
            longitude = preferences[LONGITUDE] ?: 21.1655,
            timezone = persistedTimezone ?: tzDefault,
            isFirstLaunch = preferences[IS_FIRST_LAUNCH] ?: true,
            municipality = preferences[MUNICIPALITY],
            locality = preferences[LOCALITY],
            selectedProfileId = preferences[SELECTED_PROFILE_ID]
        )
    }

    suspend fun saveLocationSettings(mode: String, country: String, city: String) {
        context.dataStore.edit { preferences ->
            preferences[LOCATION_MODE] = mode
            preferences[COUNTRY] = country
            preferences[CITY] = city
        }
    }

    suspend fun saveLocationSettings(
        mode: String,
        country: String,
        city: String,
        lat: Double,
        lng: Double,
        timezone: String? = null,
        timezoneSource: String? = null,
        municipality: String? = null,
        locality: String? = null,
        selectedProfileId: String? = null
    ) {
        context.dataStore.edit { preferences ->
            // Capture the previously persisted location BEFORE overwriting, so the
            // provenance decision below compares against the location the last zone was
            // resolved for rather than against the incoming (always-matching) values.
            val previousCountry = preferences[COUNTRY]
            val previousLat = preferences[LATITUDE]
            val previousLng = preferences[LONGITUDE]
            val previousSource = preferences[TIMEZONE_SOURCE]

            preferences[LOCATION_MODE] = mode
            preferences[COUNTRY] = country
            preferences[CITY] = city
            preferences[LATITUDE] = lat
            preferences[LONGITUDE] = lng
            val isLiveWrite = mode.equals("AUTO", ignoreCase = true) ||
                mode.equals("AUTOMATIC", ignoreCase = true)
            if (timezone != null) {
                // Only a valid IANA identifier may be persisted. An invalid value must
                // never overwrite a previously valid, manually selected timezone.
                if (isValidTimezoneId(timezone)) {
                    val currentSource = previousSource
                    val incomingSource = timezoneSource ?: currentSource ?: TimezoneSource.AUTO
                    // A manually selected timezone keeps its precedence over non-live
                    // writes. Enabling live location explicitly hands timezone control
                    // back to the coordinate resolver, so a real GPS fix may replace it.
                    val manualWins = currentSource == TimezoneSource.MANUAL &&
                        incomingSource == TimezoneSource.AUTO &&
                        !isLiveWrite
                    if (!manualWins) {
                        preferences[TIMEZONE] = timezone.trim()
                        preferences[TIMEZONE_SOURCE] = incomingSource
                    }
                }
            } else if (isLiveWrite) {
                // GPS timezone provenance: a live write without a resolved timezone must
                // not retain a stale timezone that was resolved for DIFFERENT coordinates
                // (that would describe a different place). When the coordinates and country
                // are unchanged, however, a failed resolution keeps the last valid resolved
                // zone and its provenance instead of dropping to a country guess. A manually
                // selected timezone keeps its precedence (see manualWins above).
                val sameLocation = previousCountry == country &&
                    previousLat == lat &&
                    previousLng == lng
                if (previousSource != TimezoneSource.MANUAL && !sameLocation) {
                    preferences.remove(TIMEZONE)
                    preferences.remove(TIMEZONE_SOURCE)
                }
            }
            if (municipality != null) {
                preferences[MUNICIPALITY] = municipality
            } else {
                preferences.remove(MUNICIPALITY)
            }
            if (locality != null) {
                preferences[LOCALITY] = locality
            } else {
                preferences.remove(LOCALITY)
            }
            if (!selectedProfileId.isNullOrBlank()) {
                preferences[SELECTED_PROFILE_ID] = selectedProfileId.trim()
            } else {
                // A full location write without a profile must not retain a stale profile
                // from a previously selected city.
                preferences.remove(SELECTED_PROFILE_ID)
            }
            preferences[IS_FIRST_LAUNCH] = false
        }
    }

    suspend fun completeFirstLaunch() {
        context.dataStore.edit { preferences ->
            preferences[IS_FIRST_LAUNCH] = false
        }
    }
}

data class LocationSettings(
    val locationMode: String,
    val country: String,
    val city: String,
    val latitude: Double = 42.6629,
    val longitude: Double = 21.1655,
    val timezone: String = "Europe/Belgrade",
    val isFirstLaunch: Boolean = true,
    val municipality: String? = null,
    val locality: String? = null,
    val selectedProfileId: String? = null
) {
    /**
     * Existing persisted modes use both "AUTO" and "AUTOMATIC". Both mean live location.
     */
    val isLiveLocation: Boolean
        get() = locationMode.equals("AUTO", ignoreCase = true) ||
            locationMode.equals("AUTOMATIC", ignoreCase = true)
}
