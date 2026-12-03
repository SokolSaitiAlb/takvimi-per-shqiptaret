package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.repository.BackupRestoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class BackupRestoreViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = BackupRestoreRepository(AppDatabase.getDatabase(application), application)

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    private val _exportContent = MutableStateFlow<String?>(null)
    val exportContent: StateFlow<String?> = _exportContent.asStateFlow()

    fun generateJsonBackup() {
        viewModelScope.launch {
            val json = repository.createJsonBackup()
            _exportContent.value = json
            _backupStatus.value = "Kopja rezervë u krijua me sukses! Sasia: ${json.length} karaktere."
        }
    }

    fun generateMarkdownExport() {
        viewModelScope.launch {
            val md = repository.exportMarkdown()
            _exportContent.value = md
            _backupStatus.value = "Eksporti në Markdown u përgatit me sukses."
        }
    }

    fun generateCsvExport() {
        viewModelScope.launch {
            val csv = repository.exportCsv()
            _exportContent.value = csv
            _backupStatus.value = "Eksporti në CSV u përgatit me sukses."
        }
    }

    fun restoreBackup(json: String) {
        viewModelScope.launch {
            val success = repository.restoreFromJson(json)
            if (success) {
                _backupStatus.value = "Rikthimi i të dhënave u krye me sukses!"
            } else {
                _backupStatus.value = "Gabim gjatë leximit të skedarit të kopjes rezervë!"
            }
        }
    }

    fun clearStatus() {
        _backupStatus.value = null
    }
}
