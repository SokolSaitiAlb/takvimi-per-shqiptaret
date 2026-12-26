package com.example.learning.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.repository.QuranRepository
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
        lesson(1, "Shkronjat arabe", "Njohja e shkronjave arabe, emrat, pikat dhe dallimet vizuale.", listOf("Njohja e shkronjave", "Dëgjim", "Përputhje"), "أ ب ت ث ج ح خ د ذ ر ز س ش ص ض ط ظ ع غ ف ق ك ل م ن ه و ي", "Këto janë 28 shkronjat e alfabetit arab. Secila ka emrin dhe formën e vet. (DRAFT — në pritje të recensimit.)", listOf(
            LearningExercise(
                id = "lesson_1_q1",
                type = com.example.learning.domain.ExerciseType.LETTER_IDENTIFICATION,
                questionSq = "Cila është shkronja 'Alif'?",
                arabicContent = listOf("أ", "ب", "ت"),
                options = listOf("Alif", "Ba", "Ta"),
                correctAnswerId = "Alif",
                explanationSq = "Alif është shkronja e parë."
            )
        )),
        lesson(2, "Shkronjat e ngjashme", "Dallimi i shkronjave sipas pikave dhe formës.", listOf("Dallimi sipas pikave", "Identifikim"), "ب ت ث   ج ح خ   د ذ   ر ز   س ش   ص ض   ط ظ   ع غ   ف ق", "Shkronjat e ngjashme dallohen nga numri dhe pozicioni i pikave. (DRAFT.)"),
        lesson(3, "Shkronjat e lidhura", "Format fillestare, të mesme dhe përfundimtare të shkronjave.", listOf("Format sipas pozicionit", "Lidhje"), "بـ ـبـ ـب   تـ ـتـ ـت   ثـ ـثـ ـث", "Shkronjat ndryshojnë formën sipas pozicionit në fjalë. (DRAFT.)"),
        lesson(4, "Harakat: Fetha, Kesra, Damma", "Leximi i rrokjeve të shkurtra me zanore.", listOf("Dallo shenjën", "Lexo rrokjen"), "بَ بِ بُ   تَ تِ تُ   ثَ ثِ ثُ", "Fetha (َ) = a, Kesra (ِ) = i, Damma (ُ) = u. (DRAFT.)"),
        lesson(5, "Ushtrime me harakat", "Kombinime shkronjash dhe zanoresh.", listOf("Kombinime", "Lexim"), "مَ مِ مُ   نَ نِ نُ   هَ هِ هُ", "Ushtrime për njohjen e zanoresh në kombinim me shkronja. (DRAFT.)"),
        lesson(6, "Tanwin", "Njohja dhe leximi i tanwinit (Fethatejn, Kesratejn, Damme-tejn).", listOf("Identifikim", "Zgjedhje"), "بًا بٍ بٌ   تًا تٍ تٌ", "Tanwini shënon n-në në fund të fjalës. (DRAFT — hyrje, zbatimi i saktë kërkon recensim.)"),
        lesson(7, "Ushtrime me tanwin", "Lexim sekuencash të përzierja me tanwin.", listOf("Plotësim", "Lexim"), "كِتَابًا   قَلَمٍ   مَسْجِدٌ", "Sekuenca të përziera për praktikë. (DRAFT.)"),
        lesson(8, "Sukoon / Jazm", "Leximi i shkronjave pa zanore.", listOf("Identifikim", "Lexim"), "بْ تْ ثْ   مْ نْ هْ", "Sukoon (ْ) tregon mungesën e zanores. (DRAFT.)"),
        lesson(9, "Ushtrime me sukoon", "Bashkim rrokjesh/fjalësh të shkurtra.", listOf("Lexim", "Pyetje"), "مِنْ   عَنْ   قَدْ", "Ushtrime për sukoon në kombinime. (DRAFT.)"),
        lesson(10, "Tashdeed / Shaddah", "Kuptimi i dyfishimit të shkronjës.", listOf("Identifikim", "Lexim"), "بّ تّ ثّ   مّ نّ", "Shaddah (ّ) tregon dyfishim të shkronjës. (DRAFT.)"),
        lesson(11, "Tashdeed me harakat", "Leximi i kombinimeve me shaddah dhe zanore.", listOf("Lexim", "Klasifikim"), "رَبّ   شَدّ   قَدّ", "Kombinime me shaddah dhe harakat. (DRAFT.)"),
        lesson(12, "Madd bazë", "Njohja e zgjatjes (Madd).", listOf("Klasifikim", "Lexim"), "آ   إ   أ   وٰ", "Madd shënon zgjatjen e zanores. (DRAFT.)"),
        lesson(13, "Ushtrime Madd", "Praktikimi i zgjatjes.", listOf("Dëgjim", "Klasifikim"), "مَآ   بِي   نُو", "Ushtrime për Madd. (DRAFT.)"),
        lesson(14, "Leen", "Njohja e formave të leen-it.", listOf("Klasifikim", "Lexim"), "وٌ   يٌ", "Leen shënon zanore të buta në fund. (DRAFT.)"),
        lesson(15, "Kombinime rregullash", "Zbatimi i disa rregullave së bashku.", listOf("Zbatim", "Lexim"), "مَنْ   عَنْ   قَدْ   رَبّ", "Kombinime të disa rregullave. (DRAFT.)"),
        lesson(16, "Fjalë/fragmente kuranore", "Leximi i fragmenteve të kontrolluara.", listOf("Lexim i drejtuar"), "بِسْمِ اللَّهِ", "Fragmente të kontrolluara për praktikë. (DRAFT — në pritje të recensimit.)"),
        lesson(17, "Përsëritje e përgjithshme", "Konsolidimi i njohurive.", listOf("Konsolidim", "Lexim"), "أ ب ت   مَ نَ هَ", "Përsëritje e njohurive të mësuara. (DRAFT.)"),
        lesson(18, "Vlerësim final", "Ushtrime përmbledhëse.", listOf("Test final"), "أ ب ت ث", "Test final përmbledhës. (DRAFT — në pritje të recensimit.)", listOf(
            LearningExercise(
                id = "lesson_18_final",
                type = com.example.learning.domain.ExerciseType.QUIZ,
                questionSq = "Cila është shkronja e parë e alfabetit arab?",
                arabicContent = listOf("أ"),
                options = listOf("Alif", "Ba", "Ta"),
                correctAnswerId = "Alif",
                explanationSq = "Alif është shkronja e parë."
            )
        ))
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
    objs: List<String>,
    arabic: String,
    explain: String,
    exercises: List<LearningExercise> = emptyList()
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
            explanationSq = explain,
            arabicText = arabic,
            audioAssetId = null,
            sourceReference = null
        )
    ),
    exercises = exercises,
    isPublished = true,
    contentStatus = "DRAFT"
)
