package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.models.LibraryArticleContent
import com.example.data.models.LibraryArticleMetadata
import com.example.data.models.LibraryCategory
import com.example.data.repository.FavoritesRepository
import com.example.data.repository.LibraryRepository
import com.example.data.repository.NotesRepository
import com.example.data.repository.ReadingProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

import com.example.data.repository.RecommendationRepository

class LibraryViewModel(application: Application) : AndroidViewModel(application) {
    val repository = LibraryRepository(application)
    val favoritesRepository = FavoritesRepository(application)
    val readingProgressRepository = ReadingProgressRepository(application)
    val notesRepository = NotesRepository(application)
    val recommendationRepository = RecommendationRepository(repository)

    private val _categories = MutableStateFlow<List<LibraryCategory>>(repository.getCategories())
    val categories = _categories.asStateFlow()
    
    private val _recommendations = MutableStateFlow<List<LibraryArticleMetadata>>(emptyList())
    val recommendations = _recommendations.asStateFlow()

    init {
        _recommendations.value = recommendationRepository.getRecommendations()
    }

    private val _currentArticles = MutableStateFlow<List<LibraryArticleMetadata>>(emptyList())
    val currentArticles = _currentArticles.asStateFlow()

    private val _currentArticleContent = MutableStateFlow<LibraryArticleContent?>(null)
    val currentArticleContent = _currentArticleContent.asStateFlow()
    
    private val _favoritesUpdateTrigger = MutableStateFlow(0)
    val favoritesUpdateTrigger = _favoritesUpdateTrigger.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    fun loadArticlesForCategory(categoryId: String) {
        _currentArticles.value = repository.getArticlesInCategory(categoryId)
    }

    private val _currentNote = MutableStateFlow("")
    val currentNote = _currentNote.asStateFlow()

    fun loadArticleContent(categoryId: String, articleId: String) {
        _currentArticleContent.value = repository.getArticleContent(categoryId, articleId)
        _currentNote.value = notesRepository.getNote(articleId) ?: ""
    }

    fun saveNote(articleId: String, text: String) {
        notesRepository.saveNote(articleId, text)
        _currentNote.value = text
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }
    
    fun toggleFavorite(id: String) {
        favoritesRepository.toggleFavorite("lib_$id")
        _favoritesUpdateTrigger.value += 1
    }

    fun isFavorite(id: String): Boolean {
        return favoritesRepository.isFavorite("lib_$id")
    }

    fun saveReadingProgress(sectionTitle: String, scrollPosition: Int) {
        readingProgressRepository.lastReadSection = sectionTitle
        readingProgressRepository.lastScrollPosition = scrollPosition
    }
}
