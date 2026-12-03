package com.example.ui.viewmodels

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.ThemePreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ThemeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ThemePreferencesRepository(application)

    val primaryColor: StateFlow<Color> = repository.primaryColorFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemePreferencesRepository.DEFAULT_PRIMARY_COLOR
        )

    val accentColor: StateFlow<Color> = repository.accentColorFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemePreferencesRepository.DEFAULT_ACCENT_COLOR
        )

    fun updatePrimaryColor(colorHex: String) {
        viewModelScope.launch {
            repository.updatePrimaryColor(colorHex)
        }
    }

    fun updateAccentColor(colorHex: String) {
        viewModelScope.launch {
            repository.updateAccentColor(colorHex)
        }
    }
}
