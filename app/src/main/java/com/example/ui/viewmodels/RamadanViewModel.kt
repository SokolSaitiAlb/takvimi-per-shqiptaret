package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.data.models.*
import com.example.data.repository.FavoritesRepository
import com.example.data.repository.RamadanRepository
import com.example.data.repository.ReadingProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class RamadanViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RamadanRepository(application)
    val favoritesRepository = FavoritesRepository(application)
    val readingProgressRepository = ReadingProgressRepository(application)
    
    val metadata = repository.getMetadata()
    
    private val _history = MutableStateFlow(repository.getHistory())
    val history = _history.asStateFlow()
    
    private val _sunnahs = MutableStateFlow(repository.getSunnahs())
    val sunnahs = _sunnahs.asStateFlow()
    
    private val _faqs = MutableStateFlow(repository.getFaqs())
    val faqs = _faqs.asStateFlow()
    
    private val _hadiths = MutableStateFlow(repository.getHadiths())
    val hadiths = _hadiths.asStateFlow()
    
    private val _ayahs = MutableStateFlow(repository.getAyahs())
    val ayahs = _ayahs.asStateFlow()
    
    private val _dhikrs = MutableStateFlow(repository.getDhikr())
    val dhikrs = _dhikrs.asStateFlow()
    
    private val _duas = MutableStateFlow(repository.getDuas())
    val duas = _duas.asStateFlow()
    
    private val _timeline = MutableStateFlow(repository.getTimeline())
    val timeline = _timeline.asStateFlow()
    
    private val _itikaf = MutableStateFlow(repository.getItikaf())
    val itikaf = _itikaf.asStateFlow()
    
    private val _zakat = MutableStateFlow(repository.getZakat())
    val zakat = _zakat.asStateFlow()
    
    private val _laylatulQadr = MutableStateFlow(repository.getLaylatulQadr())
    val laylatulQadr = _laylatulQadr.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _favoritesUpdateTrigger = MutableStateFlow(0)
    val favoritesUpdateTrigger = _favoritesUpdateTrigger.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(id: String) {
        favoritesRepository.toggleFavorite(id)
        _favoritesUpdateTrigger.value += 1
    }

    fun isFavorite(id: String): Boolean {
        return favoritesRepository.isFavorite(id)
    }

    fun saveReadingProgress(sectionTitle: String, scrollPosition: Int) {
        readingProgressRepository.lastReadSection = sectionTitle
        readingProgressRepository.lastScrollPosition = scrollPosition
    }
}
