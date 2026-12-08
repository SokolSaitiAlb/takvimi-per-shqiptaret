package com.example.engine

import java.time.LocalDateTime

data class PrayerState(
    val todayPrayers: List<Pair<String, String?>> = emptyList(),
    val currentPrayer: String = "",
    val nextPrayer: String = "",
    val nextPrayerTime: String = "",
    val isPrayerTime: Boolean = false,
    
    // Countdown
    val remainingHours: Int = 0,
    val remainingMinutes: Int = 0,
    val remainingSeconds: Int = 0,
    val progress: Float = 0f,
    
    val completedPrayers: Int = 0,
    val remainingPrayers: Int = 0,
    val totalPrayersToday: Int = 6, // 6 standard (Imsak, Sabah, Drekë, Ikindia, Aksham, Jaci) + Lindja
    
    val currentDateStr: String = "",
    val currentHijriDateStr: String = "",
    val isBeforeFajr: Boolean = false,
    val isAfterIsha: Boolean = false
)

data class NextPrayerInfo(
    val currentPrayerName: String,
    val nextPrayerName: String,
    val nextPrayerTimeStr: String,
    val nextPrayerDateTime: LocalDateTime,
    val currentPrayerDateTime: LocalDateTime,
    val isBeforeFajr: Boolean,
    val isAfterIsha: Boolean
)
