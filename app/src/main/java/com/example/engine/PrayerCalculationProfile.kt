package com.example.engine

/**
 * Juristic method for Asr prayer calculation based on shadow factor.
 */
enum class AsrJuristicMethod(val shadowFactor: Double, val displayName: String) {
    STANDARD(1.0, "Standard (Shafi'i, Maliki, Hanbali)"),
    HANAFI(2.0, "Hanafi")
}

/**
 * High latitude adjustment rule for locations where twilight may not disappear.
 */
enum class HighLatitudeAdjustmentRule(val displayName: String) {
    MIDDLE_OF_THE_NIGHT("Middle of the night"),
    SEVENTH_OF_THE_NIGHT("Seventh of the night"),
    TWILIGHT_ANGLE("Twilight angle")
}

/**
 * Astronomical calculation profile specifying twilight angles, juristic conventions,
 * and high-latitude adjustment rules.
 */
data class PrayerCalculationProfile(
    val id: String,
    val displayName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val asrMethod: AsrJuristicMethod = AsrJuristicMethod.HANAFI,
    val highLatitudeRule: HighLatitudeAdjustmentRule = HighLatitudeAdjustmentRule.MIDDLE_OF_THE_NIGHT,
    val description: String = ""
) {
    companion object {
        val MWL = PrayerCalculationProfile(
            id = "MWL",
            displayName = "Muslim World League (MWL)",
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            asrMethod = AsrJuristicMethod.HANAFI,
            description = "Standard astronomical baseline: Fajr 18.0°, Isha 17.0°"
        )

        val REGIONAL_REFERENCE_KOSOVO = PrayerCalculationProfile(
            id = "REGIONAL_KOSOVO",
            displayName = "Regional Reference (Kosova)",
            fajrAngle = 18.0,
            ishaAngle = 16.5,
            asrMethod = AsrJuristicMethod.HANAFI,
            description = "Astronomical calculation aligned with regional Balkan convention (Fajr 18°, Isha 16.5°, Hanafi Asr)"
        )

        val EGYPTIAN = PrayerCalculationProfile(
            id = "EGYPTIAN",
            displayName = "Egyptian General Authority of Survey",
            fajrAngle = 19.5,
            ishaAngle = 17.5,
            asrMethod = AsrJuristicMethod.STANDARD,
            description = "Fajr 19.5°, Isha 17.5°"
        )

        val ISNA = PrayerCalculationProfile(
            id = "ISNA",
            displayName = "Islamic Society of North America (ISNA)",
            fajrAngle = 15.0,
            ishaAngle = 15.0,
            asrMethod = AsrJuristicMethod.STANDARD,
            description = "Fajr 15.0°, Isha 15.0°"
        )

        val KARACHI = PrayerCalculationProfile(
            id = "KARACHI",
            displayName = "University of Islamic Sciences, Karachi",
            fajrAngle = 18.0,
            ishaAngle = 18.0,
            asrMethod = AsrJuristicMethod.HANAFI,
            description = "Fajr 18.0°, Isha 18.0°"
        )

        val UMM_AL_QURA = PrayerCalculationProfile(
            id = "UMM_AL_QURA",
            displayName = "Umm Al-Qura University, Makkah",
            fajrAngle = 18.5,
            ishaAngle = 19.0,
            asrMethod = AsrJuristicMethod.STANDARD,
            description = "Fajr 18.5°, Isha 90 min"
        )

        val ALL_PROFILES = listOf(
            MWL,
            REGIONAL_REFERENCE_KOSOVO,
            EGYPTIAN,
            ISNA,
            KARACHI,
            UMM_AL_QURA
        )

        fun fromSettingsName(name: String): PrayerCalculationProfile {
            return when {
                name.contains("Regional Reference", ignoreCase = true) ||
                name.contains("Kosovo Regional", ignoreCase = true) -> REGIONAL_REFERENCE_KOSOVO
                name.contains("Egyptian", ignoreCase = true) -> EGYPTIAN
                name.contains("North America", ignoreCase = true) || name.contains("ISNA", ignoreCase = true) -> ISNA
                name.contains("Karachi", ignoreCase = true) -> KARACHI
                name.contains("Umm Al-Qura", ignoreCase = true) -> UMM_AL_QURA
                else -> MWL
            }
        }
    }
}
