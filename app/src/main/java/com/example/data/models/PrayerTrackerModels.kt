package com.example.data.models

import java.time.LocalDate

enum class PrayerType(val displayName: String) {
    FAJR("Fajr"),
    DHUHR("Dhuhr"),
    ASR("Asr"),
    MAGHRIB("Maghrib"),
    ISHA("Isha");

    companion object {
        fun fromString(name: String): PrayerType {
            return values().find { it.name.equals(name, ignoreCase = true) || it.displayName.equals(name, ignoreCase = true) } ?: FAJR
        }
    }
}

enum class PrayerStatus {
    UNMARKED,
    PRAYED_ON_TIME,
    PRAYED_LATE,
    MISSED;

    companion object {
        fun fromString(name: String): PrayerStatus {
            return values().find { it.name.equalsIgnoreCase(name) } ?: UNMARKED
        }

        private fun String.equalsIgnoreCase(other: String): Boolean = this.equals(other, ignoreCase = true)
    }
}

data class DailyPrayerState(
    val date: String = LocalDate.now().toString(),
    val prayers: Map<PrayerType, PrayerStatus> = PrayerType.values().associateWith { PrayerStatus.UNMARKED },
    val activePrayer: PrayerType = PrayerType.FAJR
)

data class PrayerUiState(
    val dailyPrayerState: DailyPrayerState = DailyPrayerState(),
    val selectedPrayerForDialog: PrayerType? = null,
    val isDialogVisible: Boolean = false,
    val isLoading: Boolean = false
)
