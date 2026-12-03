package com.example.ui.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.PrayerProgressEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.YearMonth

class PrayerAnalyticsViewModel(application: Application) : AndroidViewModel(application) {
    private val appDao = AppDatabase.getDatabase(application).appDao()

    private val _monthlyData = MutableStateFlow<List<DailyPrayerStats>>(emptyList())
    val monthlyData: StateFlow<List<DailyPrayerStats>> = _monthlyData.asStateFlow()

    private val _currentMonth = MutableStateFlow(YearMonth.now())
    val currentMonth: StateFlow<YearMonth> = _currentMonth.asStateFlow()

    init {
        viewModelScope.launch {
            combine(appDao.getAllPrayerProgressFlow(), _currentMonth) { allProgress, month ->
                processMonthlyData(allProgress, month)
            }.collectLatest {
                _monthlyData.value = it
            }
        }
    }

    fun previousMonth() {
        _currentMonth.value = _currentMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        _currentMonth.value = _currentMonth.value.plusMonths(1)
    }

    private fun processMonthlyData(progressList: List<PrayerProgressEntity>, month: YearMonth): List<DailyPrayerStats> {
        val daysInMonth = month.lengthOfMonth()
        val statsList = mutableListOf<DailyPrayerStats>()

        for (day in 1..daysInMonth) {
            val date = month.atDay(day)
            val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
            val progress = progressList.find { it.date == dateStr }

            val completed = if (progress != null) {
                listOf(progress.fajr, progress.dhuhr, progress.asr, progress.maghrib, progress.isha).count { it }
            } else {
                0
            }

            statsList.add(
                DailyPrayerStats(
                    dayOfMonth = day,
                    completionPercentage = completed / 5f
                )
            )
        }
        return statsList
    }
}

data class DailyPrayerStats(
    val dayOfMonth: Int,
    val completionPercentage: Float
)
