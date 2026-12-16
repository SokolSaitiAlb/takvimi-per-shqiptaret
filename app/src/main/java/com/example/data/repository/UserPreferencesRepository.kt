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
import com.example.data.datastore.PrivateProfileDataStore
import com.example.data.datastore.UiPreferencesDataStore
import com.example.ui.screens.setup.theme.NavigationStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

// Legacy mixed file; it remains excluded from backup permanently.
internal val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "user_app_preferences")

class UserPreferencesRepository(private val context: Context) {
    private val onboardingDataStore = OnboardingDataStore(context)
    private val privateProfile = PrivateProfileDataStore(context)
    private val uiPreferences = UiPreferencesDataStore(context)

    companion object {
        val PRIMARY_COLOR = UiPreferencesDataStore.PRIMARY_COLOR
        val SECONDARY_COLOR = UiPreferencesDataStore.SECONDARY_COLOR
        val PRIMARY_FONT = UiPreferencesDataStore.PRIMARY_FONT
        val IS_24_HOUR_FORMAT = UiPreferencesDataStore.IS_24_HOUR_FORMAT
        val NAVIGATION_STYLE_ID = UiPreferencesDataStore.NAVIGATION_STYLE_ID
        val SELECTED_WALLPAPER = UiPreferencesDataStore.SELECTED_WALLPAPER

        // Community controls remain local in the legacy private store, excluded from backup.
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

    val primaryColorFlow: Flow<String> = uiPreferences.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[PRIMARY_COLOR] ?: "#E2C068" }

    val secondaryColorFlow: Flow<String> = uiPreferences.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[SECONDARY_COLOR] ?: "#072E34" }

    val primaryFontFlow: Flow<String> = uiPreferences.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[PRIMARY_FONT] ?: "Montserrat" }

    val is24HourFormatFlow: Flow<Boolean> = uiPreferences.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[IS_24_HOUR_FORMAT] ?: true }

    val navigationStyleFlow: Flow<NavigationStyle> = combine(
        uiPreferences.data
            .catch { emit(emptyPreferences()) }
            .map { prefs -> prefs[NAVIGATION_STYLE_ID] },
        onboardingDataStore.navigationStyleIdFlow
    ) { userStyleId, onboardingStyleId ->
        NavigationStyle.fromId(userStyleId ?: onboardingStyleId)
    }

    val selectedWallpaperFlow: Flow<String> = uiPreferences.data
        .catch { emit(emptyPreferences()) }
        .map { prefs -> prefs[SELECTED_WALLPAPER] ?: "Default Teal" }

    val userNameFlow: Flow<String> = privateProfile.userNameFlow
    val userGenderFlow: Flow<String> = privateProfile.userGenderFlow
    val userAgeRangeFlow: Flow<String> = privateProfile.userAgeRangeFlow

    suspend fun saveNavigationStyle(navigationStyleId: String) {
        uiPreferences.saveThemeSettings(
            primaryColorHex = "#E2C068",
            secondaryColorHex = "#072E34",
            primaryFont = "Montserrat",
            is24HourFormat = true,
            navigationStyleId = navigationStyleId,
            selectedWallpaper = "Default Teal"
        )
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
