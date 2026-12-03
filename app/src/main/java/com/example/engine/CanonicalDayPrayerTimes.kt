package com.example.engine

import com.example.data.models.DayPrayerTimes
import java.time.LocalDate

/**
 * Audit and traceability metadata accompanying every independently calculated prayer time.
 */
data class CalculationMetadata(
    val calculationSource: String = "INDEPENDENT_ASTRONOMICAL_CALCULATION",
    val calculationMethod: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val asrMadhab: String,
    val highLatitudeRule: String,
    val imsakOffsetMinutes: Int = 10,
    val calculatedAtMillis: Long = System.currentTimeMillis()
)

/**
 * Authoritative, canonical prayer time model for a single calendar date.
 * Explicitly distinguishes every prayer time, including distinct Imsak fasting cutoff.
 *
 * A null value means the astronomical calculation could not determine that time
 * for this date (for example during polar day/night). Null is preserved all the
 * way to display and scheduling boundaries; it is never replaced with "00:00".
 */
data class CanonicalDayPrayerTimes(
    val date: LocalDate,
    val imsak: String?,
    val fajr: String?,
    val sunrise: String?,
    val dhuhr: String?,
    val asr: String?,
    val maghrib: String?,
    val isha: String?,
    val metadata: CalculationMetadata
) {
    /**
     * Bridges the canonical astronomical result to the UI and notification data layer model.
     */
    fun toDayPrayerTimes(): DayPrayerTimes {
        return DayPrayerTimes(
            date = date.toString(),
            imsak = imsak,
            fajr = fajr,
            sunrise = sunrise,
            dhuhr = dhuhr,
            asr = asr,
            maghrib = maghrib,
            isha = isha
        )
    }
}
