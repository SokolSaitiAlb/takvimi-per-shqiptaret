package com.example.engine

import com.example.data.preferences.PrayerCalculationSettings
import java.time.LocalDate

/**
 * The single production path from a canonical location context and user calculation
 * preferences to an astronomical result.
 *
 * Regional profile identity is deliberately informational here. No historical
 * city/regional minute correction is applied; only the parameters owned by the
 * selected Adhan calculation method are passed through.
 */
class CanonicalPrayerCalculator(
    private val provider: AstronomicalPrayerProvider = AstronomicalPrayerProvider()
) {
    fun calculate(
        date: LocalDate,
        context: CanonicalPrayerContext,
        prefs: PrayerCalculationSettings
    ): CanonicalDayPrayerTimes {
        return provider.calculatePrayerTimes(
            date = date,
            latitude = context.latitude,
            longitude = context.longitude,
            zoneId = context.timezone,
            profile = resolveCalculationProfile(prefs),
            imsakIntervalMinutes = IMSAK_INTERVAL_MINUTES
        )
    }

    fun resolveCalculationProfile(prefs: PrayerCalculationSettings): PrayerCalculationProfile {
        val baseProfile = PrayerCalculationProfile.fromSettingsName(prefs.calculationMethod)
        val asrMethod = when {
            prefs.asrMadhab.contains("Hanafi", ignoreCase = true) -> AsrJuristicMethod.HANAFI
            prefs.asrMadhab.contains("Shafi", ignoreCase = true) -> AsrJuristicMethod.STANDARD
            isRegionalReference(prefs) -> AsrJuristicMethod.HANAFI
            else -> baseProfile.asrMethod
        }
        val highLatitudeRule = when (prefs.highLatitudeRule) {
            "Middle of the night" -> HighLatitudeAdjustmentRule.MIDDLE_OF_THE_NIGHT
            "Seventh of the night" -> HighLatitudeAdjustmentRule.SEVENTH_OF_THE_NIGHT
            "Twilight angle" -> HighLatitudeAdjustmentRule.TWILIGHT_ANGLE
            else -> HighLatitudeAdjustmentRule.MIDDLE_OF_THE_NIGHT
        }
        return baseProfile.copy(
            asrMethod = asrMethod,
            highLatitudeRule = highLatitudeRule
        )
    }

    fun isRegionalReference(prefs: PrayerCalculationSettings): Boolean {
        return prefs.calculationMethod.contains("Regional Reference", ignoreCase = true) ||
            prefs.calculationMethod.contains("Kosovo Regional", ignoreCase = true)
    }

    companion object {
        const val IMSAK_INTERVAL_MINUTES = 10
    }
}
