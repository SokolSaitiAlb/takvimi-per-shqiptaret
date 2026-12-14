package com.example.learning.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.learning.domain.HifzSession
import com.example.learning.domain.HifzStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.hifzDataStore: DataStore<Preferences> by preferencesDataStore(name = "hifz_progress_prefs")

interface HifzRepository {
    val sessions: Flow<List<HifzSession>>
    suspend fun addSession(session: HifzSession)
    suspend fun updateStatus(id: String, status: HifzStatus, assessment: String? = null)
    suspend fun deleteSession(id: String)
}

class HifzRepositoryImpl(private val context: Context) : HifzRepository {
    override val sessions: Flow<List<HifzSession>> =
        context.hifzDataStore.data.map { prefs ->
            val json = prefs[stringPreferencesKey("sessions")] ?: "[]"
            runCatching { Json.decodeFromString<List<HifzSession>>(json) }.getOrDefault(emptyList())
        }

    override suspend fun addSession(session: HifzSession) {
        context.hifzDataStore.edit { prefs ->
            val key = stringPreferencesKey("sessions")
            val current = runCatching { Json.decodeFromString<List<HifzSession>>(prefs[key] ?: "[]") }.getOrDefault(emptyList())
            prefs[key] = Json.encodeToString(current + session)
        }
    }

    override suspend fun updateStatus(id: String, status: HifzStatus, assessment: String?) {
        context.hifzDataStore.edit { prefs ->
            val key = stringPreferencesKey("sessions")
            val current = runCatching { Json.decodeFromString<List<HifzSession>>(prefs[key] ?: "[]") }.getOrDefault(emptyList())
            val updated = current.map { s ->
                if (s.id == id) s.copy(
                    status = status,
                    selfAssessment = assessment ?: s.selfAssessment,
                    nextReviewEpochMillis = when (status) {
                        HifzStatus.MEMORIZED -> System.currentTimeMillis() + 86400000L // tomorrow
                        HifzStatus.NEEDS_REVISION -> System.currentTimeMillis() + 259200000L // 3 days
                        else -> s.nextReviewEpochMillis
                    }
                ) else s
            }
            prefs[key] = Json.encodeToString(updated)
        }
    }

    override suspend fun deleteSession(id: String) {
        context.hifzDataStore.edit { prefs ->
            val key = stringPreferencesKey("sessions")
            val current = runCatching { Json.decodeFromString<List<HifzSession>>(prefs[key] ?: "[]") }.getOrDefault(emptyList())
            prefs[key] = Json.encodeToString(current.filter { it.id != id })
        }
    }
}
