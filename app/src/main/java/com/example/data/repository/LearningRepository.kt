package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.QuizResultEntity
import com.example.data.database.WordLearningStatsEntity
import com.example.data.database.WordProgressEntity
import com.example.data.models.QuizQuestion
import com.example.data.models.QuizType
import com.example.data.models.QuranWordItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface LearningRepository {
    fun getWordLearningStats(): Flow<WordLearningStatsEntity>
    suspend fun updateWordStatus(
        wordId: String,
        surahNumber: Int,
        verseNumber: Int,
        wordPosition: Int,
        arabic: String,
        meaningSq: String,
        root: String,
        status: String // "KNOWN", "UNKNOWN", "REVIEW"
    )

    suspend fun recordQuizResult(quizType: QuizType, score: Int, totalQuestions: Int)
    fun getRecentQuizResults(): Flow<List<QuizResultEntity>>

    fun generateFlashcards(surah: Int, filterStatus: String? = null): Flow<List<QuranWordItem>>
    fun generateQuizQuestions(surah: Int, quizType: QuizType, count: Int = 5): Flow<List<QuizQuestion>>
}

class LearningRepositoryImpl(
    private val appDao: AppDao,
    private val wordByWordRepository: WordByWordRepository
) : LearningRepository {

    override fun getWordLearningStats(): Flow<WordLearningStatsEntity> {
        return appDao.getWordLearningStatsFlow().map { it ?: WordLearningStatsEntity() }
    }

    override suspend fun updateWordStatus(
        wordId: String,
        surahNumber: Int,
        verseNumber: Int,
        wordPosition: Int,
        arabic: String,
        meaningSq: String,
        root: String,
        status: String
    ) = withContext(Dispatchers.IO) {
        val current = appDao.getWordProgressById(wordId)
        val newReviewed = (current?.timesReviewed ?: 0) + 1
        val newCorrect = if (status == "KNOWN") (current?.correctCount ?: 0) + 1 else (current?.correctCount ?: 0)

        val entity = WordProgressEntity(
            wordId = wordId,
            surahNumber = surahNumber,
            verseNumber = verseNumber,
            wordPosition = wordPosition,
            arabic = arabic,
            meaningSq = meaningSq,
            root = root,
            status = status,
            timesReviewed = newReviewed,
            correctCount = newCorrect,
            lastReviewedTimestamp = System.currentTimeMillis()
        )
        appDao.insertWordProgress(entity)

        // Update overall stats
        val currentStats = appDao.getWordLearningStats() ?: WordLearningStatsEntity()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        val isNewDay = currentStats.lastStudyDate.isNotBlank() && currentStats.lastStudyDate != todayStr
        val newStreak = if (isNewDay) currentStats.dailyStreak + 1 else maxOf(1, currentStats.dailyStreak)

        val updatedStats = currentStats.copy(
            totalWordsLearned = if (status == "KNOWN" && current?.status != "KNOWN") currentStats.totalWordsLearned + 1 else currentStats.totalWordsLearned,
            totalWordsReviewed = currentStats.totalWordsReviewed + 1,
            dailyStreak = newStreak,
            lastStudyDate = todayStr,
            timestamp = System.currentTimeMillis()
        )
        appDao.insertWordLearningStats(updatedStats)
    }

    override suspend fun recordQuizResult(quizType: QuizType, score: Int, totalQuestions: Int) = withContext(Dispatchers.IO) {
        val pct = if (totalQuestions > 0) (score * 100) / totalQuestions else 0
        val result = QuizResultEntity(
            quizType = quizType.title,
            score = score,
            totalQuestions = totalQuestions,
            accuracyPercentage = pct,
            timestamp = System.currentTimeMillis()
        )
        appDao.insertQuizResult(result)

        // Update learning stats
        val stats = appDao.getWordLearningStats() ?: WordLearningStatsEntity()
        val updated = stats.copy(
            totalQuizScore = stats.totalQuizScore + score,
            totalQuizzesTaken = stats.totalQuizzesTaken + 1,
            timestamp = System.currentTimeMillis()
        )
        appDao.insertWordLearningStats(updated)
    }

    override fun getRecentQuizResults(): Flow<List<QuizResultEntity>> {
        return appDao.getRecentQuizResults()
    }

    override fun generateFlashcards(surah: Int, filterStatus: String?): Flow<List<QuranWordItem>> = flow {
        val wordsList = mutableListOf<QuranWordItem>()
        for (v in 1..7) {
            val wData = wordByWordRepository.getWordByWordSync(surah, v)
            wordsList.addAll(wData.words)
        }
        emit(wordsList.shuffled())
    }.flowOn(Dispatchers.IO)

    override fun generateQuizQuestions(surah: Int, quizType: QuizType, count: Int): Flow<List<QuizQuestion>> = flow {
        val wordsList = mutableListOf<QuranWordItem>()
        for (v in 1..7) {
            val wData = wordByWordRepository.getWordByWordSync(surah, v)
            wordsList.addAll(wData.words)
        }

        if (wordsList.size < 4) {
            emit(emptyList())
            return@flow
        }

        val pool = wordsList.shuffled()
        val questions = mutableListOf<QuizQuestion>()

        for (i in 0 until minOf(count, pool.size)) {
            val target = pool[i]
            val distractors = wordsList.filter { it.arabic != target.arabic }.shuffled().take(3)

            val (qText, options, correctIdx) = when (quizType) {
                QuizType.MEANING_TO_ARABIC -> {
                    val opts = (distractors.map { it.arabic } + target.arabic).shuffled()
                    Triple(
                        "Cila është fjala arabe për: \"${target.meaningSq}\"?",
                        opts,
                        opts.indexOf(target.arabic)
                    )
                }
                QuizType.ARABIC_TO_MEANING -> {
                    val opts = (distractors.map { it.meaningSq } + target.meaningSq).shuffled()
                    Triple(
                        "Çfarë do të thotë fjala arabe \"${target.arabic}\" (${target.transliteration})?",
                        opts,
                        opts.indexOf(target.meaningSq)
                    )
                }
                QuizType.ROOT_MATCHING -> {
                    val opts = (distractors.map { it.root.ifBlank { "علم" } } + target.root.ifBlank { "رحم" }).distinct().shuffled()
                    val correctStr = target.root.ifBlank { "رحم" }
                    val finalOpts = if (opts.size < 4) (opts + listOf("حمد", "كتب", "علم")).distinct().take(4).shuffled() else opts
                    Triple(
                        "Cila është rrënja leksikore e fjalës \"${target.arabic}\"?",
                        finalOpts,
                        finalOpts.indexOf(correctStr).coerceAtLeast(0)
                    )
                }
                QuizType.GRAMMAR_MATCHING -> {
                    val grammarOpts = listOf("Emër (Noun)", "Folje (Verb)", "Parafjalë / Pjesëz (Particle)", "Përemër (Pronoun)")
                    val correctGrammar = when {
                        target.grammarCode == "N" || target.grammar.contains("Emër", true) -> "Emër (Noun)"
                        target.grammarCode == "V" || target.grammar.contains("Folje", true) -> "Folje (Verb)"
                        target.grammarCode == "P" || target.grammar.contains("Parafjalë", true) -> "Parafjalë / Pjesëz (Particle)"
                        else -> "Përemër (Pronoun)"
                    }
                    val idx = grammarOpts.indexOf(correctGrammar).coerceAtLeast(0)
                    Triple(
                        "Cilës kategori gramatikore i përket fjala \"${target.arabic}\"?",
                        grammarOpts,
                        idx
                    )
                }
                QuizType.FILL_MISSING_WORD -> {
                    val opts = (distractors.map { it.arabic } + target.arabic).shuffled()
                    Triple(
                        "Gjej fjalën që plotëson ajetin në pozicionin #${target.position}: \"___ (${target.meaningSq})\"",
                        opts,
                        opts.indexOf(target.arabic)
                    )
                }
                QuizType.WORD_ORDER -> {
                    val opts = listOf("Pozicioni #${target.position}", "Pozicioni #${(target.position % 4) + 1}", "Pozicioni #${(target.position + 2) % 5 + 1}", "Pozicioni #${target.position + 3}")
                    Triple(
                        "Në cilin pozicion ndodhet fjala \"${target.arabic}\" në ajet?",
                        opts,
                        0
                    )
                }
            }

            questions.add(
                QuizQuestion(
                    id = "q_${i}_${target.position}",
                    type = quizType,
                    questionText = qText,
                    contextArabic = target.arabic,
                    targetWord = target,
                    options = options,
                    correctAnswerIndex = correctIdx,
                    explanation = "Fjala \"${target.arabic}\" (${target.transliteration}) do të thotë \"${target.meaningSq}\" me rrënjë '${target.root}'."
                )
            )
        }
        emit(questions)
    }.flowOn(Dispatchers.IO)
}
