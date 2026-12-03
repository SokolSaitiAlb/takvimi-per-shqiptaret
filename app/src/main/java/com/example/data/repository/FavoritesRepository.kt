package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences

class FavoritesRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("favorites_prefs", Context.MODE_PRIVATE)

    fun isFavorite(id: String): Boolean {
        return prefs.getBoolean("fav_$id", false)
    }

    fun toggleFavorite(id: String) {
        val current = isFavorite(id)
        prefs.edit().putBoolean("fav_$id", !current).apply()
    }
}
