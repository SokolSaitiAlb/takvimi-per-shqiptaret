package com.example.learning.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.learning.domain.LearningLesson
import com.example.learning.domain.LearningLessonItem
import com.example.learning.domain.LearningProgress
import com.example.learning.domain.LessonStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.learningDataStore: DataStore<Preferences> by preferencesDataStore(name = "learning_progress_prefs")

interface LearningRepository {
    val lessons: Flow<List<LearningLessonItem>>
    suspend fun setLessonStatus(lessonId: String, status: LessonStatus)
    suspend fun updateProgress(lessonId: String, completedSectionIds: Set<String>, score: Int?)
    suspend fun resetLesson(lessonId: String)
}

class LearningRepositoryImpl(private val context: Context) : LearningRepository {

    private val allLessons: List<LearningLesson> = (1..18).map { n ->
        LearningLesson(
            id = "lesson_$n",
            number = n,
            titleSq = "Mësimi $n",
            descriptionSq = "Përmbajtja e mësimit $n është në përgatitje.",
            objectives = listOf("Objektivi i mësimit $n"),
            sections = listOf(
                com.example.learning.domain.LessonSection(
                    id = "lesson_${n}_section_1",
                    titleSq = "Seksioni 1",
                    explanationSq = "Shpjegimi bazë i mësimit $n."
                )
            ),
            exercises = emptyList(),
            isPublished = true,
            contentStatus = "DRAFT"
        )
    }

    override val lessons: Flow<List<LearningLessonItem>> =
        context.learningDataStore.data.map { prefs ->
            allLessons.map { lesson ->
                val key = stringPreferencesKey("progress_${lesson.id}")
                val json = prefs[key]
                val progress = if (json != null) {
                    runCatching { Json.decodeFromString<LearningProgress>(json) }.getOrDefault(
                        LearningProgress(lessonId = lesson.id)
                    )
                } else {
                    LearningProgress(lessonId = lesson.id)
                }
                LearningLessonItem(lesson, progress)
            }
        }

    override suspend fun setLessonStatus(lessonId: String, status: LessonStatus) {
        updateProgressInternal(lessonId) { it.copy(status = status, lastAccessedEpochMillis = System.currentTimeMillis()) }
    }

    override suspend fun updateProgress(lessonId: String, completedSectionIds: Set<String>, score: Int?) {
        updateProgressInternal(lessonId) { prev ->
            prev.copy(
                completedSectionIds = completedSectionIds,
                bestScorePercent = score?.let { s -> maxOf(prev.bestScorePercent ?: 0, s) } ?: prev.bestScorePercent,
                attempts = prev.attempts + 1,
                status = if (completedSectionIds.isNotEmpty()) com.example.learning.domain.LessonStatus.IN_PROGRESS else prev.status,
                lastAccessedEpochMillis = System.currentTimeMillis()
            )
        }
    }

    override suspend fun resetLesson(lessonId: String) {
        context.learningDataStore.edit { prefs ->
            prefs.remove(stringPreferencesKey("progress_$lessonId"))
        }
    }

    private suspend fun updateProgressInternal(lessonId: String, transform: (LearningProgress) -> LearningProgress) {
        context.learningDataStore.edit { prefs ->
            val key = stringPreferencesKey("progress_$lessonId")
            val prevJson = prefs[key]
            val prev = (if (prevJson != null) runCatching { Json.decodeFromString<LearningProgress>(prevJson) }.getOrNull() else null)
                ?: LearningProgress(lessonId = lessonId)
            val next = transform(prev)
            prefs[key] = Json.encodeToString(next)
        }
    }
}
