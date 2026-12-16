package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Regional preferences only. The extension name is retained for existing callers;
 * precise coordinates are stored separately and excluded from all backup transports.
 */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "location_preferences")

/** Precise coordinates are isolated in a permanently excluded DataStore file. */
internal val Context.locationCoordinatesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "location_coordinates"
)

/** Original mixed file: migration source only; it remains excluded from backup forever. */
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

        internal val REGIONAL_MIGRATION_COMPLETE =
            booleanPreferencesKey("regional_location_migration_complete")
        internal val COORDINATES_MIGRATION_COMPLETE =
            booleanPreferencesKey("coordinates_migration_complete")
    }

    val preferencesFlow: Flow<LocationSettings> = combine(
        context.dataStore.data,
        context.locationCoordinatesDataStore.data
    ) { preferences, coordinates ->
        val country = preferences[COUNTRY] ?: "xk"
        val persistedTimezone = preferences[TIMEZONE]?.takeIf { isValidTimezoneId(it) }
        LocationSettings(
            locationMode = preferences[LOCATION_MODE] ?: "MANUAL",
            country = country,
            city = preferences[CITY] ?: "prishtine",
            latitude = coordinates[LATITUDE] ?: 42.6629,
            longitude = coordinates[LONGITUDE] ?: 21.1655,
            timezone = persistedTimezone ?: defaultTimezoneFor(country),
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

            if (!selectedProfileId.isNullOrBlank()) {
                preferences[SELECTED_PROFILE_ID] = selectedProfileId.trim()
            } else {
                preferences.remove(SELECTED_PROFILE_ID)
            }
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
     * One coordinated migration owns cleanup of the old mixed DataStore. Both destination
     * files are written and read back before any corresponding legacy keys are removed.
     * Existing destination values take precedence, making retries idempotent.
     */
    private suspend fun migrateLegacyLocationStores() = locationLegacyMigrationMutex.withLock {
        val legacy = context.legacyLocationDataStore.data.first()
        val regionalKeys: List<Preferences.Key<*>> = listOf(
            LOCATION_MODE, COUNTRY, CITY, TIMEZONE, MUNICIPALITY,
            LOCALITY, SELECTED_PROFILE_ID, TIMEZONE_SOURCE, IS_FIRST_LAUNCH
        )
        val coordinateKeys = listOf(LATITUDE, LONGITUDE)
        val hasLegacyRegional = regionalKeys.any(legacy::contains)
        val legacyLatitude = legacy[LATITUDE]
        val legacyLongitude = legacy[LONGITUDE]
        val validLegacyCoordinates = validCoordinatePair(legacyLatitude, legacyLongitude)

        if (hasLegacyRegional) {
            context.dataStore.edit { destination ->
                copyStringKeyIfMissing(legacy, destination, LOCATION_MODE)
                copyStringKeyIfMissing(legacy, destination, COUNTRY)
                copyStringKeyIfMissing(legacy, destination, CITY)
                copyStringKeyIfMissing(legacy, destination, TIMEZONE)
                copyStringKeyIfMissing(legacy, destination, MUNICIPALITY)
                copyStringKeyIfMissing(legacy, destination, LOCALITY)
                copyStringKeyIfMissing(legacy, destination, SELECTED_PROFILE_ID)
                copyStringKeyIfMissing(legacy, destination, TIMEZONE_SOURCE)
                if (!destination.contains(IS_FIRST_LAUNCH)) {
                    legacy[IS_FIRST_LAUNCH]?.let { destination[IS_FIRST_LAUNCH] = it }
                }
                destination[REGIONAL_MIGRATION_COMPLETE] = true
            }
        }

        val currentCoordinates = context.locationCoordinatesDataStore.data.first()
        val existingCoordinatePair = validCoordinatePair(
            currentCoordinates[LATITUDE], currentCoordinates[LONGITUDE]
        )
        if (!existingCoordinatePair && validLegacyCoordinates) {
            context.locationCoordinatesDataStore.edit { destination ->
                destination[LATITUDE] = legacyLatitude!!
                destination[LONGITUDE] = legacyLongitude!!
                destination[COORDINATES_MIGRATION_COMPLETE] = true
            }
        } else if (existingCoordinatePair || !legacy.contains(LATITUDE) && !legacy.contains(LONGITUDE)) {
            context.locationCoordinatesDataStore.edit {
                it[COORDINATES_MIGRATION_COMPLETE] = true
            }
        }

        val regionalAfter = context.dataStore.data.first()
        val regionalVerified = regionalKeys.all { key ->
            !legacy.contains(key) || regionalValueMatches(legacy, regionalAfter, key)
        }
        val coordinatesAfter = context.locationCoordinatesDataStore.data.first()
        val coordinatesVerified = when {
            existingCoordinatePair -> validCoordinatePair(
                coordinatesAfter[LATITUDE], coordinatesAfter[LONGITUDE]
            )
            validLegacyCoordinates -> coordinatesAfter[LATITUDE] == legacyLatitude &&
                coordinatesAfter[LONGITUDE] == legacyLongitude
            else -> !legacy.contains(LATITUDE) && !legacy.contains(LONGITUDE)
        }

        check(regionalVerified) { "Legacy regional location migration could not be verified" }
        check(coordinatesVerified) { "Legacy coordinate migration could not be verified" }

        context.legacyLocationDataStore.edit { source ->
            regionalKeys.forEach { key -> removeLegacyKey(source, key) }
            if (coordinatesVerified) coordinateKeys.forEach(source::remove)
        }
    }

    private suspend fun migrateLegacySharedPreferencesCoordinates() {
        val legacy = context.getSharedPreferences("location_prefs", Context.MODE_PRIVATE)
        if (!legacy.contains("gps_lat") && !legacy.contains("gps_lng")) return

        val current = context.locationCoordinatesDataStore.data.first()
        val existingLatitude = current[LATITUDE]
        val existingLongitude = current[LONGITUDE]
        val legacyLatitude = if (legacy.contains("gps_lat")) {
            legacy.getFloat("gps_lat", 0f).toDouble()
        } else null
        val legacyLongitude = if (legacy.contains("gps_lng")) {
            legacy.getFloat("gps_lng", 0f).toDouble()
        } else null
        val validExisting = validCoordinatePair(existingLatitude, existingLongitude)
        val validLegacy = validCoordinatePair(legacyLatitude, legacyLongitude)

        if (!validExisting && validLegacy) {
            context.locationCoordinatesDataStore.edit {
                it[LATITUDE] = legacyLatitude!!
                it[LONGITUDE] = legacyLongitude!!
            }
        }

        val verified = context.locationCoordinatesDataStore.data.first()
        val destinationVerified = validExisting ||
            (validLegacy && verified[LATITUDE] == legacyLatitude &&
                verified[LONGITUDE] == legacyLongitude) ||
            (!validLegacy && !validExisting)
        check(destinationVerified) { "Legacy GPS coordinate migration could not be verified" }

        val committed = withContext(Dispatchers.IO) {
            legacy.edit().remove("gps_lat").remove("gps_lng").commit()
        }
        check(committed) { "Unable to remove legacy GPS coordinates from SharedPreferences" }
    }

    suspend fun completeFirstLaunch() {
        migrateLegacyLocationStores()
        context.dataStore.edit { preferences ->
            preferences[IS_FIRST_LAUNCH] = false
        }
    }
}

private fun validCoordinatePair(latitude: Double?, longitude: Double?): Boolean =
    latitude != null && longitude != null &&
        latitude.isFinite() && latitude in -90.0..90.0 &&
        longitude.isFinite() && longitude in -180.0..180.0

private fun copyStringKeyIfMissing(
    source: Preferences,
    destination: MutablePreferences,
    key: Preferences.Key<String>
) {
    if (!destination.contains(key)) source[key]?.let { destination[key] = it }
}

private fun regionalValueMatches(
    source: Preferences,
    destination: Preferences,
    key: Preferences.Key<*>
): Boolean = when (key) {
    IS_FIRST_LAUNCH -> source[IS_FIRST_LAUNCH] == destination[IS_FIRST_LAUNCH]
    else -> when (key.name) {
        "locationMode" -> source[LOCATION_MODE] == destination[LOCATION_MODE]
        "country" -> source[COUNTRY] == destination[COUNTRY]
        "city" -> source[CITY] == destination[CITY]
        "timezone" -> source[TIMEZONE] == destination[TIMEZONE]
        "municipality" -> source[MUNICIPALITY] == destination[MUNICIPALITY]
        "locality" -> source[LOCALITY] == destination[LOCALITY]
        "selectedProfileId" -> source[SELECTED_PROFILE_ID] == destination[SELECTED_PROFILE_ID]
        "timezoneSource" -> source[TIMEZONE_SOURCE] == destination[TIMEZONE_SOURCE]
        else -> false
    }
}

private fun removeLegacyKey(source: MutablePreferences, key: Preferences.Key<*>) {
    when (key.name) {
        "locationMode" -> source.remove(LOCATION_MODE)
        "country" -> source.remove(COUNTRY)
        "city" -> source.remove(CITY)
        "timezone" -> source.remove(TIMEZONE)
        "municipality" -> source.remove(MUNICIPALITY)
        "locality" -> source.remove(LOCALITY)
        "selectedProfileId" -> source.remove(SELECTED_PROFILE_ID)
        "timezoneSource" -> source.remove(TIMEZONE_SOURCE)
        "isFirstLaunch" -> source.remove(IS_FIRST_LAUNCH)
        "latitude" -> source.remove(LATITUDE)
        "longitude" -> source.remove(LONGITUDE)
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
    val isLiveLocation: Boolean
        get() = locationMode.equals("AUTO", ignoreCase = true) ||
            locationMode.equals("AUTOMATIC", ignoreCase = true)
}
