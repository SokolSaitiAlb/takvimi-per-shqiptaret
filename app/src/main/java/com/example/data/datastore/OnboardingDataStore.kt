package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.preferences.LocationPreferencesManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Legacy file: permanently excluded from Android backup because it historically held profile data.
internal val Context.onboardingDataStore: DataStore<Preferences> by preferencesDataStore(name = "onboarding_prefs")

class OnboardingDataStore(private val context: Context) {
    private val privateProfile = PrivateProfileDataStore(context)
    private val uiPreferences = UiPreferencesDataStore(context)

    companion object {
        val IS_FIRST_LAUNCH = booleanPreferencesKey("is_first_launch")
        val SELECTED_LANGUAGE = UiPreferencesDataStore.SELECTED_LANGUAGE
        val PRIMARY_COLOR = UiPreferencesDataStore.PRIMARY_COLOR
        val SECONDARY_COLOR = UiPreferencesDataStore.SECONDARY_COLOR
        val PRIMARY_FONT = UiPreferencesDataStore.PRIMARY_FONT
        val IS_24_HOUR_FORMAT = UiPreferencesDataStore.IS_24_HOUR_FORMAT
        val NAVIGATION_STYLE_ID = UiPreferencesDataStore.NAVIGATION_STYLE_ID
        val SELECTED_WALLPAPER = UiPreferencesDataStore.SELECTED_WALLPAPER
    }

    val isFirstLaunchFlow: Flow<Boolean> = context.onboardingDataStore.data.map { prefs ->
        prefs[IS_FIRST_LAUNCH] ?: true
    }

    val selectedLanguageFlow: Flow<String> = uiPreferences.data.map { prefs ->
        prefs[SELECTED_LANGUAGE] ?: "Shqip (Primary)"
    }

    val primaryColorFlow: Flow<String> = uiPreferences.data.map { prefs ->
        prefs[PRIMARY_COLOR] ?: "#E2C068"
    }

    val secondaryColorFlow: Flow<String> = uiPreferences.data.map { prefs ->
        prefs[SECONDARY_COLOR] ?: "#072E34"
    }

    val primaryFontFlow: Flow<String> = uiPreferences.data.map { prefs ->
        prefs[PRIMARY_FONT] ?: "Montserrat"
    }

    val is24HourFormatFlow: Flow<Boolean> = uiPreferences.data.map { prefs ->
        prefs[IS_24_HOUR_FORMAT] ?: true
    }

    val navigationStyleIdFlow: Flow<String> = uiPreferences.data.map { prefs ->
        prefs[NAVIGATION_STYLE_ID] ?: "mini_circular_floated"
    }

    val selectedWallpaperFlow: Flow<String> = uiPreferences.data.map { prefs ->
        prefs[SELECTED_WALLPAPER] ?: "Default Teal"
    }

    val userNameFlow: Flow<String> = privateProfile.userNameFlow
    val userGenderFlow: Flow<String> = privateProfile.userGenderFlow
    val userAgeRangeFlow: Flow<String> = privateProfile.userAgeRangeFlow

    suspend fun setFirstLaunchCompleted() {
        context.onboardingDataStore.edit { prefs -> prefs[IS_FIRST_LAUNCH] = false }
        LocationPreferencesManager(context).completeFirstLaunch()
    }

    suspend fun saveSelectedLanguage(language: String) {
        uiPreferences.saveSelectedLanguage(language)
    }

    suspend fun saveThemeSettings(
        primaryColorHex: String,
        secondaryColorHex: String,
        primaryFont: String,
        is24HourFormat: Boolean,
        navigationStyleId: String,
        selectedWallpaper: String
    ) {
        uiPreferences.saveThemeSettings(
            primaryColorHex, secondaryColorHex, primaryFont,
            is24HourFormat, navigationStyleId, selectedWallpaper
        )
    }

    suspend fun saveUserProfile(name: String, gender: String, ageRange: String) {
        privateProfile.saveUserProfile(name, gender, ageRange)
    }
}
