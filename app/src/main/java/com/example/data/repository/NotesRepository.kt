package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences

class NotesRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("notes_prefs", Context.MODE_PRIVATE)

    fun getNote(id: String): String? {
        return prefs.getString("note_$id", null)
    }

    fun saveNote(id: String, text: String) {
        prefs.edit().putString("note_$id", text).apply()
    }
}
