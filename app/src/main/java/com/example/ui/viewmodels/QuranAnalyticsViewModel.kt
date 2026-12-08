package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.repository.AnalyticsSummary
import com.example.data.repository.QuranAnalyticsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuranAnalyticsUiState(
    val isLoading: Boolean = true,
    val summary: AnalyticsSummary = AnalyticsSummary(),
    val selectedTimeframe: String = "WEEKLY" // "DAILY", "WEEKLY", "MONTHLY", "YEARLY"
)

class QuranAnalyticsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val appDao = db.appDao()
    private val repository = QuranAnalyticsRepository(appDao)

    private val _uiState = MutableStateFlow(QuranAnalyticsUiState())
    val uiState: StateFlow<QuranAnalyticsUiState> = _uiState.asStateFlow()

    init {
        observeAnalytics()
    }

    private fun observeAnalytics() {
        viewModelScope.launch {
            repository.getAnalyticsSummaryFlow().collect { summary ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    summary = summary
                )
            }
        }
    }

    fun setTimeframe(timeframe: String) {
        _uiState.value = _uiState.value.copy(selectedTimeframe = timeframe)
    }

    fun logSession(sessionType: String, versesCount: Int, durationMs: Long) {
        viewModelScope.launch {
            repository.logSession(sessionType, versesCount, durationMs)
        }
    }
}
