package com.example.data.repository

import android.content.Context
import com.example.ui.screens.setup.qibla.QiblaStyle
import kotlinx.coroutines.flow.Flow

class QiblaRepository(context: Context) {

    private val preferencesRepository = QiblaPreferencesRepository(context)

    companion object {
        val SELECTED_STYLE_INDEX = QiblaPreferencesRepository.SELECTED_STYLE_INDEX
        val SELECTED_STYLE_ID = QiblaPreferencesRepository.SELECTED_STYLE_ID
    }

    val selectedStyleIndex: Flow<Int> = preferencesRepository.selectedStyleIndex
    val selectedStyleId: Flow<String> = preferencesRepository.selectedStyleId
    val selectedStyle: Flow<QiblaStyle> = preferencesRepository.selectedStyle

    suspend fun saveSelectedStyleIndex(index: Int) {
        preferencesRepository.saveSelectedStyleIndex(index)
    }

    suspend fun saveSelectedStyle(style: QiblaStyle) {
        preferencesRepository.saveSelectedStyle(style)
    }

    suspend fun saveSelectedStyleId(styleId: String) {
        preferencesRepository.saveSelectedStyleId(styleId)
    }
}

