package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.models.EventsArticleContent
import com.example.data.repository.EventsRepository
import com.example.data.repository.ReadingProgressRepository
import com.example.data.database.AppDatabase
import com.example.data.database.FavoriteEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EventsViewModel(application: Application) : AndroidViewModel(application) {
    private val eventsRepository = EventsRepository(application)
    private val readingProgressRepository = ReadingProgressRepository(application)
    private val appDao = AppDatabase.getDatabase(application).appDao()

    private val _currentArticle = MutableStateFlow<EventsArticleContent?>(null)
    val currentArticle: StateFlow<EventsArticleContent?> = _currentArticle.asStateFlow()

    private val _favoritesUpdateTrigger = MutableStateFlow(0)
    val favoritesUpdateTrigger = _favoritesUpdateTrigger.asStateFlow()

    private val _currentNote = MutableStateFlow("")
    val currentNote = _currentNote.asStateFlow()

    private val _isFavoriteState = MutableStateFlow(false)
    val isFavoriteState: StateFlow<Boolean> = _isFavoriteState.asStateFlow()

    fun loadArticle(articleId: String) {
        viewModelScope.launch {
            val article = eventsRepository.getArticle(articleId)
            _currentArticle.value = article
            
            _isFavoriteState.value = appDao.isFavoriteExists("events_$articleId")

            val prefs = getApplication<Application>().getSharedPreferences("events_notes", android.content.Context.MODE_PRIVATE)
            _currentNote.value = prefs.getString(articleId, "") ?: ""
        }
    }

    fun saveReadingProgress(title: String, scrollPosition: Int) {
        viewModelScope.launch {
            readingProgressRepository.markArticleAsRead("events", title)
            readingProgressRepository.saveProgress(title, scrollPosition)
        }
    }

    fun isFavorite(articleId: String): Boolean {
        return _isFavoriteState.value
    }

    fun toggleFavorite(articleId: String) {
        viewModelScope.launch {
            val favId = "events_$articleId"
            val existing = appDao.isFavoriteExists(favId)
            if (existing) {
                appDao.deleteFavoriteById(favId)
                _isFavoriteState.value = false
            } else {
                val article = eventsRepository.getArticle(articleId)
                if (article != null) {
                    appDao.insertFavorite(
                        FavoriteEntity(
                            id = favId,
                            title = article.title,
                            type = "Ngjarje Islame",
                            subtitle = "library/events/$articleId"
                        )
                    )
                    _isFavoriteState.value = true
                }
            }
            _favoritesUpdateTrigger.value += 1
        }
    }

    fun saveNote(articleId: String, note: String) {
        _currentNote.value = note
        val prefs = getApplication<Application>().getSharedPreferences("events_notes", android.content.Context.MODE_PRIVATE)
        prefs.edit().putString(articleId, note).apply()
    }
}
