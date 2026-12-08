package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.IslamicEventEntity
import com.example.data.hijri.IslamicEventRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HijriCalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val appDao = AppDatabase.getDatabase(application).appDao()
    private val repository = IslamicEventRepository(appDao)

    private val _events = MutableStateFlow<List<IslamicEventEntity>>(emptyList())
    val events: StateFlow<List<IslamicEventEntity>> = _events.asStateFlow()

    init {
        viewModelScope.launch {
            repository.initializeDefaultEventsIfEmpty()
            repository.allEvents.collect {
                _events.value = it
            }
        }
    }

    fun searchEvents(query: String) {
        viewModelScope.launch {
            if (query.isBlank()) {
                repository.allEvents.collect { _events.value = it }
            } else {
                _events.value = repository.searchEvents(query)
            }
        }
    }

    fun toggleBookmark(eventId: String, isBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(eventId, isBookmarked)
        }
    }
}
