package com.example.engine

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Single authoritative astronomical prayer calculation engine.
 *
 * Implements deterministic solar calculations derived from Jean Meeus solar ephemeris
 * algorithms via the verified Apache 2.0 Adhan astronomical engine.
 *
 * Guaranteed Properties:
 * 1. Independent of packaged annual timetable files.
 * 2. Deterministic: Identical inputs produce identical outputs.
 * 3. Transparent: Every result carries full calculation metadata and parameters.
 * 4. Respects juristic shadow factors (Hanafi vs Shafi'i).
 * 5. Distinct Imsak model derived with documented configurable safety margin.
 * 6. Applies no city/regional minute correction. Each Adhan method keeps its own
 *    built-in parameters and adjustments.
 */
class AstronomicalPrayerProvider {

    /**
     * Calculates canonical prayer times for a specific date, geographical coordinate,
     * timezone, and astronomical profile.
     */
    fun calculatePrayerTimes(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        profile: PrayerCalculationProfile = PrayerCalculationProfile.MWL,
        imsakIntervalMinutes: Int = 10
    ): CanonicalDayPrayerTimes {
        val coordinates = Coordinates(latitude, longitude)
        val dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth)

        val parameters: CalculationParameters = when (profile.id) {
            "MWL" -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters.also {
                it.fajrAngle = profile.fajrAngle
                it.ishaAngle = profile.ishaAngle
            }
            "REGIONAL_KOSOVO" -> CalculationMethod.OTHER.parameters.also {
                it.fajrAngle = profile.fajrAngle
                it.ishaAngle = profile.ishaAngle
                it.madhab = Madhab.HANAFI
            }
            "EGYPTIAN" -> CalculationMethod.EGYPTIAN.parameters
            "ISNA" -> CalculationMethod.NORTH_AMERICA.parameters
            "KARACHI" -> CalculationMethod.KARACHI.parameters
            "UMM_AL_QURA" -> CalculationMethod.UMM_AL_QURA.parameters
            else -> CalculationMethod.OTHER.parameters.also {
                it.fajrAngle = profile.fajrAngle
                it.ishaAngle = profile.ishaAngle
            }
        }

        // Apply juristic Madhab for Asr shadow calculation
        parameters.madhab = when (profile.asrMethod) {
            AsrJuristicMethod.HANAFI -> Madhab.HANAFI
            AsrJuristicMethod.STANDARD -> Madhab.SHAFI
        }

        // Apply high-latitude rule
        parameters.highLatitudeRule = when (profile.highLatitudeRule) {
            HighLatitudeAdjustmentRule.MIDDLE_OF_THE_NIGHT -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            HighLatitudeAdjustmentRule.SEVENTH_OF_THE_NIGHT -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
            HighLatitudeAdjustmentRule.TWILIGHT_ANGLE -> HighLatitudeRule.TWILIGHT_ANGLE
        }

        val prayerTimes = PrayerTimes(coordinates, dateComponents, parameters)
        val timeZone = TimeZone.getTimeZone(zoneId)
        val formatter = SimpleDateFormat("HH:mm", Locale.US).apply {
            this.timeZone = timeZone
        }

        val formatTime: (Date?) -> String? = { time ->
            time?.let { formatter.format(it) }
        }

        val fajrTime = prayerTimes.fajr
        val imsakTime = fajrTime?.let {
            Date(it.time - (imsakIntervalMinutes * 60 * 1000L))
        }

        val metadata = CalculationMetadata(
            calculationSource = "INDEPENDENT_ASTRONOMICAL_CALCULATION",
            calculationMethod = profile.displayName,
            latitude = latitude,
            longitude = longitude,
            timezone = zoneId.id,
            fajrAngle = parameters.fajrAngle,
            ishaAngle = parameters.ishaAngle,
            asrMadhab = if (parameters.madhab == Madhab.HANAFI) "Hanafi" else "Standard (Shafi'i)",
            highLatitudeRule = profile.highLatitudeRule.displayName,
            imsakOffsetMinutes = imsakIntervalMinutes,
            calculatedAtMillis = System.currentTimeMillis()
        )

        return CanonicalDayPrayerTimes(
            date = date,
            imsak = formatTime(imsakTime),
            fajr = formatTime(fajrTime),
            sunrise = formatTime(prayerTimes.sunrise),
            dhuhr = formatTime(prayerTimes.dhuhr),
            asr = formatTime(prayerTimes.asr),
            maghrib = formatTime(prayerTimes.maghrib),
            isha = formatTime(prayerTimes.isha),
            metadata = metadata
        )
    }
}
