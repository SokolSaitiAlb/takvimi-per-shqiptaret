package com.example.ui.screens.setup

data class PrayerNotificationSetting(
    val name: String,
    val sound: String = "Mute", // "Mute", "Adhan", "Beep"
    val isEnabled: Boolean = true
)

data class SetupState(
    val currentStep: Int = 0, // 0: Location Setup, 1: Calculation Method, 2: Notification Preferences, 3: Qibla Setup
    val isAutoLocationEnabled: Boolean = true,
    val autoDetectedLocation: String = "",
    val countryCode: String = "xk",
    val latitude: Double = 42.6629,
    val longitude: Double = 21.1655,
    val timezone: String = "Europe/Belgrade",
    val selectedCalculationMethod: String = "Regional Reference (Kosova)",
    val profileStatus: String = "APPROXIMATION_ONLY",
    val customAnglesFajr: Double = 18.0,
    val customAnglesIsha: Double = 16.5,
    val manualCorrections: List<Int> = listOf(0, 0, 0, 0, 0),
    val asrMadhab: String = "Hanafi",
    val highLatitudeRule: String = "Middle of the night",
    val notificationsEnabled: Boolean = true,
    val prayerNotifications: Map<String, PrayerNotificationSetting> = mapOf(
        "Fajr" to PrayerNotificationSetting(name = "Fajr", sound = "Mute", isEnabled = true),
        "Sunrise" to PrayerNotificationSetting(name = "Sunrise", sound = "Mute", isEnabled = true),
        "Dhuhr" to PrayerNotificationSetting(name = "Dhuhr", sound = "Mute", isEnabled = true),
        "Asr" to PrayerNotificationSetting(name = "Asr", sound = "Mute", isEnabled = true),
        "Maghrib" to PrayerNotificationSetting(name = "Maghrib", sound = "Mute", isEnabled = true),
        "Isha" to PrayerNotificationSetting(name = "Isha", sound = "Mute", isEnabled = true)
    )
)
