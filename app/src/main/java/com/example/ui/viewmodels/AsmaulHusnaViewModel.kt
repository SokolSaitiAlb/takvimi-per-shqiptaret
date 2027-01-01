package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.FavoriteEntity
import com.example.data.models.AsmaulHusnaArticleContent
import com.example.data.repository.AsmaulHusnaRepository
import com.example.data.repository.ReadingProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AsmaulHusnaViewModel(application: Application) : AndroidViewModel(application) {
    private companion object {
        const val PREFS_NAME = "allah_names_notes"
        const val LEGACY_PREFS_NAME = "allah_notes"
    }

    private val repository = AsmaulHusnaRepository(application)
    private val readingProgressRepository = ReadingProgressRepository(application)
    private val appDao = AppDatabase.getDatabase(application).appDao()

    private val _currentArticle = MutableStateFlow<AsmaulHusnaArticleContent?>(null)
    val currentArticle: StateFlow<AsmaulHusnaArticleContent?> = _currentArticle.asStateFlow()

    private val _favoritesUpdateTrigger = MutableStateFlow(0)
    val favoritesUpdateTrigger: StateFlow<Int> = _favoritesUpdateTrigger.asStateFlow()

    private val _currentNote = MutableStateFlow("")
    val currentNote: StateFlow<String> = _currentNote.asStateFlow()

    private val _isFavoriteState = MutableStateFlow(false)
    val isFavoriteState: StateFlow<Boolean> = _isFavoriteState.asStateFlow()

    private val _isPlayingAudio = MutableStateFlow(false)
    val isPlayingAudio: StateFlow<Boolean> = _isPlayingAudio.asStateFlow()

    fun loadArticle(articleId: String) {
        viewModelScope.launch {
            val article = repository.getArticle(articleId)
            _currentArticle.value = article

            val favId = "allah_names_$articleId"
            _isFavoriteState.value = appDao.isFavoriteExists(favId)

            val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
            val legacyPrefs = getApplication<Application>().getSharedPreferences(LEGACY_PREFS_NAME, android.content.Context.MODE_PRIVATE)
            _currentNote.value = prefs.getString(articleId, null)
                ?: legacyPrefs.getString(articleId, "")
                ?: ""
        }
    }

    fun saveReadingProgress(title: String, position: Int) {
        viewModelScope.launch {
            readingProgressRepository.markArticleAsRead("allah_names", title)
            readingProgressRepository.saveProgress(title, position)
        }
    }

    fun toggleFavorite(articleId: String) {
        viewModelScope.launch {
            val favId = "allah_names_$articleId"
            val existing = appDao.isFavoriteExists(favId)
            if (existing) {
                appDao.deleteFavoriteById(favId)
                _isFavoriteState.value = false
            } else {
                val article = repository.getArticle(articleId)
                if (article != null) {
                    appDao.insertFavorite(
                        FavoriteEntity(
                            id = favId,
                            type = "allah_names",
                            title = "${article.transliteration} (${article.meaning})",
                            subtitle = "library/allah_names/$articleId"
                        )
                    )
                    _isFavoriteState.value = true
                }
            }
            _favoritesUpdateTrigger.value += 1
        }
    }

    fun saveNote(articleId: String, note: String) {
        val prefs = getApplication<Application>().getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(articleId, note).apply()
        _currentNote.value = note
    }

    fun toggleAudio() {
        _isPlayingAudio.value = !_isPlayingAudio.value
    }
}
