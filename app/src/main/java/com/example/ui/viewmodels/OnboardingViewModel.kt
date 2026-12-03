package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.datastore.OnboardingDataStore
import com.example.ui.screens.setup.theme.NavigationStyle
import com.example.ui.screens.setup.theme.OnboardingUiState
import com.example.ui.screens.setup.theme.ThemeState
import com.example.ui.screens.setup.theme.UserProfileState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OnboardingViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = OnboardingDataStore(application.applicationContext)

    private val _selectedLanguage = MutableStateFlow("Shqip (Primary)")
    val selectedLanguage: StateFlow<String> = _selectedLanguage.asStateFlow()

    private val _isFirstLaunch = MutableStateFlow(true)
    val isFirstLaunch: StateFlow<Boolean> = _isFirstLaunch.asStateFlow()

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            dataStore.isFirstLaunchFlow.collectLatest { firstLaunch ->
                _isFirstLaunch.value = firstLaunch
            }
        }
        viewModelScope.launch {
            dataStore.selectedLanguageFlow.collectLatest { lang ->
                _selectedLanguage.value = lang
            }
        }
        viewModelScope.launch {
            dataStore.primaryColorFlow.collectLatest { color ->
                _uiState.update { it.copy(themeState = it.themeState.copy(primaryColorHex = color)) }
            }
        }
        viewModelScope.launch {
            dataStore.secondaryColorFlow.collectLatest { color ->
                _uiState.update { it.copy(themeState = it.themeState.copy(secondaryColorHex = color)) }
            }
        }
        viewModelScope.launch {
            dataStore.primaryFontFlow.collectLatest { font ->
                _uiState.update { it.copy(themeState = it.themeState.copy(selectedFont = font)) }
            }
        }
        viewModelScope.launch {
            dataStore.is24HourFormatFlow.collectLatest { is24 ->
                _uiState.update { it.copy(themeState = it.themeState.copy(is24HourFormat = is24)) }
            }
        }
        viewModelScope.launch {
            dataStore.navigationStyleIdFlow.collectLatest { styleId ->
                val style = NavigationStyle.fromId(styleId)
                _uiState.update { it.copy(themeState = it.themeState.copy(navigationStyle = style)) }
            }
        }
        viewModelScope.launch {
            dataStore.userNameFlow.collectLatest { name ->
                _uiState.update { it.copy(userProfileState = it.userProfileState.copy(name = name)) }
            }
        }
        viewModelScope.launch {
            dataStore.userGenderFlow.collectLatest { gender ->
                _uiState.update { it.copy(userProfileState = it.userProfileState.copy(gender = gender)) }
            }
        }
        viewModelScope.launch {
            dataStore.userAgeRangeFlow.collectLatest { ageRange ->
                _uiState.update { it.copy(userProfileState = it.userProfileState.copy(ageRange = ageRange)) }
            }
        }
    }

    fun setLanguage(language: String) {
        _selectedLanguage.value = language
        viewModelScope.launch {
            dataStore.saveSelectedLanguage(language)
        }
    }

    fun updatePrimaryColor(hex: String) {
        _uiState.update { it.copy(themeState = it.themeState.copy(primaryColorHex = hex)) }
    }

    fun updateSecondaryColor(hex: String) {
        _uiState.update { it.copy(themeState = it.themeState.copy(secondaryColorHex = hex)) }
    }

    fun updateFont(font: String) {
        _uiState.update { it.copy(themeState = it.themeState.copy(selectedFont = font)) }
    }

    fun update24HourFormat(is24Hour: Boolean) {
        _uiState.update { it.copy(themeState = it.themeState.copy(is24HourFormat = is24Hour)) }
    }

    fun updateNavigationStyle(style: NavigationStyle) {
        _uiState.update { it.copy(themeState = it.themeState.copy(navigationStyle = style)) }
    }

    fun updateWallpaper(wallpaper: String) {
        _uiState.update { it.copy(themeState = it.themeState.copy(selectedWallpaper = wallpaper)) }
    }

    fun saveCurrentTheme(themeName: String) {
        _uiState.update { state ->
            val updatedList = state.themeState.savedThemes + themeName
            state.copy(themeState = state.themeState.copy(savedThemes = updatedList))
        }
    }

    fun updateUserName(name: String) {
        _uiState.update { it.copy(userProfileState = it.userProfileState.copy(name = name)) }
    }

    fun updateGender(gender: String) {
        _uiState.update { it.copy(userProfileState = it.userProfileState.copy(gender = gender)) }
    }

    fun updateAgeRange(ageRange: String) {
        _uiState.update { it.copy(userProfileState = it.userProfileState.copy(ageRange = ageRange)) }
    }

    suspend fun persistThemeSettings() {
        val ts = _uiState.value.themeState
        dataStore.saveThemeSettings(
            primaryColorHex = ts.primaryColorHex,
            secondaryColorHex = ts.secondaryColorHex,
            primaryFont = ts.selectedFont,
            is24HourFormat = ts.is24HourFormat,
            navigationStyleId = ts.navigationStyle.id,
            selectedWallpaper = ts.selectedWallpaper
        )
    }

    suspend fun persistUserProfile() {
        val ups = _uiState.value.userProfileState
        dataStore.saveUserProfile(
            name = ups.name,
            gender = ups.gender,
            ageRange = ups.ageRange
        )
    }

    fun saveThemeSettings() {
        viewModelScope.launch {
            persistThemeSettings()
        }
    }

    fun saveUserProfile() {
        viewModelScope.launch {
            persistUserProfile()
        }
    }

    fun completeOnboarding(onFinished: () -> Unit = {}) {
        viewModelScope.launch {
            persistThemeSettings()
            persistUserProfile()
            dataStore.setFirstLaunchCompleted()
            onFinished()
        }
    }
}
