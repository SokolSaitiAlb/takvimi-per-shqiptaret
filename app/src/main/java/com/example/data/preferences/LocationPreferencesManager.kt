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
        val regionalKeys = listOf(
            LOCATION_MODE, COUNTRY, CITY, TIMEZONE, IS_FIRST_LAUNCH,
            MUNICIPALITY, LOCALITY, SELECTED_PROFILE_ID, TIMEZONE_SOURCE
        )
        val hasLegacyRegional = regionalKeys.any(legacy::contains)
        val legacyLatitude = legacy[LATITUDE]
        val legacyLongitude = legacy[LONGITUDE]
        val validLegacyCoordinates = legacyLatitude != null && legacyLongitude != null &&
            legacyLatitude.isFinite() && legacyLatitude in -90.0..90.0 &&
            legacyLongitude.isFinite() && legacyLongitude in -180.0..180.0

        if (!hasLegacyRegional && !validLegacyCoordinates) return@withLock

        if (hasLegacyRegional) {
            context.dataStore.edit { destination ->
                regionalKeys.forEach { key ->
                    if (!destination.contains(key)) {
                        when (key) {
                            LOCATION_MODE, COUNTRY, CITY, TIMEZONE, MUNICIPALITY,
                            LOCALITY, SELECTED_PROFILE_ID, TIMEZONE_SOURCE ->
                                legacy[key]?.let { destination[key] = it }
                            IS_FIRST_LAUNCH ->
                                legacy[key]?.let { destination[key] = it }
                        }
                    }
                }
                destination[REGIONAL_MIGRATION_COMPLETE] = true
            }
        }

        if (validLegacyCoordinates) {
            context.locationCoordinatesDataStore.edit { destination ->
                val currentLat = destination[LATITUDE]
                val currentLng = destination[LONGITUDE]
                val validCurrent = currentLat != null && currentLng != null &&
                    currentLat.isFinite() && currentLat in -90.0..90.0 &&
                    currentLng.isFinite() && currentLng in -180.0..180.0
                if (!validCurrent) {
                    destination[LATITUDE] = legacyLatitude!!
                    destination[LONGITUDE] = legacyLongitude!!
                }
                destination[COORDINATES_MIGRATION_COMPLETE] = true
            }
        }

        val regionalVerified = context.dataStore.data.first()
        val coordinatesVerified = context.locationCoordinatesDataStore.data.first()
        val regionalOk = !hasLegacyRegional || regionalKeys.all { key ->
            !legacy.contains(key) || regionalVerified[key] == legacy[key]
        }
        val coordinatesOk = !validLegacyCoordinates ||
            (coordinatesVerified[LATITUDE] == legacyLatitude &&
                coordinatesVerified[LONGITUDE] == legacyLongitude)
        check(regionalOk && coordinatesOk) {
            "Legacy location migration destination verification failed"
        }

        context.legacyLocationDataStore.edit { source ->
            regionalKeys.forEach(source::remove)
            source.remove(LATITUDE)
            source.remove(LONGITUDE)
        }
    }

    /**
     * DataStore migrations run when a DataStore instance is first initialized. This
     * idempotent guard also catches a legacy SharedPreferences value if another code path
     * initialized the new store earlier in the process. Destination read-back is verified
     * before the old GPS keys are synchronously removed.
     */
    private suspend fun migrateLegacySharedPreferencesCoordinates() {
        val legacy = context.getSharedPreferences("location_prefs", Context.MODE_PRIVATE)
        if (!legacy.contains("gps_lat") && !legacy.contains("gps_lng")) return

        val current = context.locationCoordinatesDataStore.data.first()
        val existingLatitude = current[LATITUDE]
        val existingLongitude = current[LONGITUDE]
        val legacyLatitude = if (legacy.contains("gps_lat")) legacy.getFloat("gps_lat", 0f).toDouble() else null
        val legacyLongitude = if (legacy.contains("gps_lng")) legacy.getFloat("gps_lng", 0f).toDouble() else null
        val validExisting = existingLatitude != null && existingLongitude != null &&
            existingLatitude.isFinite() && existingLatitude in -90.0..90.0 &&
            existingLongitude.isFinite() && existingLongitude in -180.0..180.0
        val validLegacy = legacyLatitude != null && legacyLongitude != null &&
            legacyLatitude.isFinite() && legacyLatitude in -90.0..90.0 &&
            legacyLongitude.isFinite() && legacyLongitude in -180.0..180.0

        if (!validExisting && validLegacy) {
            context.locationCoordinatesDataStore.edit {
                it[LATITUDE] = legacyLatitude!!
                it[LONGITUDE] = legacyLongitude!!
            }
        }

        val verified = context.locationCoordinatesDataStore.data.first()
        val destinationVerified = validExisting ||
            (validLegacy && verified[LATITUDE] == legacyLatitude && verified[LONGITUDE] == legacyLongitude) ||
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

private class LocationRegionalPreferencesMigration(
    private val legacy: DataStore<Preferences>
) : DataMigration<Preferences> {
    private val stringKeys = listOf(
        LocationPreferencesManager.LOCATION_MODE,
        LocationPreferencesManager.COUNTRY,
        LocationPreferencesManager.CITY,
        LocationPreferencesManager.TIMEZONE,
        LocationPreferencesManager.MUNICIPALITY,
        LocationPreferencesManager.LOCALITY,
        LocationPreferencesManager.SELECTED_PROFILE_ID,
        LocationPreferencesManager.TIMEZONE_SOURCE
    )
    private val booleanKeys = listOf(LocationPreferencesManager.IS_FIRST_LAUNCH)

    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val source = legacy.data.first()
        return currentData[LocationPreferencesManager.REGIONAL_MIGRATION_COMPLETE] != true ||
            stringKeys.any { source.contains(it) } || booleanKeys.any { source.contains(it) }
    }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val source = legacy.data.first()
        val result = mutablePreferencesOf()
        stringKeys.forEach { key ->
            currentData[key]?.let { result[key] = it }
                ?: source[key]?.let { result[key] = it }
        }
        booleanKeys.forEach { key ->
            currentData[key]?.let { result[key] = it }
                ?: source[key]?.let { result[key] = it }
        }
        result[LocationPreferencesManager.REGIONAL_MIGRATION_COMPLETE] = true
        return result
    }

    override suspend fun cleanUp() {
        legacy.edit { source ->
            stringKeys.forEach(source::remove)
            booleanKeys.forEach(source::remove)
        }
    }
}

