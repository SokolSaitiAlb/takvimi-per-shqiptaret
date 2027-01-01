package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.datastore.OnboardingDataStore
import com.example.ui.screens.setup.theme.NavigationStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

internal val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_app_preferences")

class UserPreferencesRepository(private val context: Context) {
    private val onboardingDataStore = OnboardingDataStore(context)

    companion object {
        val PRIMARY_COLOR = stringPreferencesKey("primary_color")
        val SECONDARY_COLOR = stringPreferencesKey("secondary_color")
        val PRIMARY_FONT = stringPreferencesKey("primary_font")
        val IS_24_HOUR_FORMAT = booleanPreferencesKey("is_24_hour_format")
        val NAVIGATION_STYLE_ID = stringPreferencesKey("navigation_style_id")
        val SELECTED_WALLPAPER = stringPreferencesKey("selected_wallpaper")

        val USER_NAME = stringPreferencesKey("user_name")
        val USER_GENDER = stringPreferencesKey("user_gender")
        val USER_AGE_RANGE = stringPreferencesKey("user_age_range")

        val OPT_IN_COMMUNITY_LEADERBOARD = booleanPreferencesKey("opt_in_community_leaderboard")
        val SHOW_COSMETICS_IN_LEADERBOARD = booleanPreferencesKey("show_cosmetics_in_leaderboard")
        val SHOW_BADGES_IN_LEADERBOARD = booleanPreferencesKey("show_badges_in_leaderboard")
    }

    val optInCommunityLeaderboardFlow: Flow<Boolean> = context.userPreferencesDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[OPT_IN_COMMUNITY_LEADERBOARD] ?: false }

    val showCosmeticsInLeaderboardFlow: Flow<Boolean> = context.userPreferencesDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[SHOW_COSMETICS_IN_LEADERBOARD] ?: true }

    val showBadgesInLeaderboardFlow: Flow<Boolean> = context.userPreferencesDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[SHOW_BADGES_IN_LEADERBOARD] ?: true }

    private fun <T> preferenceWithOnboardingFallback(
        key: Preferences.Key<T>,
        onboardingFlow: Flow<T>
    ): Flow<T> = combine(
        context.userPreferencesDataStore.data
            .catch { emit(emptyPreferences()) }
            .map { prefs -> prefs[key] },
        onboardingFlow
    ) { userValue, onboardingValue -> userValue ?: onboardingValue }

    val primaryColorFlow: Flow<String> =
        preferenceWithOnboardingFallback(PRIMARY_COLOR, onboardingDataStore.primaryColorFlow)

    val secondaryColorFlow: Flow<String> =
        preferenceWithOnboardingFallback(SECONDARY_COLOR, onboardingDataStore.secondaryColorFlow)

    val primaryFontFlow: Flow<String> =
        preferenceWithOnboardingFallback(PRIMARY_FONT, onboardingDataStore.primaryFontFlow)

    val is24HourFormatFlow: Flow<Boolean> =
        preferenceWithOnboardingFallback(IS_24_HOUR_FORMAT, onboardingDataStore.is24HourFormatFlow)

    val navigationStyleFlow: Flow<NavigationStyle> = combine(
        context.userPreferencesDataStore.data
            .catch { emit(emptyPreferences()) }
            .map { prefs -> prefs[NAVIGATION_STYLE_ID] },
        onboardingDataStore.navigationStyleIdFlow
    ) { userStyleId, onboardingStyleId ->
        val styleId = userStyleId ?: onboardingStyleId
        NavigationStyle.fromId(styleId)
    }

    val selectedWallpaperFlow: Flow<String> =
        preferenceWithOnboardingFallback(SELECTED_WALLPAPER, onboardingDataStore.selectedWallpaperFlow)

    val userNameFlow: Flow<String> =
        preferenceWithOnboardingFallback(USER_NAME, onboardingDataStore.userNameFlow)

    val userGenderFlow: Flow<String> =
        preferenceWithOnboardingFallback(USER_GENDER, onboardingDataStore.userGenderFlow)

    val userAgeRangeFlow: Flow<String> =
        preferenceWithOnboardingFallback(USER_AGE_RANGE, onboardingDataStore.userAgeRangeFlow)

    suspend fun saveNavigationStyle(navigationStyleId: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[NAVIGATION_STYLE_ID] = navigationStyleId
        }
        onboardingDataStore.saveNavigationStyle(navigationStyleId)
    }

    suspend fun saveThemeSettings(
        primaryColorHex: String,
        secondaryColorHex: String,
        primaryFont: String,
        is24HourFormat: Boolean,
        navigationStyleId: String,
        selectedWallpaper: String
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[PRIMARY_COLOR] = primaryColorHex
            prefs[SECONDARY_COLOR] = secondaryColorHex
            prefs[PRIMARY_FONT] = primaryFont
            prefs[IS_24_HOUR_FORMAT] = is24HourFormat
            prefs[NAVIGATION_STYLE_ID] = navigationStyleId
            prefs[SELECTED_WALLPAPER] = selectedWallpaper
        }
        onboardingDataStore.saveThemeSettings(
            primaryColorHex = primaryColorHex,
            secondaryColorHex = secondaryColorHex,
            primaryFont = primaryFont,
            is24HourFormat = is24HourFormat,
            navigationStyleId = navigationStyleId,
            selectedWallpaper = selectedWallpaper
        )
    }

    suspend fun saveUserProfile(
        name: String,
        gender: String,
        ageRange: String
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[USER_NAME] = name
            prefs[USER_GENDER] = gender
            prefs[USER_AGE_RANGE] = ageRange
        }
        onboardingDataStore.saveUserProfile(name, gender, ageRange)
    }

    suspend fun saveCommunityPrivacySettings(
        optInLeaderboard: Boolean,
        showCosmetics: Boolean = true,
        showBadges: Boolean = true
    ) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[OPT_IN_COMMUNITY_LEADERBOARD] = optInLeaderboard
            prefs[SHOW_COSMETICS_IN_LEADERBOARD] = showCosmetics
            prefs[SHOW_BADGES_IN_LEADERBOARD] = showBadges
        }
    }
}
