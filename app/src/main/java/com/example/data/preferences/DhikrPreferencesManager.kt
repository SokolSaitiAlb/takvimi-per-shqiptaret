package com.example.data.preferences

import android.content.Context
import android.content.SharedPreferences

class DhikrPreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("dhikr_prefs", Context.MODE_PRIVATE)

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean("haptics_enabled", true)
        set(value) = prefs.edit().putBoolean("haptics_enabled", value).apply()

    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", false)
        set(value) = prefs.edit().putBoolean("sound_enabled", value).apply()
        
    var lastActiveDhikrId: String?
        get() = prefs.getString("last_active_dhikr", null)
        set(value) = prefs.edit().putString("last_active_dhikr", value).apply()
}
