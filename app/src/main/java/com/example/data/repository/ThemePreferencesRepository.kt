package com.example.data.repository

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.data.datastore.OnboardingDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class ThemePreferencesRepository(private val context: Context) {
    private val onboardingDataStore = OnboardingDataStore(context)

    companion object {
        val PRIMARY_COLOR = stringPreferencesKey("primary_color")
        val SECONDARY_COLOR = stringPreferencesKey("secondary_color")

        const val DEFAULT_PRIMARY_HEX = "#062C33"
        const val DEFAULT_ACCENT_HEX = "#E2C068"
        val DEFAULT_PRIMARY_COLOR = Color(0xFF062C33)
        val DEFAULT_ACCENT_COLOR = Color(0xFFE2C068)
    }

    val primaryColorFlow: Flow<Color> = combine(
        context.userPreferencesDataStore.data
            .catch { emit(emptyPreferences()) }
            .map { prefs -> prefs[PRIMARY_COLOR] },
        onboardingDataStore.primaryColorFlow
    ) { userHex, onboardingHex ->
        parseColor(userHex ?: onboardingHex, DEFAULT_PRIMARY_COLOR)
    }

    val accentColorFlow: Flow<Color> = combine(
        context.userPreferencesDataStore.data
            .catch { emit(emptyPreferences()) }
            .map { prefs -> prefs[SECONDARY_COLOR] },
        onboardingDataStore.secondaryColorFlow
    ) { userHex, onboardingHex ->
        parseColor(userHex ?: onboardingHex, DEFAULT_ACCENT_COLOR)
    }

    suspend fun updatePrimaryColor(colorHex: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[PRIMARY_COLOR] = colorHex
        }
        onboardingDataStore.updatePrimaryColor(colorHex)
    }

    suspend fun updateAccentColor(colorHex: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[SECONDARY_COLOR] = colorHex
        }
        onboardingDataStore.updateSecondaryColor(colorHex)
    }

    private fun parseColor(hex: String, defaultColor: Color): Color {
        return try {
            val cleanHex = hex.removePrefix("#")
            val colorInt = when (cleanHex.length) {
                6 -> android.graphics.Color.parseColor("#FF$cleanHex")
                8 -> android.graphics.Color.parseColor("#$cleanHex")
                else -> defaultColor.toArgb()
            }
            Color(colorInt)
        } catch (e: Exception) {
            defaultColor
        }
    }
}
