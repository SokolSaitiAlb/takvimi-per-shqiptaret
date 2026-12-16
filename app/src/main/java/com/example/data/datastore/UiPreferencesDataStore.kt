package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.repository.userPreferencesDataStore
import kotlinx.coroutines.flow.first

/**
 * Backup-eligible interface preferences only. Never add profile or precise-location keys here.
 * Android backup allowlisting is enabled only after the complete storage split is verified.
 */
internal val Context.uiPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ui_preferences",
    produceMigrations = { context ->
        listOf(
            UiPreferencesDataMigration(
                legacyUserPreferences = context.userPreferencesDataStore,
                legacyOnboardingPreferences = context.onboardingDataStore
            )
        )
    }
)

class UiPreferencesDataStore(private val context: Context) {
    companion object {
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val PRIMARY_COLOR = stringPreferencesKey("primary_color")
        val SECONDARY_COLOR = stringPreferencesKey("secondary_color")
        val PRIMARY_FONT = stringPreferencesKey("primary_font")
        val IS_24_HOUR_FORMAT = booleanPreferencesKey("is_24_hour_format")
        val NAVIGATION_STYLE_ID = stringPreferencesKey("navigation_style_id")
        val SELECTED_WALLPAPER = stringPreferencesKey("selected_wallpaper")
        internal val MIGRATION_COMPLETE = booleanPreferencesKey("ui_preferences_migration_complete")
    }

    val data = context.uiPreferencesDataStore.data

    suspend fun saveSelectedLanguage(language: String) {
        context.uiPreferencesDataStore.edit { it[SELECTED_LANGUAGE] = language }
    }

    suspend fun saveNavigationStyle(navigationStyleId: String) {
        context.uiPreferencesDataStore.edit { it[NAVIGATION_STYLE_ID] = navigationStyleId }
    }

    suspend fun saveThemeSettings(
        primaryColorHex: String,
        secondaryColorHex: String,
        primaryFont: String,
        is24HourFormat: Boolean,
        navigationStyleId: String,
        selectedWallpaper: String
    ) {
        context.uiPreferencesDataStore.edit {
            it[PRIMARY_COLOR] = primaryColorHex
            it[SECONDARY_COLOR] = secondaryColorHex
            it[PRIMARY_FONT] = primaryFont
            it[IS_24_HOUR_FORMAT] = is24HourFormat
            it[NAVIGATION_STYLE_ID] = navigationStyleId
            it[SELECTED_WALLPAPER] = selectedWallpaper
        }
    }
}

internal class UiPreferencesDataMigration(
    private val legacyUserPreferences: DataStore<Preferences>,
    private val legacyOnboardingPreferences: DataStore<Preferences>
) : DataMigration<Preferences> {
    private val stringKeys = listOf(
        UiPreferencesDataStore.SELECTED_LANGUAGE,
        UiPreferencesDataStore.PRIMARY_COLOR,
        UiPreferencesDataStore.SECONDARY_COLOR,
        UiPreferencesDataStore.PRIMARY_FONT,
        UiPreferencesDataStore.NAVIGATION_STYLE_ID,
        UiPreferencesDataStore.SELECTED_WALLPAPER
    )
    private val booleanKeys = listOf(UiPreferencesDataStore.IS_24_HOUR_FORMAT)
    private val allKeys: List<Preferences.Key<*>> = stringKeys + booleanKeys

    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val user = legacyUserPreferences.data.first()
        val onboarding = legacyOnboardingPreferences.data.first()
        return currentData[UiPreferencesDataStore.MIGRATION_COMPLETE] != true ||
            allKeys.any { user.contains(it) || onboarding.contains(it) }
    }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val migrated = mutablePreferencesOf()
        val user = legacyUserPreferences.data.first()
        val onboarding = legacyOnboardingPreferences.data.first()

        // Preserve values already committed by an earlier attempt before retrying cleanup.
        stringKeys.forEach { key -> currentData[key]?.let { migrated[key] = it } }
        booleanKeys.forEach { key -> currentData[key]?.let { migrated[key] = it } }

        // onboarding_prefs is the freshest legacy source: onboarding writes there directly, and
        // settings writes mirror there after updating user_app_preferences.
        stringKeys.forEach { key -> copyIfAbsent(migrated, key, onboarding, user) }
        booleanKeys.forEach { key -> copyIfAbsent(migrated, key, onboarding, user) }
        migrated[UiPreferencesDataStore.MIGRATION_COMPLETE] = true
        return migrated
    }

    override suspend fun cleanUp() {
        legacyUserPreferences.edit { prefs ->
            stringKeys.forEach { prefs.remove(it) }
            booleanKeys.forEach { prefs.remove(it) }
        }
        legacyOnboardingPreferences.edit { prefs ->
            stringKeys.forEach { prefs.remove(it) }
            booleanKeys.forEach { prefs.remove(it) }
        }
    }

    private fun <T> copyIfAbsent(
        destination: MutablePreferences,
        key: Preferences.Key<T>,
        primary: Preferences,
        secondary: Preferences
    ) {
        if (!destination.contains(key)) {
            val value = primary[key] ?: secondary[key]
            if (value != null) destination[key] = value
        }
    }
}
