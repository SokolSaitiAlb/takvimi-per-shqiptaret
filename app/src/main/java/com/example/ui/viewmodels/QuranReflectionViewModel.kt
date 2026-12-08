package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.QuranReflectionEntity
import com.example.data.repository.QuranReflectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuranReflectionUiState(
    val isLoading: Boolean = true,
    val reflections: List<QuranReflectionEntity> = emptyList(),
    val filteredReflections: List<QuranReflectionEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedMoodFilter: String? = null,
    val selectedTagFilter: String? = null,
    val showAddDialog: Boolean = false,
    val targetSurah: Int = 1,
    val targetVerse: Int = 1
)

class QuranReflectionViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val appDao = db.appDao()
    private val repository = QuranReflectionRepository(appDao)

    private val _uiState = MutableStateFlow(QuranReflectionUiState())
    val uiState: StateFlow<QuranReflectionUiState> = _uiState.asStateFlow()

    init {
        observeReflections()
    }

    private fun observeReflections() {
        viewModelScope.launch {
            repository.getAllReflections().collect { list ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    reflections = list
                )
                applyFilters()
            }
        }
    }

    fun search(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        applyFilters()
    }

    fun setMoodFilter(mood: String?) {
        _uiState.value = _uiState.value.copy(selectedMoodFilter = mood)
        applyFilters()
    }

    private fun applyFilters() {
        val all = _uiState.value.reflections
        val q = _uiState.value.searchQuery.trim().lowercase()
        val m = _uiState.value.selectedMoodFilter

        val filtered = all.filter { ref ->
            val matchesQuery = q.isEmpty() || ref.reflectionText.lowercase().contains(q) || ref.tagsCsv.lowercase().contains(q)
            val matchesMood = m == null || ref.mood == m
            matchesQuery && matchesMood
        }

        _uiState.value = _uiState.value.copy(filteredReflections = filtered)
    }

    fun saveReflection(surahNumber: Int, verseNumber: Int, text: String, mood: String, tags: List<String>, isFavorite: Boolean = false) {
        viewModelScope.launch {
            repository.saveReflection(surahNumber, verseNumber, text, mood, tags, isFavorite)
        }
    }

    fun deleteReflection(id: String) {
        viewModelScope.launch {
            repository.deleteReflection(id)
        }
    }
}
