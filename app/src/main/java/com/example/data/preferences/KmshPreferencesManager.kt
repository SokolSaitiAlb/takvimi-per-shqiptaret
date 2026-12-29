package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.kmsh.KmshCitySelection
import com.example.data.kmsh.PrayerTimeSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.kmshDataStore: DataStore<Preferences> by preferencesDataStore(name = "kmsh_settings")

class KmshPreferencesManager(private val context: Context) {
    companion object {
        val SOURCE = stringPreferencesKey("prayerTimeSource")
        val CITY_JSON = stringPreferencesKey("kmshCitySelection")
        val LAST_SYNCED = longPreferencesKey("kmshLastSyncedAt")
        val AUTO_RESOLVED = booleanPreferencesKey("kmshAutoResolved")
    }

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    val sourceFlow: Flow<PrayerTimeSource> = context.kmshDataStore.data.map { prefs ->
        PrayerTimeSource.fromPersisted(prefs[SOURCE])
    }

    val citySelectionFlow: Flow<KmshCitySelection?> = context.kmshDataStore.data.map { prefs ->
        prefs[CITY_JSON]?.let { raw ->
            try { json.decodeFromString<KmshCitySelection>(raw) } catch (e: Exception) { null }
        }
    }

    val lastSyncedAtFlow: Flow<Long?> = context.kmshDataStore.data.map { it[LAST_SYNCED] }

    suspend fun setSource(source: PrayerTimeSource) {
        context.kmshDataStore.edit { it[SOURCE] = source.name }
    }

    suspend fun saveCitySelection(selection: KmshCitySelection) {
        context.kmshDataStore.edit { prefs ->
            prefs[CITY_JSON] = json.encodeToString(selection)
            prefs[AUTO_RESOLVED] = selection.resolvedAutomatically
            selection.lastSyncedAt?.let { prefs[LAST_SYNCED] = it }
        }
    }

    suspend fun clearCitySelection() {
        context.kmshDataStore.edit { prefs ->
            prefs.remove(CITY_JSON)
            prefs.remove(AUTO_RESOLVED)
        }
    }

    suspend fun setLastSyncedAt(ts: Long) {
        context.kmshDataStore.edit { it[LAST_SYNCED] = ts }
    }
}