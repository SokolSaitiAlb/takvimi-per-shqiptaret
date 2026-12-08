package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.prayerDataStore: DataStore<Preferences> by preferencesDataStore(name = "prayer_settings")

class PrayerPreferencesManager(private val context: Context) {
    companion object {
        val CALCULATION_METHOD = stringPreferencesKey("calculationMethod")
        val ASR_MADHAB = stringPreferencesKey("asrMadhab")
        val HIGH_LATITUDE_RULE = stringPreferencesKey("highLatitudeRule")
    }

    val preferencesFlow: Flow<PrayerCalculationSettings> = context.prayerDataStore.data.map { preferences ->
        PrayerCalculationSettings(
            calculationMethod = preferences[CALCULATION_METHOD] ?: "Muslim World League (MWL)",
            asrMadhab = preferences[ASR_MADHAB] ?: "Standard (Shafi, Maliki, Hanbali)",
            highLatitudeRule = preferences[HIGH_LATITUDE_RULE] ?: "Middle of the night"
        )
    }

    suspend fun saveCalculationSettings(method: String, asr: String, highLat: String) {
        context.prayerDataStore.edit { preferences ->
            preferences[CALCULATION_METHOD] = method
            preferences[ASR_MADHAB] = asr
            preferences[HIGH_LATITUDE_RULE] = highLat
        }
    }
}

data class PrayerCalculationSettings(
    val calculationMethod: String,
    val asrMadhab: String,
    val highLatitudeRule: String
)