private class LocationCoordinatesMigration(
    private val legacy: DataStore<Preferences>,
    private val legacySharedPreferences: SharedPreferences
) : DataMigration<Preferences> {
    private val coordinateKeys = listOf(
        LocationPreferencesManager.LATITUDE,
        LocationPreferencesManager.LONGITUDE
    )

    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val source = legacy.data.first()
        return currentData[LocationPreferencesManager.COORDINATES_MIGRATION_COMPLETE] != true ||
            coordinateKeys.any { source.contains(it) } ||
            legacySharedPreferences.contains("gps_lat") ||
            legacySharedPreferences.contains("gps_lng")
    }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val source = legacy.data.first()
        val result = mutablePreferencesOf()
        val currentLatitude = currentData[LocationPreferencesManager.LATITUDE]
        val currentLongitude = currentData[LocationPreferencesManager.LONGITUDE]
        val legacyLatitude = source[LocationPreferencesManager.LATITUDE]
        val legacyLongitude = source[LocationPreferencesManager.LONGITUDE]
        val sharedLatitude = if (legacySharedPreferences.contains("gps_lat")) {
            legacySharedPreferences.getFloat("gps_lat", 0f).toDouble()
        } else null
        val sharedLongitude = if (legacySharedPreferences.contains("gps_lng")) {
            legacySharedPreferences.getFloat("gps_lng", 0f).toDouble()
        } else null

        fun validPair(latitude: Double?, longitude: Double?): Boolean =
            latitude != null && longitude != null &&
                latitude.isFinite() && latitude in -90.0..90.0 &&
                longitude.isFinite() && longitude in -180.0..180.0

        val pair = when {
            validPair(currentLatitude, currentLongitude) -> currentLatitude!! to currentLongitude!!
            validPair(legacyLatitude, legacyLongitude) -> legacyLatitude!! to legacyLongitude!!
            validPair(sharedLatitude, sharedLongitude) -> sharedLatitude!! to sharedLongitude!!
            else -> null
        }
        if (pair != null) {
            result[LocationPreferencesManager.LATITUDE] = pair.first
            result[LocationPreferencesManager.LONGITUDE] = pair.second
        }
        result[LocationPreferencesManager.COORDINATES_MIGRATION_COMPLETE] = true
        return result
    }

    override suspend fun cleanUp() {
        legacy.edit { source -> coordinateKeys.forEach(source::remove) }
        val committed = legacySharedPreferences.edit()
            .remove("gps_lat")
            .remove("gps_lng")
            .commit()
        check(committed) { "Unable to remove legacy GPS coordinates from SharedPreferences" }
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
