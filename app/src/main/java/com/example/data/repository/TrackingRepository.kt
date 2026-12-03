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
        val current = appDao.getPrayerProgress(date) ?: PrayerProgressEntity(date = date)
        val updated = when(prayerName.lowercase()) {
            "fajr", "sabahu" -> current.copy(fajr = isCompleted)
            "dhuhr", "dreka" -> current.copy(dhuhr = isCompleted)
            "asr", "ikindia" -> current.copy(asr = isCompleted)
            "maghrib", "akshami" -> current.copy(maghrib = isCompleted)
            "isha", "jacia" -> current.copy(isha = isCompleted)
            else -> current
        }
        appDao.insertPrayerProgress(updated)
        
        // Update stats
        val stats = appDao.getAppStatistics() ?: AppStatisticsEntity()
        val change = if (isCompleted) 1 else -1
        
        var newTotal = maxOf(0, stats.totalPrayers + change)
        var newPerfect = stats.perfectDays
        
        val wasPerfect = current.fajr && current.dhuhr && current.asr && current.maghrib && current.isha
        val isPerfect = updated.fajr && updated.dhuhr && updated.asr && updated.maghrib && updated.isha
        
        if (!wasPerfect && isPerfect) {
            newPerfect += 1
        } else if (wasPerfect && !isPerfect) {
            newPerfect = maxOf(0, newPerfect - 1)
        }
        
        val updatedStats = stats.copy(
            totalPrayers = newTotal,
            perfectDays = newPerfect,
            currentStreak = newPerfect // Simplified streak for now, ideally it tracks consecutive days
        )
        appDao.insertAppStatistics(updatedStats)
    }


    fun getAppStatistics(): Flow<AppStatisticsEntity> {
        return appDao.getAppStatisticsFlow().map { it ?: AppStatisticsEntity() }
    }
}
