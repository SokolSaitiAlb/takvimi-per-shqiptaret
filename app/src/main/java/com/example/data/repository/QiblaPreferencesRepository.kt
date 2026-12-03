package com.example.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.screens.setup.qibla.QiblaStyle
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.qiblaPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "qibla_prefs")

class QiblaPreferencesRepository(private val context: Context) {

    companion object {
        val SELECTED_STYLE_ID = stringPreferencesKey("selected_qibla_style_id")
        val SELECTED_STYLE_INDEX = intPreferencesKey("selected_qibla_style_index")
    }

    val selectedStyleId: Flow<String> = context.qiblaPreferencesDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            prefs[SELECTED_STYLE_ID] ?: QiblaStyle.ModernMinimalist.id
        }

    val selectedStyleIndex: Flow<Int> = context.qiblaPreferencesDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            prefs[SELECTED_STYLE_INDEX] ?: 0
        }

    val selectedStyle: Flow<QiblaStyle> = context.qiblaPreferencesDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val id = prefs[SELECTED_STYLE_ID]
            if (id != null) {
                QiblaStyle.fromId(id)
            } else {
                val index = prefs[SELECTED_STYLE_INDEX] ?: 0
                QiblaStyle.fromIndex(index)
            }
        }

    suspend fun saveSelectedStyle(style: QiblaStyle) {
        context.qiblaPreferencesDataStore.edit { prefs ->
            prefs[SELECTED_STYLE_ID] = style.id
            prefs[SELECTED_STYLE_INDEX] = style.index
        }
    }

    suspend fun saveSelectedStyleId(styleId: String) {
        val style = QiblaStyle.fromId(styleId)
        saveSelectedStyle(style)
    }

    suspend fun saveSelectedStyleIndex(index: Int) {
        val style = QiblaStyle.fromIndex(index)
        saveSelectedStyle(style)
    }
}
