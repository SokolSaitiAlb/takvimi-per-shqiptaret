package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.FavoriteEntity
import com.example.data.models.AqidahArticleContent
import com.example.data.repository.AqidahRepository
import com.example.data.repository.ReadingProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AqidahViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AqidahRepository(application)
    private val readingProgressRepository = ReadingProgressRepository(application)
    private val appDao = AppDatabase.getDatabase(application).appDao()

    private val _currentArticle = MutableStateFlow<AqidahArticleContent?>(null)
    val currentArticle: StateFlow<AqidahArticleContent?> = _currentArticle.asStateFlow()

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

            val favId = "aqidah_$articleId"
            _isFavoriteState.value = appDao.isFavoriteExists(favId)

            val prefs = getApplication<Application>().getSharedPreferences("aqidah_notes", android.content.Context.MODE_PRIVATE)
            _currentNote.value = prefs.getString(articleId, "") ?: ""
        }
    }

    fun saveReadingProgress(title: String, position: Int) {
        viewModelScope.launch {
            readingProgressRepository.markArticleAsRead("aqidah", title)
            readingProgressRepository.saveProgress(title, position)
        }
    }

    fun toggleFavorite(articleId: String) {
        viewModelScope.launch {
            val favId = "aqidah_$articleId"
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
                            type = "aqidah",
                            title = article.title,
                            subtitle = "library/aqidah/$articleId"
                        )
                    )
                    _isFavoriteState.value = true
                }
            }
            _favoritesUpdateTrigger.value += 1
        }
    }

    fun saveNote(articleId: String, note: String) {
        val prefs = getApplication<Application>().getSharedPreferences("aqidah_notes", android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(articleId, note).apply()
        _currentNote.value = note
    }
}
