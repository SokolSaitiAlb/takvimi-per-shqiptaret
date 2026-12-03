package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.*

class AdhkarPreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("adhkar_prefs", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    fun getTodayString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    var lastActiveDate: String
        get() = prefs.getString("last_active_date", "") ?: ""
        set(value) = prefs.edit().putString("last_active_date", value).apply()

    var dailyStreak: Int
        get() = prefs.getInt("daily_streak", 1)
        set(value) = prefs.edit().putInt("daily_streak", value).apply()

    fun recordDailyActivity() {
        val today = getTodayString()
        val lastDate = lastActiveDate
        if (lastDate.isEmpty()) {
            lastActiveDate = today
            dailyStreak = 1
        } else if (lastDate != today) {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            try {
                val last = sdf.parse(lastDate)
                val curr = sdf.parse(today)
                if (last != null && curr != null) {
                    val diffDays = ((curr.time - last.time) / (1000 * 60 * 60 * 24)).toInt()
                    if (diffDays == 1) {
                        dailyStreak += 1
                    } else if (diffDays > 1) {
                        dailyStreak = 1
                    }
                }
            } catch (e: Exception) {
                dailyStreak = 1
            }
            lastActiveDate = today
        }
    }

    fun getNotes(duaId: String): String {
        return prefs.getString("note_$duaId", "") ?: ""
    }

    fun saveNotes(duaId: String, note: String) {
        prefs.edit().putString("note_$duaId", note).apply()
    }

    fun getFavoriteSections(): Set<String> {
        return prefs.getStringSet("fav_sections", emptySet()) ?: emptySet()
    }

    fun toggleFavoriteSection(sectionId: String): Boolean {
        val favs = getFavoriteSections().toMutableSet()
        val isFav = if (favs.contains(sectionId)) {
            favs.remove(sectionId)
            false
        } else {
            favs.add(sectionId)
            true
        }
        prefs.edit().putStringSet("fav_sections", favs).apply()
        return isFav
    }

    fun isSectionFavorite(sectionId: String): Boolean {
        return getFavoriteSections().contains(sectionId)
    }

    fun getProgress(articleId: String): Int {
        val today = getTodayString()
        return prefs.getInt("prog_${today}_$articleId", 0)
    }

    fun setProgress(articleId: String, count: Int) {
        val today = getTodayString()
        prefs.edit().putInt("prog_${today}_$articleId", count).apply()
        recordDailyActivity()
    }

    // Reminder toggles
    var morningReminder: Boolean
        get() = prefs.getBoolean("rem_morning", true)
        set(v) = prefs.edit().putBoolean("rem_morning", v).apply()

    var eveningReminder: Boolean
        get() = prefs.getBoolean("rem_evening", true)
        set(v) = prefs.edit().putBoolean("rem_evening", v).apply()

    var fridayReminder: Boolean
        get() = prefs.getBoolean("rem_friday", true)
        set(v) = prefs.edit().putBoolean("rem_friday", v).apply()

    var sleepReminder: Boolean
        get() = prefs.getBoolean("rem_sleep", true)
        set(v) = prefs.edit().putBoolean("rem_sleep", v).apply()

    var wakeUpReminder: Boolean
        get() = prefs.getBoolean("rem_wakeup", false)
        set(v) = prefs.edit().putBoolean("rem_wakeup", v).apply()
}
