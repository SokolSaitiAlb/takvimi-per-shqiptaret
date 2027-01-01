package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences

class ReadingProgressRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("reading_progress_prefs", Context.MODE_PRIVATE)

    var lastReadSection: String?
        get() = prefs.getString("last_read_section", null)
        set(value) = prefs.edit().putString("last_read_section", value).apply()

    var lastScrollPosition: Int
        get() = prefs.getInt("last_scroll_position", 0)
        set(value) = prefs.edit().putInt("last_scroll_position", value).apply()

    fun saveProgress(section: String, scrollPos: Int) {
        prefs.edit()
            .putString("last_read_section", section)
            .putInt("last_scroll_position", scrollPos)
            .apply()
    }

    fun markArticleAsRead(category: String, title: String) {
        prefs.edit().putBoolean("${category}_${title}_read", true).apply()
    }
}
