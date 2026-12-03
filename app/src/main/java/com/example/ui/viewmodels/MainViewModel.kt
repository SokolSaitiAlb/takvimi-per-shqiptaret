package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.UserPreferencesRepository
import com.example.ui.screens.setup.theme.NavigationStyle
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = UserPreferencesRepository(application)

    val navigationStyle: StateFlow<NavigationStyle> = repository.navigationStyleFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = NavigationStyle.DEFAULT
        )

    fun updateNavigationStyle(style: NavigationStyle) {
        viewModelScope.launch {
            repository.saveNavigationStyle(style.id)
        }
    }
}
