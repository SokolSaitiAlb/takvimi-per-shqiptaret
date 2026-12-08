package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.QuranStudyPlanEntity
import com.example.data.repository.QuranStudyPlansRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuranStudyPlansUiState(
    val isLoading: Boolean = true,
    val activePlan: QuranStudyPlanEntity? = null,
    val allPlans: List<QuranStudyPlanEntity> = emptyList(),
    val showCreateDialog: Boolean = false
)

class QuranStudyPlansViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val appDao = db.appDao()
    private val repository = QuranStudyPlansRepository(appDao)

    private val _uiState = MutableStateFlow(QuranStudyPlansUiState())
    val uiState: StateFlow<QuranStudyPlansUiState> = _uiState.asStateFlow()

    init {
        observePlans()
    }

    private fun observePlans() {
        viewModelScope.launch {
            repository.getActiveStudyPlan().collect { plan ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    activePlan = plan
                )
            }
        }

        viewModelScope.launch {
            repository.getAllStudyPlans().collect { plans ->
                _uiState.value = _uiState.value.copy(allPlans = plans)
            }
        }
    }

    fun createPlan(title: String, planType: String, targetDays: Int, dailyTargetVerses: Int) {
        viewModelScope.launch {
            repository.createStudyPlan(title, planType, targetDays, dailyTargetVerses)
        }
    }
}
