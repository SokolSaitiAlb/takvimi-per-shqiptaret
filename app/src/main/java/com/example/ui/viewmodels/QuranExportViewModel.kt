package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.repository.QuranExportRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuranExportUiState(
    val isExporting: Boolean = false,
    val selectedFormat: String = "JSON", // "JSON", "TXT", "MARKDOWN"
    val exportContent: String = "",
    val isCopied: Boolean = false
)

class QuranExportViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val appDao = db.appDao()
    private val repository = QuranExportRepository(appDao)

    private val _uiState = MutableStateFlow(QuranExportUiState())
    val uiState: StateFlow<QuranExportUiState> = _uiState.asStateFlow()

    init {
        generateExport()
    }

    fun setFormat(format: String) {
        _uiState.value = _uiState.value.copy(selectedFormat = format)
        generateExport()
    }

    fun generateExport() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isExporting = true)
            val format = _uiState.value.selectedFormat
            val content = when (format) {
                "TXT" -> repository.generateExportTxt()
                "MARKDOWN" -> repository.generateExportMarkdown()
                else -> repository.generateExportJson()
            }
            _uiState.value = _uiState.value.copy(
                isExporting = false,
                exportContent = content
            )
        }
    }
}
