package com.example.learning.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.learning.domain.LearningExercise
import com.example.learning.domain.LearningLesson
import com.example.learning.domain.LearningLessonItem
import com.example.learning.domain.LearningProgress
import com.example.learning.domain.LessonSection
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

    private val allLessons: List<LearningLesson> = listOf(
        lesson(1, "Alfabeti arab", "28 shkronjat, emrat, pikat, shqiptimi dhe dallimet", listOf("Identifikim", "Dëgjim", "Përputhje")),
        lesson(2, "Shkronjat e bashkuara I", "Lidhja e shkronjave dhe format e tyre", listOf("Gjej shkronjat", "Lidhje")),
        lesson(3, "Shkronjat e bashkuara II", "Kombinime dhe forma të tjera sipas pozicionit", listOf("Lexim", "Renditje")),
        lesson(4, "Shkronjat e ndara (Muqatta'at)", "Hyrje në shkronjat hapëse të disa sureve", listOf("Identifikim", "Dëgjim")),
        lesson(5, "Harakat", "Fetha, Kesra, Damma", listOf("Dallo shenjën", "Lexo rrokjen")),
        lesson(6, "Tanween", "Fethatejn, Kesratejn, Damme-tejn; hyrje në zbatimin e saktë", listOf("Identifikim", "Zgjedhje")),
        lesson(7, "Harakat dhe Tanween", "Lidhja e shkronjave me shenjat", listOf("Plotësim", "Lexim")),
        lesson(8, "Shenjat e zgjatjes", "Format e vogla të zgjatjes dhe marrëdhënia me shkronjat përkatese", listOf("Dallo", "Dëgjo", "Lexo")),
        lesson(9, "Madd dhe Leen", "Shkronjat e Madd-it dhe Leen-it", listOf("Klasifikim", "Lexim")),
        lesson(10, "Ushtrime të Madd-it", "Madd Mutassil, Munfasil, Lazim dhe Arid", listOf("Dëgjim", "Klasifikim")),
        lesson(11, "Sukoon dhe Jazm", "Shkronja pa zanore dhe shqiptimi në kombinime", listOf("Identifikim", "Lexim")),
        lesson(12, "Ushtrime të Sukoon-it", "Zbatim i Sukoon-it dhe rregulla të zgjedhura", listOf("Lexim", "Pyetje")),
        lesson(13, "Tashdeed", "Shaddah dhe struktura e shqiptimit të shkronjës së dyfishuar", listOf("Identifikim", "Lexim")),
        lesson(14, "Ushtrime të Tashdeed-it", "Zbatim, përfshirë Ghunna aty ku kërkohet", listOf("Dëgjim", "Lexim")),
        lesson(15, "Tashdeed me Sukoon", "Kombinime të Sukoon-it dhe Shaddah-s", listOf("Lexim i drejtuar")),
        lesson(16, "Tashdeed me Tashdeed", "Leximi i kombinimeve me dy shenja Shaddah", listOf("Segmentim", "Lexim")),
        lesson(17, "Tashdeed me shkronjat e Madd-it", "Ushtrime të kombinuara", listOf("Dëgjim", "Lexim")),
        lesson(18, "Përmbledhje dhe rregulla përmbyllëse", "Rregulla të Noon Sakin/Tanween, Meem Sakin dhe ushtrime përmbyllëse", listOf("Test final"))
    )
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
        require(allLessons.any { it.id == lessonId }) { "Unknown lesson id: $lessonId" }
        updateProgressInternal(lessonId) { it.copy(status = status, lastAccessedEpochMillis = System.currentTimeMillis()) }
    }

    override suspend fun updateProgress(lessonId: String, completedSectionIds: Set<String>, score: Int?) {
        val lesson = allLessons.firstOrNull { it.id == lessonId }
        require(lesson != null) { "Unknown lesson id: $lessonId" }
        if (score != null) {
            require(score in 0..100) { "Score out of range: $score" }
        }
        val validSectionIds = lesson.sections.map { it.id }.toSet()
        require(completedSectionIds.all { it in validSectionIds }) { "Unknown section id for lesson $lessonId" }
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

private fun lesson(
    number: Int,
    title: String,
    desc: String,
    objs: List<String>
): LearningLesson = com.example.learning.domain.LearningLesson(
    id = "lesson_$number",
    number = number,
    titleSq = title,
    descriptionSq = desc,
    objectives = objs,
    sections = listOf(
        com.example.learning.domain.LessonSection(
            id = "lesson_${number}_section_1",
            titleSq = "Seksioni 1",
            explanationSq = "Shpjegimi bazë i mësimit $number. (DRAFT — në pritje të recensimit.)",
            arabicText = null,
            audioAssetId = null,
            sourceReference = null
        )
    ),
    exercises = emptyList(),
    isPublished = true,
    contentStatus = "DRAFT"
)
