package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.FavoriteEntity
import com.example.data.models.ProphetArticleContent
import com.example.data.repository.ProphetsRepository
import com.example.data.repository.ReadingProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ProphetsViewModel(application: Application) : AndroidViewModel(application) {
    private val prophetsRepository = ProphetsRepository(application)
    private val readingProgressRepository = ReadingProgressRepository(application)
    private val appDao = AppDatabase.getDatabase(application).appDao()

    private val _currentArticle = MutableStateFlow<ProphetArticleContent?>(null)
    val currentArticle: StateFlow<ProphetArticleContent?> = _currentArticle.asStateFlow()

    private val _favoritesUpdateTrigger = MutableStateFlow(0)
    val favoritesUpdateTrigger: StateFlow<Int> = _favoritesUpdateTrigger.asStateFlow()

    private val _currentNote = MutableStateFlow("")
    val currentNote = _currentNote.asStateFlow()

    private val _isFavoriteState = MutableStateFlow(false)
    val isFavoriteState: StateFlow<Boolean> = _isFavoriteState.asStateFlow()

    fun loadArticle(articleId: String) {
        viewModelScope.launch {
            val article = prophetsRepository.getArticle(articleId)
            _currentArticle.value = article
            
            _isFavoriteState.value = appDao.isFavoriteExists("prophets_$articleId")

            val prefs = getApplication<Application>().getSharedPreferences("prophets_notes", android.content.Context.MODE_PRIVATE)
            _currentNote.value = prefs.getString(articleId, "") ?: ""
        }
    }

    fun saveReadingProgress(title: String, position: Int) {
        viewModelScope.launch {
            readingProgressRepository.markArticleAsRead("prophets", title)
            readingProgressRepository.saveProgress(title, position)
        }
    }

    fun isFavorite(articleId: String): Boolean {
        return _isFavoriteState.value
    }

    fun toggleFavorite(articleId: String) {
        viewModelScope.launch {
            val favId = "prophets_$articleId"
            val existing = appDao.isFavoriteExists(favId)
            if (existing) {
                appDao.deleteFavoriteById(favId)
                _isFavoriteState.value = false
            } else {
                val article = prophetsRepository.getArticle(articleId)
                if (article != null) {
                    appDao.insertFavorite(
                        FavoriteEntity(
                            id = favId,
                            type = "prophets",
                            title = article.name,
                            subtitle = "library/prophets/$articleId"
                        )
                    )
                    _isFavoriteState.value = true
                }
            }
            _favoritesUpdateTrigger.value += 1
        }
    }

    fun saveNote(articleId: String, note: String) {
        val prefs = getApplication<Application>().getSharedPreferences("prophets_notes", android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(articleId, note).apply()
        _currentNote.value = note
    }
}
