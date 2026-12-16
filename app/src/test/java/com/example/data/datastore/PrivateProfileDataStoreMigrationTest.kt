package com.example.data.datastore

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.userPreferencesDataStore
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrivateProfileDataStoreMigrationTest {
    private lateinit var context: Application
    private lateinit var scope: CoroutineScope
    private val legacyName = stringPreferencesKey("user_name")
    private val legacyGender = stringPreferencesKey("user_gender")
    private val legacyAge = stringPreferencesKey("user_age_range")
    private val retainedTheme = stringPreferencesKey("primary_color")
    private val retainedLanguage = stringPreferencesKey("selected_language")

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    @After
    fun tearDown() { scope.cancel() }

    private fun store(label: String): DataStore<Preferences> {
        val file = File(context.cacheDir, "profile-migration-${label}-${System.nanoTime()}.preferences_pb")
        return PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
    }

    private fun migratedStore(
        legacyUser: DataStore<Preferences>,
        legacyOnboarding: DataStore<Preferences>
    ): DataStore<Preferences> {
        val file = File(context.cacheDir, "profile-destination-${System.nanoTime()}.preferences_pb")
        return PreferenceDataStoreFactory.create(
            migrations = listOf(PrivateProfileDataMigration(legacyUser, legacyOnboarding)),
            scope = scope,
            produceFile = { file }
        )
    }

    @Test
    fun migratesProfileFromBothLegacyStoresAndRemovesOldKeysAfterCopy() = runBlocking {
        val legacyUser = store("user")
        val legacyOnboarding = store("onboarding")
        legacyUser.edit {
            it[legacyName] = "Legacy User"
            it[legacyGender] = "Female"
            it[legacyAge] = "35–44"
            it[retainedTheme] = "#123456"
        }
        legacyOnboarding.edit {
            it[legacyName] = "Onboarding Current"
            it[legacyGender] = "Male"
            it[legacyAge] = "25–34"
            it[retainedLanguage] = "Shqip"
        }
        val destination = migratedStore(legacyUser, legacyOnboarding)
        val migrated = destination.data.first()
        assertEquals("Onboarding Current", migrated[PrivateProfileDataStore.USER_NAME])
        assertEquals("Male", migrated[PrivateProfileDataStore.USER_GENDER])
        assertEquals("25–34", migrated[PrivateProfileDataStore.USER_AGE_RANGE])
        assertTrue(migrated[PrivateProfileDataStore.MIGRATION_COMPLETE] == true)

        val oldUserPrefs = legacyUser.data.first()
        val oldOnboardingPrefs = legacyOnboarding.data.first()
        assertFalse(oldUserPrefs.contains(legacyName))
        assertFalse(oldUserPrefs.contains(legacyGender))
        assertFalse(oldUserPrefs.contains(legacyAge))
        assertFalse(oldOnboardingPrefs.contains(legacyName))
        assertFalse(oldOnboardingPrefs.contains(legacyGender))
        assertFalse(oldOnboardingPrefs.contains(legacyAge))
        assertEquals("#123456", oldUserPrefs[retainedTheme])
        assertEquals("Shqip", oldOnboardingPrefs[retainedLanguage])
    }

    @Test
    fun migrationIsIdempotentAndPreservesAlreadyCopiedProfileValues() = runBlocking {
        val legacyUser = store("user-retry")
        val legacyOnboarding = store("onboarding-retry")
        legacyUser.edit {
            it[legacyName] = "Legacy User"
            it[legacyGender] = "Male"
            it[legacyAge] = "25–34"
        }
        val migration = PrivateProfileDataMigration(legacyUser, legacyOnboarding)
        val firstCopy = migration.migrate(androidx.datastore.preferences.core.emptyPreferences())
        val updatedDestination = mutablePreferencesOf(
            PrivateProfileDataStore.USER_NAME to "Updated User",
            PrivateProfileDataStore.USER_GENDER to "Male",
            PrivateProfileDataStore.USER_AGE_RANGE to "25–34",
            PrivateProfileDataStore.MIGRATION_COMPLETE to true
        )
        assertTrue(migration.shouldMigrate(updatedDestination))
        val retryCopy = migration.migrate(updatedDestination)
        assertEquals("Updated User", retryCopy[PrivateProfileDataStore.USER_NAME])
        assertEquals("Male", retryCopy[PrivateProfileDataStore.USER_GENDER])
        migration.cleanUp()
        assertNull(legacyUser.data.first()[legacyName])
        assertNull(legacyUser.data.first()[legacyGender])
        assertNull(legacyUser.data.first()[legacyAge])
    }

    @Test
    fun productionProfileSaveWritesOnlyDedicatedPrivateStore() = runBlocking {
        context.userPreferencesDataStore.edit { it.clear() }
        context.onboardingDataStore.edit { it.clear() }
        context.privateProfileDataStore.edit { it.clear() }
        PrivateProfileDataStore(context).saveUserProfile("Local Only", "Male", "25–34")
        val privatePrefs = context.privateProfileDataStore.data.first()
        val oldUserPrefs = context.userPreferencesDataStore.data.first()
        val oldOnboardingPrefs = context.onboardingDataStore.data.first()
        assertEquals("Local Only", privatePrefs[PrivateProfileDataStore.USER_NAME])
        assertNull(oldUserPrefs[legacyName])
        assertNull(oldUserPrefs[legacyGender])
        assertNull(oldUserPrefs[legacyAge])
        assertNull(oldOnboardingPrefs[legacyName])
        assertNull(oldOnboardingPrefs[legacyGender])
        assertNull(oldOnboardingPrefs[legacyAge])
    }
}
