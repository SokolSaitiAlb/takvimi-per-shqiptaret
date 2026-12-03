package com.example.data.repository

import com.example.data.database.AppDatabase
import com.example.data.database.TriviaStatsEntity
import kotlinx.coroutines.flow.Flow

data class TriviaQuestion(
    val id: String,
    val category: String, // "Quran", "Hadith", "Prophets", "Sahabah", "Fiqh", "Aqidah", "Seerah", "History", "Mosques", "Ramadan", "Hajj", "Manners"
    val difficulty: String, // "Easy", "Medium", "Hard", "Expert"
    val questionType: String, // "MULTIPLE_CHOICE", "TRUE_FALSE", "GUESS_AYAH", "GUESS_PROPHET"
    val questionText: String,
    val options: List<String>,
    val correctAnswerIndex: Int,
    val explanation: String
)

class TriviaRepository(private val db: AppDatabase) {
    private val dao = db.appDao()

    val triviaStats: Flow<TriviaStatsEntity?> = dao.getTriviaStatsFlow()

    suspend fun getOrCreateStats(): TriviaStatsEntity {
        return dao.getTriviaStats() ?: TriviaStatsEntity().also { dao.insertTriviaStats(it) }
    }

    suspend fun recordQuizScore(xpEarned: Int, isPerfectScore: Boolean, starsEarned: Int) {
        val current = getOrCreateStats()
        val newXp = current.xp + xpEarned
        val newLevel = (newXp / 100) + 1
        val newStars = current.stars + starsEarned
        val newPerfects = if (isPerfectScore) current.perfectScores + 1 else current.perfectScores
        val newQuizzes = current.totalQuizzes + 1
        val newStreak = current.streak + 1
        val maxStreak = maxOf(newStreak, current.maxStreak)

        val updated = current.copy(
            xp = newXp,
            level = newLevel,
            stars = newStars,
            perfectScores = newPerfects,
            totalQuizzes = newQuizzes,
            streak = newStreak,
            maxStreak = maxStreak
        )
        dao.insertTriviaStats(updated)

        // Check for trivia achievement
        if (newQuizzes >= 1) {
            dao.insertAchievement(com.example.data.database.AchievementEntity("first_quiz", "Kuinti i Parë", "Përfunduat kuizin tuaj të parë islam!", "TRIVIA"))
        }
        if (isPerfectScore) {
            dao.insertAchievement(com.example.data.database.AchievementEntity("perfect_quiz", "Pikë të Plotë", "Arritët 100% pikë në një kuiz!", "TRIVIA"))
        }
    }

    fun getQuestionsForCategoryAndDifficulty(category: String, difficulty: String): List<TriviaQuestion> {
        val all = getSampleQuestions()
        return all.filter { 
            (category == "Të gjitha" || it.category.equals(category, ignoreCase = true)) &&
            (difficulty == "Të gjitha" || it.difficulty.equals(difficulty, ignoreCase = true))
        }
    }

    fun getSampleQuestions(): List<TriviaQuestion> {
        return listOf(
            TriviaQuestion(
                id = "q1",
                category = "Quran",
                difficulty = "Easy",
                questionType = "MULTIPLE_CHOICE",
                questionText = "Sa sure ka në Kur'anin Fisnik?",
                options = listOf("114", "110", "120", "99"),
                correctAnswerIndex = 0,
                explanation = "Kur'ani Fisnik përbëhet nga gjithsej 114 sure të shpallura gjatë 23 viteve."
            ),
            TriviaQuestion(
                id = "q2",
                category = "Prophets",
                difficulty = "Easy",
                questionType = "MULTIPLE_CHOICE",
                questionText = "Cili ishte Pejgamberi i parë i Allahut?",
                options = listOf("Ademi (a.s.)", "Nuhu (a.s.)", "Ibrahimi (a.s.)", "Muhammedi (s.a.w.s.)"),
                correctAnswerIndex = 0,
                explanation = "Ademi (a.s.) ishte njeriu i parë dhe Pejgamberi i parë në tokë."
            ),
            TriviaQuestion(
                id = "q3",
                category = "Hadith",
                difficulty = "Medium",
                questionType = "MULTIPLE_CHOICE",
                questionText = "Kush njihet si transmetuesi me më së shumti hadithe nga Sahabët?",
                options = listOf("Ebu Hurejra (r.a.)", "Aishja (r.a.)", "Ebu Bekri (r.a.)", "Omeri (r.a.)"),
                correctAnswerIndex = 0,
                explanation = "Ebu Hurejra (r.a.) ka transmetuar mbi 5,300 hadithe nga Pejgamberi (s.a.w.s.)."
            ),
            TriviaQuestion(
                id = "q4",
                category = "Seerah",
                difficulty = "Easy",
                questionType = "MULTIPLE_CHOICE",
                questionText = "Në cilin vit lindi Pejgamberi Muhammed (s.a.w.s.)?",
                options = listOf("570 e.s. (Viti i Elefantit)", "622 e.s.", "610 e.s.", "550 e.s."),
                correctAnswerIndex = 0,
                explanation = "Pejgamberi (s.a.w.s.) lindi në Mekë në Vitin e Elefantit (~570 e.s.)."
            ),
            TriviaQuestion(
                id = "q5",
                category = "Ramadan",
                difficulty = "Easy",
                questionType = "TRUE_FALSE",
                questionText = "Agjërimi i muajit të Ramazanit është shtylla e tretë e Islamit.",
                options = listOf("E Vërtetë", "E Gabuar"),
                correctAnswerIndex = 0,
                explanation = "Agjërimi i Ramazanit është një nga pesë shtyllat kryesore të Islamit."
            ),
            TriviaQuestion(
                id = "q6",
                category = "Fiqh",
                difficulty = "Medium",
                questionType = "MULTIPLE_CHOICE",
                questionText = "Sa namaze të obligueshme (farz) falim në ditë?",
                options = listOf("5", "3", "7", "4"),
                correctAnswerIndex = 0,
                explanation = "Namazet farz ditore janë 5: Sabahu, Dreka, Ikindia, Akshami dhe Ishia."
            ),
            TriviaQuestion(
                id = "q7",
                category = "Aqidah",
                difficulty = "Medium",
                questionType = "MULTIPLE_CHOICE",
                questionText = "Sa janë kushtet e Besimit (Imanit)?",
                options = listOf("6", "5", "4", "7"),
                correctAnswerIndex = 0,
                explanation = "Besimi përbëhet nga 6 kushte: Besimi në Allahun, Engjëjt, Librat, Pejgamberët, Ditën e Gjykimit dhe Kaderin."
            ),
            TriviaQuestion(
                id = "q8",
                category = "Mosques",
                difficulty = "Easy",
                questionType = "MULTIPLE_CHOICE",
                questionText = "Cila është xhamia e parë e ndërtuar në historinë e Islamit?",
                options = listOf("Xhamia e Kubasë", "Xhamia el-Haram", "Xhamia e Pejgamberit", "Xhamia el-Aksa"),
                correctAnswerIndex = 0,
                explanation = "Xhamia e Kubasë afër Medinës ishte xhamia e parë e ndërtuar nga Pejgamberi (s.a.w.s.)."
            )
        )
    }
}
