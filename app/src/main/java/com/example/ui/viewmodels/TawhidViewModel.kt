package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.FavoriteEntity
import com.example.data.models.TawhidArticleContent
import com.example.data.repository.ReadingProgressRepository
import com.example.data.repository.TawhidRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TawhidViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = TawhidRepository(application)
    private val readingProgressRepository = ReadingProgressRepository(application)
    private val appDao = AppDatabase.getDatabase(application).appDao()

    private val _currentArticle = MutableStateFlow<TawhidArticleContent?>(null)
    val currentArticle: StateFlow<TawhidArticleContent?> = _currentArticle.asStateFlow()

    private val _favoritesUpdateTrigger = MutableStateFlow(0)
    val favoritesUpdateTrigger: StateFlow<Int> = _favoritesUpdateTrigger.asStateFlow()

    private val _currentNote = MutableStateFlow("")
    val currentNote: StateFlow<String> = _currentNote.asStateFlow()

    private val _isFavoriteState = MutableStateFlow(false)
    val isFavoriteState: StateFlow<Boolean> = _isFavoriteState.asStateFlow()

    fun loadArticle(articleId: String) {
        viewModelScope.launch {
            val article = repository.getArticle(articleId)
            _currentArticle.value = article

            val favId = "tawhid_$articleId"
            _isFavoriteState.value = appDao.isFavoriteExists(favId)

            val prefs = getApplication<Application>().getSharedPreferences("tawhid_notes", android.content.Context.MODE_PRIVATE)
            _currentNote.value = prefs.getString(articleId, "") ?: ""
        }
    }

    fun saveReadingProgress(title: String, position: Int) {
        viewModelScope.launch {
            readingProgressRepository.markArticleAsRead("tawhid", title)
            readingProgressRepository.saveProgress(title, position)
        }
    }

    fun toggleFavorite(articleId: String) {
        viewModelScope.launch {
            val favId = "tawhid_$articleId"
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
                            type = "tawhid",
                            title = article.title,
                            subtitle = "library/tawhid/$articleId"
                        )
                    )
                    _isFavoriteState.value = true
                }
            }
            _favoritesUpdateTrigger.value += 1
        }
    }

    fun saveNote(articleId: String, note: String) {
        val prefs = getApplication<Application>().getSharedPreferences("tawhid_notes", android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(articleId, note).apply()
        _currentNote.value = note
    }
}
