package com.takvimi.shqiptaret.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.citySelectionDataStore: DataStore<Preferences> by preferencesDataStore(name = "takvimi_offline_city_selection")

interface CitySelectionRepository {
    val selectedCityIdFlow: Flow<String>
    suspend fun getSelectedCityId(): String?
    suspend fun setSelectedCity(cityId: String)
    suspend fun getOrFallbackCityId(): String
}

class CitySelectionRepositoryImpl(
    private val context: Context,
    private val prayerRepository: PrayerRepository
) : CitySelectionRepository {

    companion object {
        val KEY_SELECTED_CITY_ID = stringPreferencesKey("selected_city_id")
    }

    override val selectedCityIdFlow: Flow<String> = context.citySelectionDataStore.data.map { preferences ->
        val stored = preferences[KEY_SELECTED_CITY_ID]
        validateOrFallback(stored)
    }

    override suspend fun getSelectedCityId(): String? {
        val preferences = context.citySelectionDataStore.data.first()
        return preferences[KEY_SELECTED_CITY_ID]
    }

    override suspend fun setSelectedCity(cityId: String) {
        val available = prayerRepository.getAvailableCities()
        val match = available.firstOrNull { it.id.equals(cityId.trim(), ignoreCase = true) }
            ?: throw IllegalArgumentException("Cannot select unknown city '$cityId'. Available: ${available.map { it.id }}")

        context.citySelectionDataStore.edit { preferences ->
            preferences[KEY_SELECTED_CITY_ID] = match.id
        }
    }

    override suspend fun getOrFallbackCityId(): String {
        val stored = getSelectedCityId()
        return validateOrFallback(stored)
    }

    private fun validateOrFallback(storedId: String?): String {
        val available = prayerRepository.getAvailableCities()
        if (available.isEmpty()) {
            throw IllegalStateException("No available cities in dataset index")
        }
        if (!storedId.isNullOrBlank()) {
            val match = available.firstOrNull { it.id.equals(storedId.trim(), ignoreCase = true) }
            if (match != null) {
                return match.id
            }
        }
        // Fallback to first valid dataset city
        return available.first().id
    }
}
