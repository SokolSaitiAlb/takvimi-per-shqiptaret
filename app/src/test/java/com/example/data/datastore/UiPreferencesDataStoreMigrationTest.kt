package com.example.data.datastore

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.core.app.ApplicationProvider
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UiPreferencesDataStoreMigrationTest {
    private lateinit var context: Application
    private lateinit var scope: CoroutineScope
    private val language = stringPreferencesKey("selected_language")
    private val primaryColor = stringPreferencesKey("primary_color")
    private val primaryFont = stringPreferencesKey("primary_font")
    private val privateName = stringPreferencesKey("user_name")

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    @After
    fun tearDown() { scope.cancel() }

    private fun store(label: String): DataStore<Preferences> {
        val file = File(context.cacheDir, "ui-migration-${label}-${System.nanoTime()}.preferences_pb")
        return PreferenceDataStoreFactory.create(scope = scope, produceFile = { file })
    }

    @Test
    fun migratesUiSettingsAndLanguageButLeavesPrivateProfileKeysUntouched() = runBlocking {
        val legacyUser = store("user")
        val legacyOnboarding = store("onboarding")
        legacyUser.edit {
            it[primaryColor] = "#123456"
            it[primaryFont] = "Montserrat"
            it[privateName] = "Private Name"
        }
        legacyOnboarding.edit {
            it[language] = "Shqip"
            it[primaryColor] = "#abcdef"
            it[privateName] = "Private Name"
        }
        val destinationFile = File(context.cacheDir, "ui-destination-${System.nanoTime()}.preferences_pb")
        val destination = PreferenceDataStoreFactory.create(
            migrations = listOf(UiPreferencesDataMigration(legacyUser, legacyOnboarding)),
            scope = scope,
            produceFile = { destinationFile }
        )
        val migrated = destination.data.first()
        assertEquals("Shqip", migrated[UiPreferencesDataStore.SELECTED_LANGUAGE])
        assertEquals("#abcdef", migrated[UiPreferencesDataStore.PRIMARY_COLOR])
        assertEquals("Montserrat", migrated[UiPreferencesDataStore.PRIMARY_FONT])
        assertTrue(migrated[UiPreferencesDataStore.MIGRATION_COMPLETE] == true)

        val oldUser = legacyUser.data.first()
        val oldOnboarding = legacyOnboarding.data.first()
        assertFalse(oldUser.contains(primaryColor))
        assertFalse(oldUser.contains(primaryFont))
        assertFalse(oldOnboarding.contains(language))
        assertFalse(oldOnboarding.contains(primaryColor))
        assertNotNull(oldUser[privateName])
        assertNotNull(oldOnboarding[privateName])
    }
}
