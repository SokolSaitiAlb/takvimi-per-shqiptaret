package com.example.data.notifications

import android.content.Context
import android.content.SharedPreferences

enum class NotificationPriority {
    LOW, DEFAULT, HIGH
}

data class TypeNotificationConfig(
    val enabled: Boolean,
    val time: String, // "HH:mm"
    val sound: Boolean,
    val vibration: Boolean,
    val priority: NotificationPriority
)

class NotificationSettingsManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("notification_settings_prefs", Context.MODE_PRIVATE)

    companion object {
        const val KEY_PREFIX_ENABLED = "enabled_"
        const val KEY_PREFIX_TIME = "time_"
        const val KEY_PREFIX_SOUND = "sound_"
        const val KEY_PREFIX_VIBE = "vibration_"
        const val KEY_PREFIX_PRIORITY = "priority_"

        const val TYPE_PRAYER = "prayer"
        const val TYPE_AYAH = "ayah"
        const val TYPE_HADITH = "hadith"
        const val TYPE_DHIKR = "dhikr"
        const val TYPE_RAMADAN = "ramadan"
        const val TYPE_EVENTS = "events"
        const val TYPE_FRIDAY = "friday"
    }

    fun setConfig(type: String, config: TypeNotificationConfig) {
        prefs.edit().apply {
            putBoolean("$KEY_PREFIX_ENABLED$type", config.enabled)
            putString("$KEY_PREFIX_TIME$type", config.time)
            putBoolean("$KEY_PREFIX_SOUND$type", config.sound)
            putBoolean("$KEY_PREFIX_VIBE$type", config.vibration)
            putString("$KEY_PREFIX_PRIORITY$type", config.priority.name)
        }.apply()
    }

    fun getConfig(type: String): TypeNotificationConfig {
        val defaultTime = when (type) {
            TYPE_PRAYER -> "" // dynamic; canonical prayer times are used for scheduling
            TYPE_AYAH -> "09:00"
            TYPE_HADITH -> "10:00"
            TYPE_DHIKR -> "18:00"
            TYPE_RAMADAN -> "16:00"
            TYPE_EVENTS -> "12:00"
            TYPE_FRIDAY -> "08:30"
            else -> "12:00"
        }

        return TypeNotificationConfig(
            enabled = prefs.getBoolean("$KEY_PREFIX_ENABLED$type", true),
            time = prefs.getString("$KEY_PREFIX_TIME$type", defaultTime) ?: defaultTime,
            sound = prefs.getBoolean("$KEY_PREFIX_SOUND$type", true),
            vibration = prefs.getBoolean("$KEY_PREFIX_VIBE$type", true),
            priority = NotificationPriority.valueOf(
                prefs.getString("$KEY_PREFIX_PRIORITY$type", NotificationPriority.DEFAULT.name) ?: NotificationPriority.DEFAULT.name
            )
        )
    }

    // Individual helper configurations
    var isFcmCampaignEnabled: Boolean
        get() = prefs.getBoolean("fcm_campaign_enabled", true)
        set(value) = prefs.edit().putBoolean("fcm_campaign_enabled", value).apply()

    var isKahfReminderEnabled: Boolean
        get() = prefs.getBoolean("kahf_reminder_enabled", true)
        set(value) = prefs.edit().putBoolean("kahf_reminder_enabled", value).apply()

    var isSalawatReminderEnabled: Boolean
        get() = prefs.getBoolean("salawat_reminder_enabled", true)
        set(value) = prefs.edit().putBoolean("salawat_reminder_enabled", value).apply()

    // Prayer-specific sub-toggles
    fun isPrayerEnabled(prayerName: String): Boolean {
        return prefs.getBoolean("prayer_enabled_$prayerName", true)
    }

    fun setPrayerEnabled(prayerName: String, enabled: Boolean) {
        prefs.edit().putBoolean("prayer_enabled_$prayerName", enabled).apply()
    }

    // Prayer sound option: "system"
    fun getPrayerSoundOption(): String {
        return prefs.getString("prayer_sound_option", "system") ?: "system"
    }

    fun setPrayerSoundOption(option: String) {
        prefs.edit().putString("prayer_sound_option", option).apply()
    }

    // Phase 5 Community & Event Notification Preferences
    var isReplyToPostsEnabled: Boolean
        get() = prefs.getBoolean("notif_pref_reply_posts", true)
        set(value) = prefs.edit().putBoolean("notif_pref_reply_posts", value).apply()

    var isReplyToCommentsEnabled: Boolean
        get() = prefs.getBoolean("notif_pref_reply_comments", true)
        set(value) = prefs.edit().putBoolean("notif_pref_reply_comments", value).apply()

    var isDhikrReminderEnabled: Boolean
        get() = prefs.getBoolean("notif_pref_dhikr_reminders", true)
        set(value) = prefs.edit().putBoolean("notif_pref_dhikr_reminders", value).apply()

    var isIslamicEventsEnabled: Boolean
        get() = prefs.getBoolean("notif_pref_islamic_events", true)
        set(value) = prefs.edit().putBoolean("notif_pref_islamic_events", value).apply()

    var isCommunityAnnouncementsEnabled: Boolean
        get() = prefs.getBoolean("notif_pref_community_announcements", true)
        set(value) = prefs.edit().putBoolean("notif_pref_community_announcements", value).apply()
}
