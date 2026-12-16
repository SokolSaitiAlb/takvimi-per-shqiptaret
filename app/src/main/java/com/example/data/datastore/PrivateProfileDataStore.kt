package com.example.data.datastore

import android.content.Context
import androidx.datastore.core.DataMigration
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.repository.userPreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Stores name/gender/age-range locally in a dedicated file.
 *
 * This file is intentionally kept out of Android cloud backup, device transfer and
 * application-level JSON export. Do not add it to any backup allowlist.
 */
internal val Context.privateProfileDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "private_profile",
    produceMigrations = { context ->
        listOf(
            PrivateProfileDataMigration(
                legacyUserPreferences = context.userPreferencesDataStore,
                legacyOnboardingPreferences = context.onboardingDataStore
            )
        )
    }
)

class PrivateProfileDataStore(private val context: Context) {
    companion object {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_GENDER = stringPreferencesKey("user_gender")
        val USER_AGE_RANGE = stringPreferencesKey("user_age_range")

        // Internal migration marker; this file remains private and excluded from backup.
        internal val MIGRATION_COMPLETE = booleanPreferencesKey("profile_migration_complete")
    }

    val userNameFlow: Flow<String> = context.privateProfileDataStore.data.map {
        it[USER_NAME] ?: "Sokol"
    }

    val userGenderFlow: Flow<String> = context.privateProfileDataStore.data.map {
        it[USER_GENDER] ?: "Male"
    }

    val userAgeRangeFlow: Flow<String> = context.privateProfileDataStore.data.map {
        it[USER_AGE_RANGE] ?: "25–34"
    }

    suspend fun saveUserProfile(name: String, gender: String, ageRange: String) {
        context.privateProfileDataStore.edit { preferences ->
            preferences[USER_NAME] = name
            preferences[USER_GENDER] = gender
            preferences[USER_AGE_RANGE] = ageRange
        }
    }
}

/**
 * Copies profile fields from the two legacy mixed stores before removing the old keys.
 *
 * DataStore writes the destination before invoking cleanUp(). If the process stops between
 * those operations, shouldMigrate() sees the remaining legacy keys, migrate() preserves the
 * already-copied destination values, and cleanUp() retries. This makes the migration
 * idempotent and prevents deletion before a durable destination write.
 */
internal class PrivateProfileDataMigration(
    private val legacyUserPreferences: DataStore<Preferences>,
    private val legacyOnboardingPreferences: DataStore<Preferences>
) : DataMigration<Preferences> {
    private val legacyKeys = listOf(
        stringPreferencesKey("user_name"),
        stringPreferencesKey("user_gender"),
        stringPreferencesKey("user_age_range")
    )

    override suspend fun shouldMigrate(currentData: Preferences): Boolean {
        val userPreferences = legacyUserPreferences.data.first()
        val onboardingPreferences = legacyOnboardingPreferences.data.first()
        return currentData[PrivateProfileDataStore.MIGRATION_COMPLETE] != true ||
            legacyKeys.any { userPreferences.contains(it) || onboardingPreferences.contains(it) }
    }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val migrated = mutablePreferencesOf()
        val userPreferences = legacyUserPreferences.data.first()
        val onboardingPreferences = legacyOnboardingPreferences.data.first()

        // Preserve values already committed by an earlier attempt before retrying cleanup.
        listOf(
            PrivateProfileDataStore.USER_NAME,
            PrivateProfileDataStore.USER_GENDER,
            PrivateProfileDataStore.USER_AGE_RANGE
        ).forEach { key -> currentData[key]?.let { migrated[key] = it } }

        // onboarding_prefs is authoritative: onboarding saves there directly, while settings saves mirror there.
        legacyKeys.forEach { key ->
            if (!migrated.contains(key)) {
                val value = onboardingPreferences[key] ?: userPreferences[key]
                if (value != null) migrated[key] = value
            }
        }
        migrated[PrivateProfileDataStore.MIGRATION_COMPLETE] = true
        return migrated
    }

    override suspend fun cleanUp() {
        legacyUserPreferences.edit { preferences -> legacyKeys.forEach(preferences::remove) }
        legacyOnboardingPreferences.edit { preferences -> legacyKeys.forEach(preferences::remove) }
    }
}
