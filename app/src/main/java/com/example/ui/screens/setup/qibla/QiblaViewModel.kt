package com.example.ui.screens.setup.qibla

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.QiblaPreferencesRepository
import com.example.data.repository.QiblaRepository
import com.example.sensors.CompassEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class QiblaUiState(
    val selectedStyleIndex: Int = 0,
    val selectedStyle: QiblaStyle = QiblaStyle.ModernMinimalist,
    val headingAngle: Float = 0f,
    val qiblaBearing: Float = 137f, // Kaaba direction relative to North
    val isSaved: Boolean = false
)

class QiblaViewModel(application: Application) : AndroidViewModel(application) {

    private val qiblaRepository = QiblaRepository(application.applicationContext)
    private val preferencesRepository = QiblaPreferencesRepository(application.applicationContext)

    private val _selectedStyle = MutableStateFlow<QiblaStyle>(QiblaStyle.ModernMinimalist)
    val selectedStyle: StateFlow<QiblaStyle> = _selectedStyle.asStateFlow()

    private val _currentHeading = MutableStateFlow(0f)
    val currentHeading: StateFlow<Float> = _currentHeading.asStateFlow()

    private val _qiblaBearing = MutableStateFlow(137f)
    val qiblaBearing: StateFlow<Float> = _qiblaBearing.asStateFlow()

    private val _uiState = MutableStateFlow(QiblaUiState())
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()

    init {
        // Load initial persisted style from DataStore
        viewModelScope.launch {
            preferencesRepository.selectedStyle.collect { style ->
                _selectedStyle.value = style
                _uiState.update { it.copy(selectedStyleIndex = style.index, selectedStyle = style) }
            }
        }

        // Start simulated smooth live heading rotation loop for preview animation
        viewModelScope.launch {
            var angle = 0f
            var direction = 1f
            while (true) {
                delay(30)
                // Gentle realistic compass sway animation (+/- 35 degrees oscillation)
                angle += direction * 0.4f
                if (angle > 35f) direction = -1f
                if (angle < -35f) direction = 1f
                val nextHeading = (angle + 360f) % 360f
                _currentHeading.value = nextHeading
                _uiState.update { it.copy(headingAngle = nextHeading) }
            }
        }
    }

    fun updateSelectedStyle(style: QiblaStyle) {
        _selectedStyle.value = style
        _uiState.update {
            it.copy(selectedStyleIndex = style.index, selectedStyle = style)
        }
        viewModelScope.launch {
            preferencesRepository.saveSelectedStyle(style)
        }
    }

    fun selectStyle(index: Int) {
        val style = QiblaStyle.fromIndex(index)
        updateSelectedStyle(style)
    }

    fun updateHeading(heading: Float) {
        _currentHeading.value = heading
        _uiState.update { it.copy(headingAngle = heading) }
    }

    fun updateQiblaBearing(bearing: Float) {
        _qiblaBearing.value = bearing
        _uiState.update { it.copy(qiblaBearing = bearing) }
    }

    fun confirmSetup(onCompleted: () -> Unit = {}) {
        viewModelScope.launch {
            preferencesRepository.saveSelectedStyle(_selectedStyle.value)
            _uiState.update { it.copy(isSaved = true) }
            onCompleted()
        }
    }
}

