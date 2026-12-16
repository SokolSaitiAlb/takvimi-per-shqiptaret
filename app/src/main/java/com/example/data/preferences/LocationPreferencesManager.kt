package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Regional, non-coordinate location preferences. The legacy extension name is retained
 * for existing tests/callers, but now points only at the safe regional store.
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "location_preferences"
)

/** Precise coordinates are isolated in a permanently excluded DataStore file. */
internal val Context.locationCoordinatesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "location_coordinates"
)

/** Original mixed file: migration source only; it must remain excluded from backup forever. */
internal val Context.legacyLocationDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "location_settings"
)

private val locationLegacyMigrationMutex = Mutex()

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

        internal val REGIONAL_MIGRATION_COMPLETE = booleanPreferencesKey("regional_location_migration_complete")
        internal val COORDINATES_MIGRATION_COMPLETE = booleanPreferencesKey("coordinates_migration_complete")
    }

    val preferencesFlow: Flow<LocationSettings> = combine(
        context.dataStore.data,
        context.locationCoordinatesDataStore.data
    ) { preferences, coordinates ->
        val country = preferences[COUNTRY] ?: "xk"
        val tzDefault = defaultTimezoneFor(country)
        val persistedTimezone = preferences[TIMEZONE]?.takeIf { isValidTimezoneId(it) }
        LocationSettings(
            locationMode = preferences[LOCATION_MODE] ?: "MANUAL",
            country = country,
            city = preferences[CITY] ?: "prishtine",
            latitude = coordinates[LATITUDE] ?: 42.6629,
            longitude = coordinates[LONGITUDE] ?: 21.1655,
            timezone = persistedTimezone ?: tzDefault,
            isFirstLaunch = preferences[IS_FIRST_LAUNCH] ?: true,
            municipality = preferences[MUNICIPALITY],
            locality = preferences[LOCALITY],
            selectedProfileId = preferences[SELECTED_PROFILE_ID]
        )
    }.onStart {
        migrateLegacyLocationStores()
        migrateLegacySharedPreferencesCoordinates()
    }

    suspend fun saveLocationSettings(mode: String, country: String, city: String) {
        migrateLegacyLocationStores()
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
        migrateLegacyLocationStores()
        migrateLegacySharedPreferencesCoordinates()
        val previousPreferences = context.dataStore.data.first()
        val previousCoordinates = context.locationCoordinatesDataStore.data.first()
        val previousCountry = previousPreferences[COUNTRY]
        val previousLat = previousCoordinates[LATITUDE]
        val previousLng = previousCoordinates[LONGITUDE]
        val previousSource = previousPreferences[TIMEZONE_SOURCE]
        val isLiveWrite = mode.equals("AUTO", ignoreCase = true) ||
            mode.equals("AUTOMATIC", ignoreCase = true)

        // Coordinates are committed only to the private coordinate store.
        context.locationCoordinatesDataStore.edit { coordinates ->
            coordinates[LATITUDE] = lat
            coordinates[LONGITUDE] = lng
        }

        context.dataStore.edit { preferences ->
            preferences[LOCATION_MODE] = mode
            preferences[COUNTRY] = country
            preferences[CITY] = city

            if (timezone != null) {
                if (isValidTimezoneId(timezone)) {
                    val incomingSource = timezoneSource ?: previousSource ?: TimezoneSource.AUTO
                    val manualWins = previousSource == TimezoneSource.MANUAL &&
                        incomingSource == TimezoneSource.AUTO &&
                        !isLiveWrite
                    if (!manualWins) {
                        preferences[TIMEZONE] = timezone.trim()
                        preferences[TIMEZONE_SOURCE] = incomingSource
                    }
                }
            } else if (isLiveWrite) {
                val sameLocation = previousCountry == country &&
                    previousLat == lat &&
                    previousLng == lng
                if (previousSource != TimezoneSource.MANUAL && !sameLocation) {
                    preferences.remove(TIMEZONE)
                    preferences.remove(TIMEZONE_SOURCE)
                }
            }

            if (municipality != null) preferences[MUNICIPALITY] = municipality
            else preferences.remove(MUNICIPALITY)

            if (locality != null) preferences[LOCALITY] = locality
            else preferences.remove(LOCALITY)

            if (!selectedProfileId.isNullOrBlank()) preferences[SELECTED_PROFILE_ID] = selectedProfileId.trim()
            else preferences.remove(SELECTED_PROFILE_ID)

            preferences[IS_FIRST_LAUNCH] = false
        }
    }

    suspend fun saveGPSCoordinates(latitude: Double, longitude: Double) {
        migrateLegacyLocationStores()
        migrateLegacySharedPreferencesCoordinates()
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Invalid latitude" }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Invalid longitude" }
        context.locationCoordinatesDataStore.edit {
            it[LATITUDE] = latitude
            it[LONGITUDE] = longitude
        }
    }

    suspend fun getGPSCoordinates(): Pair<Double, Double>? {
        migrateLegacyLocationStores()
        migrateLegacySharedPreferencesCoordinates()
        val coordinates = context.locationCoordinatesDataStore.data.first()
        val latitude = coordinates[LATITUDE] ?: return null
        val longitude = coordinates[LONGITUDE] ?: return null
        if (!latitude.isFinite() || latitude !in -90.0..90.0 ||
            !longitude.isFinite() || longitude !in -180.0..180.0
        ) return null
        return latitude to longitude
    }

    /**
     * Migrate the old mixed DataStore in one coordinated operation. Two independent
     * DataStore DataMigration.cleanUp callbacks can race because they share one source
     * file; copy both regional and coordinate values first, verify both destinations,
     * then remove the legacy keys once. Destination values win on retries.
     */
    private suspend fun migrateLegacyLocationStores() = locationLegacyMigrationMutex.withLock {
        val legacy = context.legacyLocationDataStore.data.first()
        val regionalBefore = context.dataStore.data.first()
        val coordinatesBefore = context.locationCoordinatesDataStore.data.first()
        val regionalStringKeys = listOf(
            LOCATION_MODE, COUNTRY, CITY, TIMEZONE, MUNICIPALITY,
            LOCALITY, SELECTED_PROFILE_ID, TIMEZONE_SOURCE
        )
        val regionalBooleanKeys = listOf(IS_FIRST_LAUNCH)
        val hasLegacyRegional = regionalStringKeys.any(legacy::contains) ||
            regionalBooleanKeys.any(legacy::contains)        if (hasLegacyRegional) {
            context.dataStore.edit { destination ->
                regionalStringKeys.forEach { key ->
                    if (!destination.contains(key)) {
                        legacy[key]?.let { destination[key] = it }
                    }
                }
                regionalBooleanKeys.forEach { key ->
                    if (!destination.contains(key)) {
                        legacy[key]?.let { destination[key] = it }
                    }
                }
                destination[REGIONAL_MIGRATION_COMPLETE] = true
            }
        }        val regionalOk = !hasLegacyRegional ||
            (regionalStringKeys.all { key ->
                !legacy.contains(key) || regionalVerified[key] == legacy[key]
            } && regionalBooleanKeys.all { key ->
                !legacy.contains(key) || regionalVerified[key] == legacy[key]
            })
