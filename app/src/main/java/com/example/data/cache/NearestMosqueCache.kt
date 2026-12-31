package com.example.data.cache

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.nearestMosqueDataStore by preferencesDataStore(
    name = "nearest_mosque_snapshot"
)

/**
 * Small local snapshot for immediate rendering of the AKSHAMI Quick Sheet.
 *
 * Distances are meaningful only together with the origin coordinates and location
 * metadata saved in this snapshot. They are never treated as a live GPS fix.
 */
data class NearestMosqueSnapshot(
    val mosqueId: String,
    val mosqueName: String,
    val mosqueLatitude: Double,
    val mosqueLongitude: Double,
    val userLatitude: Double,
    val userLongitude: Double,
    val distanceMeters: Int,
    val locationAccuracyMeters: Float?,
    val locationTimestampMillis: Long,
    val calculatedAtMillis: Long
) {
    fun isLocationFresh(nowMillis: Long, maxAgeMillis: Long = 30 * 60 * 1000L): Boolean =
        locationTimestampMillis > 0L &&
            nowMillis >= locationTimestampMillis &&
            nowMillis - locationTimestampMillis <= maxAgeMillis

    fun hasUsableAccuracy(maxAccuracyMeters: Float = 200f): Boolean =
        locationAccuracyMeters != null &&
            locationAccuracyMeters.isFinite() &&
            locationAccuracyMeters >= 0f &&
            locationAccuracyMeters <= maxAccuracyMeters
}

class NearestMosqueCache(private val context: Context) {
    private object Keys {
        val mosqueId = stringPreferencesKey("mosque_id")
        val mosqueName = stringPreferencesKey("mosque_name")
        val mosqueLatitude = doublePreferencesKey("mosque_latitude")
        val mosqueLongitude = doublePreferencesKey("mosque_longitude")
        val userLatitude = doublePreferencesKey("user_latitude")
        val userLongitude = doublePreferencesKey("user_longitude")
        val distanceMeters = longPreferencesKey("distance_meters")
        val locationAccuracyMeters = floatPreferencesKey("location_accuracy_meters")
        val locationTimestampMillis = longPreferencesKey("location_timestamp_millis")
        val calculatedAtMillis = longPreferencesKey("calculated_at_millis")
    }

    val snapshot: Flow<NearestMosqueSnapshot?> =
        context.nearestMosqueDataStore.data.map(::decodeSnapshot)

    suspend fun save(snapshot: NearestMosqueSnapshot) {
        require(snapshot.mosqueId.isNotBlank())
        require(snapshot.mosqueName.isNotBlank())
        require(com.example.util.GeoDistance.isValidCoordinate(snapshot.mosqueLatitude, snapshot.mosqueLongitude))
        require(com.example.util.GeoDistance.isValidCoordinate(snapshot.userLatitude, snapshot.userLongitude))
        require(snapshot.distanceMeters >= 0)
        require(snapshot.locationTimestampMillis > 0L)
        require(snapshot.calculatedAtMillis > 0L)

        context.nearestMosqueDataStore.edit { preferences ->
            preferences[Keys.mosqueId] = snapshot.mosqueId
            preferences[Keys.mosqueName] = snapshot.mosqueName
            preferences[Keys.mosqueLatitude] = snapshot.mosqueLatitude
            preferences[Keys.mosqueLongitude] = snapshot.mosqueLongitude
            preferences[Keys.userLatitude] = snapshot.userLatitude
            preferences[Keys.userLongitude] = snapshot.userLongitude
            preferences[Keys.distanceMeters] = snapshot.distanceMeters.toLong()
            preferences[Keys.locationTimestampMillis] = snapshot.locationTimestampMillis
            preferences[Keys.calculatedAtMillis] = snapshot.calculatedAtMillis
            snapshot.locationAccuracyMeters?.let {
                require(it.isFinite() && it >= 0f)
                preferences[Keys.locationAccuracyMeters] = it
            } ?: preferences.remove(Keys.locationAccuracyMeters)
        }
    }

    suspend fun clear() {
        context.nearestMosqueDataStore.edit { it.clear() }
    }

    private fun decodeSnapshot(preferences: Preferences): NearestMosqueSnapshot? {
        val id = preferences[Keys.mosqueId] ?: return null
        val name = preferences[Keys.mosqueName] ?: return null
        val mosqueLat = preferences[Keys.mosqueLatitude] ?: return null
        val mosqueLng = preferences[Keys.mosqueLongitude] ?: return null
        val userLat = preferences[Keys.userLatitude] ?: return null
        val userLng = preferences[Keys.userLongitude] ?: return null
        val distance = preferences[Keys.distanceMeters]?.takeIf { it in 0L..Int.MAX_VALUE.toLong() } ?: return null
        val locationTime = preferences[Keys.locationTimestampMillis] ?: return null
        val calculatedAt = preferences[Keys.calculatedAtMillis] ?: return null

        val storedAccuracy = preferences[Keys.locationAccuracyMeters]
        if (storedAccuracy != null && (!storedAccuracy.isFinite() || storedAccuracy < 0f)) return null

        if (id.isBlank() || name.isBlank() ||
            !com.example.util.GeoDistance.isValidCoordinate(mosqueLat, mosqueLng) ||
            !com.example.util.GeoDistance.isValidCoordinate(userLat, userLng) ||
            locationTime <= 0L || calculatedAt <= 0L
        ) return null

        return NearestMosqueSnapshot(
            mosqueId = id,
            mosqueName = name,
            mosqueLatitude = mosqueLat,
            mosqueLongitude = mosqueLng,
            userLatitude = userLat,
            userLongitude = userLng,
            distanceMeters = distance.toInt(),
            locationAccuracyMeters = storedAccuracy,
            locationTimestampMillis = locationTime,
            calculatedAtMillis = calculatedAt
        )
    }
}
