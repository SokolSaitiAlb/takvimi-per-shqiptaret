package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.DailyPrayerState
import com.example.data.models.PrayerStatus
import com.example.data.models.PrayerType
import com.example.data.models.PrayerUiState
import com.example.data.repository.PrayerTrackerRepository
import com.example.engine.EngineLocator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class PrayerTrackerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = PrayerTrackerRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(PrayerUiState())
    val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

    // Personal daily tracking must key off the canonical prayer timezone, never the device-default clock.
    private val zoneId: ZoneId = EngineLocator.getPrayerEngine(application).getEffectiveZoneId()
    private var currentDateStr: String = LocalDate.now(zoneId).toString()

    init {
        loadPrayerData(currentDateStr)
    }

    fun selectDate(dateStr: String) {
        currentDateStr = dateStr
        loadPrayerData(dateStr)
    }

    fun initializeForDate(dateStr: String) {
        selectDate(dateStr)
    }

    private fun loadPrayerData(dateStr: String) {
        viewModelScope.launch {
            repository.getPrayerStateForDate(dateStr).collectLatest { dailyState ->
                _uiState.update { currentState ->
                    currentState.copy(
                        dailyPrayerState = dailyState,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun onPrayerNodeClicked(prayerType: PrayerType) {
        _uiState.update { currentState ->
            currentState.copy(
                selectedPrayerForDialog = prayerType,
                isDialogVisible = true,
                dailyPrayerState = currentState.dailyPrayerState.copy(
                    activePrayer = prayerType
                )
            )
        }
    }

    fun updatePrayerStatus(status: PrayerStatus) {
        val selectedPrayer = _uiState.value.selectedPrayerForDialog ?: return
        viewModelScope.launch {
            repository.updatePrayerStatus(currentDateStr, selectedPrayer, status)
            dismissDialog()
        }
    }

    fun dismissDialog() {
        _uiState.update { currentState ->
            currentState.copy(
                selectedPrayerForDialog = null,
                isDialogVisible = false
            )
        }
    }

    fun setActivePrayer(prayerType: PrayerType) {
        _uiState.update { currentState ->
            currentState.copy(
                dailyPrayerState = currentState.dailyPrayerState.copy(
                    activePrayer = prayerType
                )
            )
        }
    }
}
