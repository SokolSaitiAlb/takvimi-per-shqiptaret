package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.preferences.LocationPreferencesManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore: DataStore<Preferences> by preferencesDataStore(name = "onboarding_prefs")

class OnboardingDataStore(private val context: Context) {
    companion object {
        val IS_FIRST_LAUNCH = booleanPreferencesKey("is_first_launch")
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")

        // Theme Preferences Keys
        val PRIMARY_COLOR = stringPreferencesKey("primary_color")
        val SECONDARY_COLOR = stringPreferencesKey("secondary_color")
        val PRIMARY_FONT = stringPreferencesKey("primary_font")
        val IS_24_HOUR_FORMAT = booleanPreferencesKey("is_24_hour_format")
        val NAVIGATION_STYLE_ID = stringPreferencesKey("navigation_style_id")
        val SELECTED_WALLPAPER = stringPreferencesKey("selected_wallpaper")

        // User Profile Keys
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_GENDER = stringPreferencesKey("user_gender")
        val USER_AGE_RANGE = stringPreferencesKey("user_age_range")

    }

    val isFirstLaunchFlow: Flow<Boolean> = context.onboardingDataStore.data.map { prefs ->
        prefs[IS_FIRST_LAUNCH] ?: true
    }

    val selectedLanguageFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[SELECTED_LANGUAGE] ?: "Shqip (Primary)"
    }

    val primaryColorFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[PRIMARY_COLOR] ?: "#062C33"
    }

    val secondaryColorFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[SECONDARY_COLOR] ?: "#E2C068"
    }

    val primaryFontFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[PRIMARY_FONT] ?: "Montserrat"
    }

    val is24HourFormatFlow: Flow<Boolean> = context.onboardingDataStore.data.map { prefs ->
        prefs[IS_24_HOUR_FORMAT] ?: true
    }

    val navigationStyleIdFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[NAVIGATION_STYLE_ID] ?: "mini_circular_floated"
    }

    val selectedWallpaperFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[SELECTED_WALLPAPER] ?: "Default Teal"
    }

    val userNameFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[USER_NAME] ?: "Sokol"
    }

    val userGenderFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[USER_GENDER] ?: "Male"
    }

    val userAgeRangeFlow: Flow<String> = context.onboardingDataStore.data.map { prefs ->
        prefs[USER_AGE_RANGE] ?: "25–34"
    }

    suspend fun setFirstLaunchCompleted() {
        context.onboardingDataStore.edit { prefs ->
            prefs[IS_FIRST_LAUNCH] = false
        }
        LocationPreferencesManager(context).completeFirstLaunch()
    }

    suspend fun saveSelectedLanguage(language: String) {
        context.onboardingDataStore.edit { prefs ->
            prefs[SELECTED_LANGUAGE] = language
        }
    }

    suspend fun saveThemeSettings(
        primaryColorHex: String,
        secondaryColorHex: String,
        primaryFont: String,
        is24HourFormat: Boolean,
        navigationStyleId: String,
        selectedWallpaper: String
    ) {
        context.onboardingDataStore.edit { prefs ->
            prefs[PRIMARY_COLOR] = primaryColorHex
            prefs[SECONDARY_COLOR] = secondaryColorHex
            prefs[PRIMARY_FONT] = primaryFont
            prefs[IS_24_HOUR_FORMAT] = is24HourFormat
            prefs[NAVIGATION_STYLE_ID] = navigationStyleId
            prefs[SELECTED_WALLPAPER] = selectedWallpaper
        }
    }

    suspend fun updatePrimaryColor(primaryColorHex: String) {
        context.onboardingDataStore.edit { prefs ->
            prefs[PRIMARY_COLOR] = primaryColorHex
        }
    }

    suspend fun updateSecondaryColor(secondaryColorHex: String) {
        context.onboardingDataStore.edit { prefs ->
            prefs[SECONDARY_COLOR] = secondaryColorHex
        }
    }

    suspend fun saveNavigationStyle(navigationStyleId: String) {
        context.onboardingDataStore.edit { prefs ->
            prefs[NAVIGATION_STYLE_ID] = navigationStyleId
        }
    }

    suspend fun saveUserProfile(
        name: String,
        gender: String,
        ageRange: String
    ) {
        context.onboardingDataStore.edit { prefs ->
            prefs[USER_NAME] = name
            prefs[USER_GENDER] = gender
            prefs[USER_AGE_RANGE] = ageRange
        }
    }

}
