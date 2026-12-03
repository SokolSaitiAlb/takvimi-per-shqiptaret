package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.models.DailyPrayerState
import com.example.data.models.PrayerStatus
import com.example.data.models.PrayerType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.trackerDataStore: DataStore<Preferences> by preferencesDataStore(name = "personal_prayer_tracker_prefs")

class PrayerTrackerRepository(private val context: Context) {

    fun getPrayerStateForDate(dateStr: String): Flow<DailyPrayerState> {
        return context.trackerDataStore.data.map { preferences ->
            val prayerMap = PrayerType.values().associateWith { prayerType ->
                val key = stringPreferencesKey("${dateStr}_${prayerType.name}")
                val statusName = preferences[key] ?: PrayerStatus.UNMARKED.name
                PrayerStatus.fromString(statusName)
            }
            DailyPrayerState(
                date = dateStr,
                prayers = prayerMap,
                activePrayer = calculateActivePrayer(prayerMap)
            )
        }
    }

    suspend fun updatePrayerStatus(
        dateStr: String,
        prayerType: PrayerType,
        status: PrayerStatus
    ) {
        val key = stringPreferencesKey("${dateStr}_${prayerType.name}")
        context.trackerDataStore.edit { preferences ->
            preferences[key] = status.name
        }
    }

    private fun calculateActivePrayer(prayers: Map<PrayerType, PrayerStatus>): PrayerType {
        // Find the first unmarked prayer or default to FAJR
        return prayers.entries.firstOrNull { it.value == PrayerStatus.UNMARKED }?.key ?: PrayerType.FAJR
    }
}
