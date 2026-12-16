package com.example.data.datastore

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
import com.example.data.repository.userPreferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
    private val legacyName = stringPreferencesKey("user_name")
    private val legacyGender = stringPreferencesKey("user_gender")
    private val legacyAge = stringPreferencesKey("user_age_range")
    private val retainedTheme = stringPreferencesKey("primary_color")
    private val retainedLanguage = stringPreferencesKey("selected_language")

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.privateProfileDataStore.edit { it.clear() }
        context.userPreferencesDataStore.edit { it.clear() }
        context.onboardingDataStore.edit { it.clear() }
    }

    @Test
    fun migratesProfileFromBothLegacyStoresAndRemovesOldKeysAfterCopy() = runBlocking {
        context.userPreferencesDataStore.edit {
            it[legacyName] = "Legacy User"
            it[legacyGender] = "Female"
            it[legacyAge] = "35–44"
            it[retainedTheme] = "#123456"
        }
        context.onboardingDataStore.edit {
            it[legacyName] = "Older Duplicate"
            it[legacyGender] = "Male"
            it[legacyAge] = "25–34"
            it[retainedLanguage] = "Shqip"
        }

        val profile = PrivateProfileDataStore(context)
        assertEquals("Legacy User", profile.userNameFlow.first())
        assertEquals("Female", profile.userGenderFlow.first())
        assertEquals("35–44", profile.userAgeRangeFlow.first())

        val oldUserPrefs = context.userPreferencesDataStore.data.first()
        val oldOnboardingPrefs = context.onboardingDataStore.data.first()
        assertFalse(oldUserPrefs.contains(legacyName))
        assertFalse(oldUserPrefs.contains(legacyGender))
        assertFalse(oldUserPrefs.contains(legacyAge))
        assertFalse(oldOnboardingPrefs.contains(legacyName))
        assertFalse(oldOnboardingPrefs.contains(legacyGender))
        assertFalse(oldOnboardingPrefs.contains(legacyAge))
        assertEquals("#123456", oldUserPrefs[retainedTheme])
        assertEquals("Shqip", oldOnboardingPrefs[retainedLanguage])

        val privatePrefs = context.privateProfileDataStore.data.first()
        assertEquals("Legacy User", privatePrefs[PrivateProfileDataStore.USER_NAME])
        assertEquals("Female", privatePrefs[PrivateProfileDataStore.USER_GENDER])
        assertEquals("35–44", privatePrefs[PrivateProfileDataStore.USER_AGE_RANGE])
        assertTrue(privatePrefs[PrivateProfileDataStore.MIGRATION_COMPLETE] == true)
    }

    @Test
    fun migrationIsIdempotentAndDoesNotOverwriteNewerPrivateValues() = runBlocking {
        context.userPreferencesDataStore.edit {
            it[legacyName] = "Legacy User"
            it[legacyGender] = "Male"
            it[legacyAge] = "25–34"
        }
        val profile = PrivateProfileDataStore(context)
        assertEquals("Legacy User", profile.userNameFlow.first())
        profile.saveUserProfile("Updated User", "Female", "45–54")
        assertEquals("Updated User", profile.userNameFlow.first())
        assertEquals("Female", profile.userGenderFlow.first())
        assertEquals("45–54", profile.userAgeRangeFlow.first())

        val oldUserPrefs = context.userPreferencesDataStore.data.first()
        val oldOnboardingPrefs = context.onboardingDataStore.data.first()
        assertNull(oldUserPrefs[legacyName])
        assertNull(oldUserPrefs[legacyGender])
        assertNull(oldUserPrefs[legacyAge])
        assertNull(oldOnboardingPrefs[legacyName])
        assertNull(oldOnboardingPrefs[legacyGender])
        assertNull(oldOnboardingPrefs[legacyAge])
    }

    @Test
    fun profileSaveWritesOnlyDedicatedPrivateStore() = runBlocking {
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
