package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.PrayerProgressEntity
import com.example.data.database.AppStatisticsEntity
import com.example.data.repository.TrackingRepository
import com.example.engine.EngineLocator
import com.example.engine.PrayerEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class TrackingViewModel @JvmOverloads constructor(
    application: Application,
    private val prayerEngine: PrayerEngine = EngineLocator.getPrayerEngine(application)
) : AndroidViewModel(application) {
    private val appDao = AppDatabase.getDatabase(application).appDao()
    private val repository = TrackingRepository(appDao)

    private val _currentDate = MutableStateFlow(
        LocalDate.now(prayerEngine.getEffectiveZoneId()).format(DateTimeFormatter.ISO_LOCAL_DATE)
    )
    val currentDate: StateFlow<String> = _currentDate.asStateFlow()

    private val _prayerProgress = MutableStateFlow<PrayerProgressEntity?>(null)
    val prayerProgress: StateFlow<PrayerProgressEntity?> = _prayerProgress.asStateFlow()

    private val _appStatistics = MutableStateFlow(AppStatisticsEntity())
    val appStatistics: StateFlow<AppStatisticsEntity> = _appStatistics.asStateFlow()

    init {
        viewModelScope.launch {
            _currentDate.collectLatest { date ->
                repository.getPrayerProgress(date).collectLatest { progress ->
                    _prayerProgress.value = progress
                }
            }
        }
        viewModelScope.launch {
            repository.getAppStatistics().collectLatest { stats ->
                _appStatistics.value = stats
            }
        }
    }

    fun setDate(date: String) {
        _currentDate.value = date
    }

    fun togglePrayer(prayerName: String, isCompleted: Boolean) {
        viewModelScope.launch {
            repository.togglePrayer(_currentDate.value, prayerName, isCompleted)
        }
    }
}
