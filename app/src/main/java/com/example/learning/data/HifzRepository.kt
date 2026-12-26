package com.example.learning.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.repository.QuranRepository
import com.example.learning.domain.HifzSession
import com.example.learning.domain.HifzStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.hifzDataStore: DataStore<Preferences> by preferencesDataStore(name = "hifz_progress_prefs")

private const val TAG = "HifzRepository"

interface HifzRepository {
    val sessions: Flow<List<HifzSession>>
    val lastError: Flow<String?>
    suspend fun addSession(session: HifzSession): Result<Unit>
    suspend fun updateStatus(id: String, status: HifzStatus, assessment: String? = null): Result<Unit>
    suspend fun deleteSession(id: String): Result<Unit>
}

class HifzRepositoryImpl(
    private val context: Context,
    private val quranRepository: QuranRepository? = null
) : HifzRepository {
    private val _lastError = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    override val lastError: Flow<String?> = _lastError

    override val sessions: Flow<List<HifzSession>> =
        context.hifzDataStore.data.map { prefs ->
            val key = stringPreferencesKey("sessions")
            val raw = prefs[key]
            if (raw.isNullOrBlank()) {
                _lastError.value = null
                return@map emptyList()
            }
            val parsed = runCatching { Json.decodeFromString<List<HifzSession>>(raw) }
            if (parsed.isFailure) {
                // Preserve original corrupted data in a separate key; never silently erase.
                Log.w(TAG, "Corrupted Hifz JSON detected; preserving raw data", parsed.exceptionOrNull())
                runCatching {
                    context.hifzDataStore.edit { p ->
                        p[stringPreferencesKey("sessions_corrupted")] = raw
                    }
                }
                _lastError.value = "Corrupted Hifz data preserved; sessions reset to empty."
                return@map emptyList()
            }
            val list = parsed.getOrThrow()
            // Validate each session; quarantine invalid ones without deleting.
            val (valid, invalid) = list.partition { isValid(it) }
            if (invalid.isNotEmpty()) {
                Log.w(TAG, "Invalid Hifz sessions quarantined: ${invalid.map { it.id }}")
                runCatching {
                    context.hifzDataStore.edit { p ->
                        p[stringPreferencesKey("sessions_quarantined")] = Json.encodeToString(invalid)
                    }
                }
                _lastError.value = "Some Hifz sessions were invalid and quarantined."
            } else {
                _lastError.value = null
            }
            valid
        }

    override suspend fun addSession(session: HifzSession): Result<Unit> {
        return runCatching {
            require(isValid(session)) { "Invalid Hifz session" }
            // Ensure unique id
            require(session.id.isNotBlank()) { "Session id must not be blank" }
            context.hifzDataStore.edit { prefs ->
                val key = stringPreferencesKey("sessions")
                val current = readSessions(prefs[key])
                // Prevent duplicate ids
                require(current.none { it.id == session.id }) { "Duplicate session id: ${session.id}" }
                prefs[key] = Json.encodeToString(current + session.copy(schemaVersion = HifzSession.CURRENT_HIFZ_SCHEMA_VERSION))
            }
            Unit
        }.onFailure { e ->
            Log.e(TAG, "addSession failed", e)
            _lastError.value = e.message
        }
    }

    override suspend fun updateStatus(id: String, status: HifzStatus, assessment: String?): Result<Unit> {
        return runCatching {
            require(id.isNotBlank()) { "Session id must not be blank" }
            context.hifzDataStore.edit { prefs ->
                val key = stringPreferencesKey("sessions")
                val current = readSessions(prefs[key])
                val target = current.firstOrNull { it.id == id } ?: error("Session not found: $id")
                val updated = current.map { s ->
                    if (s.id == id) s.copy(
                        status = status,
                        selfAssessment = assessment ?: s.selfAssessment,
                        nextReviewEpochMillis = when (status) {
                            HifzStatus.MEMORIZED -> System.currentTimeMillis() + 86400000L
                            HifzStatus.NEEDS_REVISION -> System.currentTimeMillis() + 259200000L
                            else -> s.nextReviewEpochMillis
                        },
                        schemaVersion = HifzSession.CURRENT_HIFZ_SCHEMA_VERSION
                    ) else s
                }
                prefs[key] = Json.encodeToString(updated)
            }
            Unit
        }.onFailure { e ->
            Log.e(TAG, "updateStatus failed", e)
            _lastError.value = e.message
        }
    }

    override suspend fun deleteSession(id: String): Result<Unit> {
        return runCatching {
            require(id.isNotBlank()) { "Session id must not be blank" }
            context.hifzDataStore.edit { prefs ->
                val key = stringPreferencesKey("sessions")
                val current = readSessions(prefs[key])
                prefs[key] = Json.encodeToString(current.filter { it.id != id })
            }
            Unit
        }.onFailure { e ->
            Log.e(TAG, "deleteSession failed", e)
            _lastError.value = e.message
        }
    }

    private fun readSessions(raw: String?): List<HifzSession> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { Json.decodeFromString<List<HifzSession>>(raw) }.getOrDefault(emptyList())
    }

    private fun isValid(session: HifzSession): Boolean {
        if (session.id.isBlank()) return false
        if (session.schemaVersion > HifzSession.CURRENT_HIFZ_SCHEMA_VERSION) return false
        if (session.schemaVersion < 0) return false
        if (session.surahNumber !in 1..114) return false
        if (session.startAyah < 1 || session.endAyah < session.startAyah) return false
        // Validate against Quran data if available
        quranRepository?.let { qr ->
            val verses = runCatching { qr.getSurahVerses(session.surahNumber) }.getOrNull()
            if (verses != null && verses.isNotEmpty()) {
                if (session.endAyah > verses.size) return false
            }
        }
        return true
    }
}
