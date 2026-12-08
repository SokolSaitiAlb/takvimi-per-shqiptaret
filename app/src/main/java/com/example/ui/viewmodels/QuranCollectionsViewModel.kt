package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.CollectionItemEntity
import com.example.data.database.QuranCollectionEntity
import com.example.data.repository.QuranCollectionsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuranCollectionsUiState(
    val isLoading: Boolean = true,
    val collections: List<QuranCollectionEntity> = emptyList(),
    val activeCollection: QuranCollectionEntity? = null,
    val activeCollectionItems: List<CollectionItemEntity> = emptyList(),
    val showCreateDialog: Boolean = false
)

class QuranCollectionsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val appDao = db.appDao()
    private val repository = QuranCollectionsRepository(appDao)

    private val _uiState = MutableStateFlow(QuranCollectionsUiState())
    val uiState: StateFlow<QuranCollectionsUiState> = _uiState.asStateFlow()

    init {
        observeCollections()
    }

    private fun observeCollections() {
        viewModelScope.launch {
            repository.getAllCollections().collect { cols ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    collections = cols
                )
            }
        }
    }

    fun selectCollection(col: QuranCollectionEntity) {
        _uiState.value = _uiState.value.copy(activeCollection = col)
        viewModelScope.launch {
            repository.getCollectionItems(col.id).collect { items ->
                _uiState.value = _uiState.value.copy(activeCollectionItems = items)
            }
        }
    }

    fun createCollection(name: String, description: String, colorHex: String, iconName: String) {
        viewModelScope.launch {
            repository.createCollection(name, description, colorHex, iconName)
        }
    }

    fun deleteCollection(id: String) {
        viewModelScope.launch {
            repository.deleteCollection(id)
        }
    }

    fun addVerseToCollection(collectionId: String, surahNumber: Int, verseNumber: Int) {
        viewModelScope.launch {
            repository.addVerseToCollection(collectionId, surahNumber, verseNumber)
        }
    }

    fun removeVerseFromCollection(collectionId: String, surahNumber: Int, verseNumber: Int) {
        viewModelScope.launch {
            repository.removeVerseFromCollection(collectionId, surahNumber, verseNumber)
        }
    }
}
