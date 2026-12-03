package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.UserPreferencesRepository
import com.example.ui.screens.setup.theme.GenderEnum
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

class ThemeSettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UserPreferencesRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.primaryColorFlow.collectLatest { color ->
                _uiState.update { it.copy(themeState = it.themeState.copy(primaryColorHex = color)) }
            }
        }
        viewModelScope.launch {
            repository.secondaryColorFlow.collectLatest { color ->
                _uiState.update { it.copy(themeState = it.themeState.copy(secondaryColorHex = color)) }
            }
        }
        viewModelScope.launch {
            repository.primaryFontFlow.collectLatest { font ->
                _uiState.update { it.copy(themeState = it.themeState.copy(selectedFont = font)) }
            }
        }
        viewModelScope.launch {
            repository.is24HourFormatFlow.collectLatest { is24 ->
                _uiState.update { it.copy(themeState = it.themeState.copy(is24HourFormat = is24)) }
            }
        }
        viewModelScope.launch {
            repository.navigationStyleFlow.collectLatest { style ->
                _uiState.update { it.copy(themeState = it.themeState.copy(navigationStyle = style)) }
            }
        }
        viewModelScope.launch {
            repository.selectedWallpaperFlow.collectLatest { wallpaper ->
                _uiState.update { it.copy(themeState = it.themeState.copy(selectedWallpaper = wallpaper)) }
            }
        }
        viewModelScope.launch {
            repository.userNameFlow.collectLatest { name ->
                _uiState.update { it.copy(userProfileState = it.userProfileState.copy(name = name)) }
            }
        }
        viewModelScope.launch {
            repository.userGenderFlow.collectLatest { gender ->
                val genderEnum = GenderEnum.fromString(gender)
                _uiState.update { it.copy(userProfileState = it.userProfileState.copy(gender = genderEnum.displayName)) }
            }
        }
        viewModelScope.launch {
            repository.userAgeRangeFlow.collectLatest { ageRange ->
                _uiState.update { it.copy(userProfileState = it.userProfileState.copy(ageRange = ageRange)) }
            }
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

    fun saveThemeSettings() {
        viewModelScope.launch {
            val ts = _uiState.value.themeState
            repository.saveThemeSettings(
                primaryColorHex = ts.primaryColorHex,
                secondaryColorHex = ts.secondaryColorHex,
                primaryFont = ts.selectedFont,
                is24HourFormat = ts.is24HourFormat,
                navigationStyleId = ts.navigationStyle.id,
                selectedWallpaper = ts.selectedWallpaper
            )
        }
    }

    fun saveUserProfile() {
        viewModelScope.launch {
            val ups = _uiState.value.userProfileState
            repository.saveUserProfile(
                name = ups.name,
                gender = ups.gender,
                ageRange = ups.ageRange
            )
        }
    }
}
