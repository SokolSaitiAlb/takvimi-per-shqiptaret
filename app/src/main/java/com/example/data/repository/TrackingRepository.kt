package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.PrayerProgressEntity
import com.example.data.database.AppStatisticsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow

class TrackingRepository(private val appDao: AppDao) {

    fun getPrayerProgress(date: String): Flow<PrayerProgressEntity?> {
        return appDao.getPrayerProgressFlow(date)
    }

    
    suspend fun togglePrayer(date: String, prayerName: String, isCompleted: Boolean) {
        appDao.togglePrayerAndUpdateStatistics(date, prayerName, isCompleted)
    }


    fun getAppStatistics(): Flow<AppStatisticsEntity> {
        return appDao.getAppStatisticsFlow().map { it ?: AppStatisticsEntity() }
    }
}
