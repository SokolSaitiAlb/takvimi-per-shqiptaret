package com.example.data.repository

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.ui.graphics.Color
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.datastore.OnboardingDataStore
import com.example.ui.screens.setup.theme.NavigationStyle
import com.example.ui.viewmodels.AsmaulHusnaViewModel
import com.example.ui.viewmodels.OnboardingViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PreferencesAndNotesPersistenceTest {

    private lateinit var application: Application

    @Before
    fun setUp() = runBlocking {
        application = ApplicationProvider.getApplicationContext()
        application.getSharedPreferences("allah_names_notes", Context.MODE_PRIVATE).edit().clear().commit()
        application.getSharedPreferences("allah_notes", Context.MODE_PRIVATE).edit().clear().commit()
        application.userPreferencesDataStore.edit { it.clear() }
        AppDatabase.resetForTesting(application)
    }

    @After
    fun tearDown() {
        AppDatabase.resetForTesting(application)
    }

    @Test
    fun onboardingThemeAndProfileSurviveRestartAndReachThemeRepository() = runBlocking {
        val onboarding = OnboardingViewModel(application)
        onboarding.updatePrimaryColor("#0A192F")
        onboarding.updateSecondaryColor("#00A86B")
        onboarding.updateFont("Amiri")
        onboarding.update24HourFormat(false)
        onboarding.updateNavigationStyle(NavigationStyle.CIRCULAR_FLOATED)
        onboarding.updateWallpaper("Night Mosque")
        onboarding.updateUserName("Arben")
        onboarding.updateGender("Female")
        onboarding.updateAgeRange("35–44")

        onboarding.persistThemeSettings()
        onboarding.persistUserProfile()

        val recreatedPreferences = UserPreferencesRepository(application)
        assertEquals("#0A192F", recreatedPreferences.primaryColorFlow.first())
        assertEquals("#00A86B", recreatedPreferences.secondaryColorFlow.first())
        assertEquals("Amiri", recreatedPreferences.primaryFontFlow.first())
        assertEquals(false, recreatedPreferences.is24HourFormatFlow.first())
        assertEquals(NavigationStyle.CIRCULAR_FLOATED, recreatedPreferences.navigationStyleFlow.first())
        assertEquals("Night Mosque", recreatedPreferences.selectedWallpaperFlow.first())
        assertEquals("Arben", recreatedPreferences.userNameFlow.first())
        assertEquals("Female", recreatedPreferences.userGenderFlow.first())
        assertEquals("35–44", recreatedPreferences.userAgeRangeFlow.first())

        val recreatedOnboardingStore = OnboardingDataStore(application)
        assertEquals("#0A192F", recreatedOnboardingStore.primaryColorFlow.first())
        assertEquals("#00A86B", recreatedOnboardingStore.secondaryColorFlow.first())
        assertEquals("Amiri", recreatedOnboardingStore.primaryFontFlow.first())
        assertEquals(false, recreatedOnboardingStore.is24HourFormatFlow.first())
        assertEquals("circular_floated", recreatedOnboardingStore.navigationStyleIdFlow.first())
        assertEquals("Night Mosque", recreatedOnboardingStore.selectedWallpaperFlow.first())
        assertEquals("Arben", recreatedOnboardingStore.userNameFlow.first())

        val recreatedThemeRepository = ThemePreferencesRepository(application)
        assertEquals(Color(0xFF0A192F), recreatedThemeRepository.primaryColorFlow.first())
        assertEquals(Color(0xFF00A86B), recreatedThemeRepository.accentColorFlow.first())
    }

    @Test
    fun savingNavigationStyleDoesNotOverwriteThemeOrProfile() = runBlocking {
        val repository = UserPreferencesRepository(application)
        repository.saveThemeSettings(
            primaryColorHex = "#0A192F",
            secondaryColorHex = "#00A86B",
            primaryFont = "Amiri",
            is24HourFormat = false,
            navigationStyleId = NavigationStyle.FLOATED.id,
            selectedWallpaper = "Night Mosque"
        )
        repository.saveUserProfile("Arben", "Female", "35–44")

        repository.saveNavigationStyle(NavigationStyle.CIRCULAR_FLOATED.id)

        val onboardingStore = OnboardingDataStore(application)
        assertEquals("#0A192F", onboardingStore.primaryColorFlow.first())
        assertEquals("#00A86B", onboardingStore.secondaryColorFlow.first())
        assertEquals("Amiri", onboardingStore.primaryFontFlow.first())
        assertEquals(false, onboardingStore.is24HourFormatFlow.first())
        assertEquals("Night Mosque", onboardingStore.selectedWallpaperFlow.first())
        assertEquals("Arben", onboardingStore.userNameFlow.first())
        assertEquals("Female", onboardingStore.userGenderFlow.first())
        assertEquals("35–44", onboardingStore.userAgeRangeFlow.first())

        val recreated = UserPreferencesRepository(application)
        assertEquals(NavigationStyle.CIRCULAR_FLOATED, recreated.navigationStyleFlow.first())
        assertEquals("#0A192F", recreated.primaryColorFlow.first())
        assertEquals("Arben", recreated.userNameFlow.first())
    }

    @Test
    fun themeRepositoryUpdatesSyncToOnboardingStoreAndReadOnboardingFallback() = runBlocking {
        val themeRepository = ThemePreferencesRepository(application)
        themeRepository.updatePrimaryColor("#123456")
        themeRepository.updateAccentColor("#ABCDEF")

        val onboardingStore = OnboardingDataStore(application)
        assertEquals("#123456", onboardingStore.primaryColorFlow.first())
        assertEquals("#ABCDEF", onboardingStore.secondaryColorFlow.first())

        // Simulate legacy onboarding-only data after clearing the primary store.
        application.userPreferencesDataStore.edit { it.clear() }
        onboardingStore.saveThemeSettings(
            primaryColorHex = "#2D0B16",
            secondaryColorHex = "#FFC107",
            primaryFont = "Roboto",
            is24HourFormat = true,
            navigationStyleId = NavigationStyle.NO_LABEL.id,
            selectedWallpaper = "Gold Arabesque"
        )

        val recreatedTheme = ThemePreferencesRepository(application)
        assertEquals(Color(0xFF2D0B16), recreatedTheme.primaryColorFlow.first())
        assertEquals(Color(0xFFFFC107), recreatedTheme.accentColorFlow.first())

        val preferences = UserPreferencesRepository(application)
        assertEquals("#2D0B16", preferences.primaryColorFlow.first())
        assertEquals("#FFC107", preferences.secondaryColorFlow.first())
        assertEquals("Roboto", preferences.primaryFontFlow.first())
        assertEquals("Gold Arabesque", preferences.selectedWallpaperFlow.first())
        assertEquals(NavigationStyle.NO_LABEL, preferences.navigationStyleFlow.first())
    }

    @Test
    fun asmaulHusnaNoteIsSavedAndReloadedWithLegacyFallback() {
        val viewModel = AsmaulHusnaViewModel(application)
        viewModel.saveNote("ad_darr", "Shenim i ri")

        val saved = application.getSharedPreferences("allah_names_notes", Context.MODE_PRIVATE)
            .getString("ad_darr", null)
        assertEquals("Shenim i ri", saved)

        val reloaded = AsmaulHusnaViewModel(application)
        reloaded.loadArticle("ad_darr")
        awaitNote(reloaded, "Shenim i ri")

        application.getSharedPreferences("allah_notes", Context.MODE_PRIVATE)
            .edit()
            .putString("al_adl", "Shenim i vjetër")
            .commit()
        val legacyLoaded = AsmaulHusnaViewModel(application)
        legacyLoaded.loadArticle("al_adl")
        awaitNote(legacyLoaded, "Shenim i vjetër")
    }

    private fun awaitNote(viewModel: AsmaulHusnaViewModel, expected: String) {
        val deadline = System.currentTimeMillis() + 5_000L
        while (System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (viewModel.currentNote.value == expected) return
            Thread.sleep(20)
        }
        fail("Expected note '$expected' but was '${viewModel.currentNote.value}'")
    }
}
