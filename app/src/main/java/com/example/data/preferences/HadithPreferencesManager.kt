package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HadithPreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("hadith_prefs", Context.MODE_PRIVATE)

    fun getTodayString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    // Favorites
    fun getFavoriteHadithIds(): Set<String> {
        return prefs.getStringSet("fav_hadiths", emptySet()) ?: emptySet()
    }

    fun toggleFavoriteHadith(hadithId: String): Boolean {
        val favs = getFavoriteHadithIds().toMutableSet()
        val isFav = if (favs.contains(hadithId)) {
            favs.remove(hadithId)
            false
        } else {
            favs.add(hadithId)
            true
        }
        prefs.edit().putStringSet("fav_hadiths", favs).apply()
        return isFav
    }

    fun isHadithFavorite(hadithId: String): Boolean {
        return getFavoriteHadithIds().contains(hadithId)
    }

    // Notes
    fun getNote(hadithId: String): String {
        return prefs.getString("note_$hadithId", "") ?: ""
    }

    fun saveNote(hadithId: String, noteText: String) {
        prefs.edit().putString("note_$hadithId", noteText).apply()
    }

    // Read History / Progress
    fun getReadHadithIds(): Set<String> {
        return prefs.getStringSet("read_hadiths", emptySet()) ?: emptySet()
    }

    fun markAsRead(hadithId: String) {
        val readSet = getReadHadithIds().toMutableSet()
        if (!readSet.contains(hadithId)) {
            readSet.add(hadithId)
            prefs.edit().putStringSet("read_hadiths", readSet).apply()
        }
        addRecentlyRead(hadithId)
        recordDailyActivity()
    }

    fun isHadithRead(hadithId: String): Boolean {
        return getReadHadithIds().contains(hadithId)
    }

    // Recently Read
    fun getRecentlyReadHadithIds(): List<String> {
        val raw = prefs.getString("recently_read_list", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").filter { it.isNotBlank() }
    }

    private fun addRecentlyRead(hadithId: String) {
        val current = getRecentlyReadHadithIds().toMutableList()
        current.remove(hadithId)
        current.add(0, hadithId)
        val limited = current.take(20).joinToString(",")
        prefs.edit().putString("recently_read_list", limited).apply()
    }

    // Daily Hadith
    fun getDailyHadithIdForToday(): String {
        val today = getTodayString()
        return prefs.getString("daily_hadith_$today", "") ?: ""
    }

    fun setDailyHadithIdForToday(hadithId: String) {
        val today = getTodayString()
        prefs.edit().putString("daily_hadith_$today", hadithId).apply()
    }

    // Streak & Activity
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
}
