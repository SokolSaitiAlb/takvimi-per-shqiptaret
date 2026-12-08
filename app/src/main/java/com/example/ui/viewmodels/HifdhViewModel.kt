package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.HifdhVerseEntity
import com.example.data.repository.QuranHifdhRepository
import com.example.data.repository.RevisionRecommendations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HifdhUiState(
    val isLoading: Boolean = true,
    val allVerses: List<HifdhVerseEntity> = emptyList(),
    val recommendations: RevisionRecommendations = RevisionRecommendations(),
    val selectedSurahNumber: Int = 1,
    val totalMemorizedVerses: Int = 0,
    val totalLearningVerses: Int = 0,
    val totalNeedsReviewVerses: Int = 0,
    val totalMasteredVerses: Int = 0,
    val overallProgressPercentage: Float = 0f,
    val activeTab: Int = 0 // 0: Overall, 1: Revision Algorithm, 2: Per Surah
)

class HifdhViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val appDao = db.appDao()
    private val repository = QuranHifdhRepository(appDao)

    private val _uiState = MutableStateFlow(HifdhUiState())
    val uiState: StateFlow<HifdhUiState> = _uiState.asStateFlow()

    init {
        observeData()
    }

    private fun observeData() {
        viewModelScope.launch {
            repository.getAllHifdhVerses().collect { verses ->
                val memorized = verses.count { it.status == "MEMORIZED" }
                val learning = verses.count { it.status == "LEARNING" }
                val needsRev = verses.count { it.status == "NEEDS_REVIEW" }
                val mastered = verses.count { it.status == "MASTERED" }
                val totalCompleted = memorized + mastered
                val pct = (totalCompleted.toFloat() / 6236f) * 100f

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    allVerses = verses,
                    totalMemorizedVerses = memorized,
                    totalLearningVerses = learning,
                    totalNeedsReviewVerses = needsRev,
                    totalMasteredVerses = mastered,
                    overallProgressPercentage = pct
                )
            }
        }

        viewModelScope.launch {
            repository.getRevisionRecommendationsFlow().collect { recs ->
                _uiState.value = _uiState.value.copy(recommendations = recs)
            }
        }
    }

    fun updateVerseStatus(surahNumber: Int, verseNumber: Int, newStatus: String, wasCorrect: Boolean = true) {
        viewModelScope.launch {
            repository.updateVerseStatus(surahNumber, verseNumber, newStatus, wasCorrect)
        }
    }

    fun setActiveTab(tab: Int) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun setSelectedSurah(surahNum: Int) {
        _uiState.value = _uiState.value.copy(selectedSurahNumber = surahNum)
    }
}
