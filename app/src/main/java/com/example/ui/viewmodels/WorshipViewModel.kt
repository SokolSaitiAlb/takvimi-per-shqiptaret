package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.models.WorshipArticleContent
import com.example.data.repository.FavoritesRepository
import com.example.data.repository.NotesRepository
import com.example.data.repository.ReadingProgressRepository
import com.example.data.repository.WorshipArticleLoader
import com.example.data.repository.WorshipRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class WorshipViewModel(application: Application) : AndroidViewModel(application) {
    private val loader = WorshipArticleLoader(application)
    private val repository = WorshipRepository(loader)
    val favoritesRepository = FavoritesRepository(application)
    val readingProgressRepository = ReadingProgressRepository(application)
    val notesRepository = NotesRepository(application)

    private val _articles = MutableStateFlow<List<WorshipArticleContent>>(emptyList())
    val articles = _articles.asStateFlow()

    private val _currentArticle = MutableStateFlow<WorshipArticleContent?>(null)
    val currentArticle = _currentArticle.asStateFlow()

    private val _currentNote = MutableStateFlow("")
    val currentNote = _currentNote.asStateFlow()
    
    private val _favoritesUpdateTrigger = MutableStateFlow(0)
    val favoritesUpdateTrigger = _favoritesUpdateTrigger.asStateFlow()

    init {
        loadAllArticles()
    }

    private fun loadAllArticles() {
        _articles.value = repository.getAllArticles()
    }

    fun loadArticle(articleId: String) {
        _currentArticle.value = repository.getArticle(articleId)
        _currentNote.value = notesRepository.getNote(articleId) ?: ""
    }

    fun saveNote(articleId: String, text: String) {
        notesRepository.saveNote(articleId, text)
        _currentNote.value = text
    }

    fun toggleFavorite(id: String) {
        favoritesRepository.toggleFavorite("worship_$id")
        _favoritesUpdateTrigger.value += 1
    }

    fun isFavorite(id: String): Boolean {
        return favoritesRepository.isFavorite("worship_$id")
    }

    fun saveReadingProgress(title: String, scrollPosition: Int) {
        readingProgressRepository.lastReadSection = title
        readingProgressRepository.lastScrollPosition = scrollPosition
    }
}
