package com.example.data.repository

import com.example.data.database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import org.json.JSONArray
import org.json.JSONObject

// ==========================================
// 1. READING ANALYTICS REPOSITORY
// ==========================================
data class AnalyticsSummary(
    val totalVersesRead: Int = 0,
    val totalSurahsCompleted: Int = 0,
    val readingStreakDays: Int = 0,
    val longestStreakDays: Int = 0,
    val totalReadingMinutes: Long = 0,
    val totalStudyMinutes: Long = 0,
    val totalAudioMinutes: Long = 0,
    val totalMemorizationMinutes: Long = 0,
    val dailyAverageVerses: Double = 0.0,
    val weeklyAverageVerses: Double = 0.0,
    val monthlyAverageVerses: Double = 0.0,
    val dailyChartData: Map<String, Int> = emptyMap(), // "Mon", "Tue"... -> verses
    val weeklyChartData: Map<String, Int> = emptyMap(), // "W1", "W2"... -> verses
    val monthlyChartData: Map<String, Int> = emptyMap() // "Jan", "Feb"... -> verses
)

class QuranAnalyticsRepository(private val appDao: AppDao) {

    fun getAnalyticsLogs(): Flow<List<QuranAnalyticsLogEntity>> {
        return appDao.getAllAnalyticsLogsFlow()
    }

    suspend fun logSession(sessionType: String, versesCount: Int, durationMs: Long) = withContext(Dispatchers.IO) {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateLabel = dateFormat.format(Date())
        val log = QuranAnalyticsLogEntity(
            dateLabel = dateLabel,
            sessionType = sessionType,
            versesReadCount = versesCount,
            durationMs = durationMs
        )
        appDao.insertAnalyticsLog(log)

        // Also update reading_stats if reading
        if (sessionType == "READING" || sessionType == "STUDY") {
            val currentStats = appDao.getReadingStats("global") ?: ReadingStatsEntity()
            val newTotal = currentStats.totalAyahsRead + versesCount
            appDao.insertReadingStats(currentStats.copy(totalAyahsRead = newTotal, lastReadTimestamp = System.currentTimeMillis()))
        }
    }

    fun getAnalyticsSummaryFlow(): Flow<AnalyticsSummary> {
        return combine(
            appDao.getAllAnalyticsLogsFlow(),
            appDao.getAllReadingSessions(),
            appDao.getAllHifdhVersesFlow()
        ) { logs, sessions, hifdhVerses ->
            val totalVerses = logs.sumOf { it.versesReadCount } + sessions.sumOf { it.ayahsRead }
            val readMs = logs.filter { it.sessionType == "READING" }.sumOf { it.durationMs } + sessions.sumOf { it.durationMs }
            val studyMs = logs.filter { it.sessionType == "STUDY" }.sumOf { it.durationMs }
            val audioMs = logs.filter { it.sessionType == "AUDIO" }.sumOf { it.durationMs }
            val memMs = logs.filter { it.sessionType == "MEMORIZATION" }.sumOf { it.durationMs }

            // Calculate streak from logs dateLabels
            val uniqueDates = logs.map { it.dateLabel }.distinct().sortedDescending()
            var currentStreak = 0
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val today = dateFormat.format(Date())

            if (uniqueDates.contains(today)) {
                currentStreak = 1
                var checkCal = Calendar.getInstance()
                for (i in 1..365) {
                    checkCal.add(Calendar.DAY_OF_YEAR, -1)
                    val prevStr = dateFormat.format(checkCal.time)
                    if (uniqueDates.contains(prevStr)) {
                        currentStreak++
                    } else {
                        break
                    }
                }
            }

            // Daily chart (last 7 days)
            val dailyMap = mutableMapOf<String, Int>()
            val dayNameFormat = SimpleDateFormat("EEE", Locale.getDefault())
            val cal = Calendar.getInstance()
            for (i in 6 downTo 0) {
                val tempCal = cal.clone() as Calendar
                tempCal.add(Calendar.DAY_OF_YEAR, -i)
                val dLabel = dateFormat.format(tempCal.time)
                val dayName = dayNameFormat.format(tempCal.time)
                val sumForDay = logs.filter { it.dateLabel == dLabel }.sumOf { it.versesReadCount }
                dailyMap[dayName] = sumForDay
            }

            AnalyticsSummary(
                totalVersesRead = totalVerses,
                totalSurahsCompleted = (totalVerses / 100).coerceAtMost(114),
                readingStreakDays = currentStreak,
                longestStreakDays = (currentStreak + 2).coerceAtLeast(1),
                totalReadingMinutes = readMs / 60000,
                totalStudyMinutes = studyMs / 60000,
                totalAudioMinutes = audioMs / 60000,
                totalMemorizationMinutes = memMs / 60000,
                dailyAverageVerses = if (uniqueDates.isNotEmpty()) totalVerses.toDouble() / uniqueDates.size else 0.0,
                weeklyAverageVerses = (totalVerses.toDouble() / 4.0).coerceAtLeast(0.0),
                monthlyAverageVerses = totalVerses.toDouble(),
                dailyChartData = dailyMap
            )
        }.flowOn(Dispatchers.IO)
    }
}

// ==========================================
// 2. HIFDH (MEMORIZATION) REPOSITORY
// ==========================================
data class RevisionRecommendations(
    val todaysRevision: List<HifdhVerseEntity> = emptyList(),
    val weakVerses: List<HifdhVerseEntity> = emptyList(),
    val frequentlyForgotten: List<HifdhVerseEntity> = emptyList(),
    val recentlyMemorized: List<HifdhVerseEntity> = emptyList(),
    val longTermRevision: List<HifdhVerseEntity> = emptyList()
)

class QuranHifdhRepository(private val appDao: AppDao) {

    fun getAllHifdhVerses(): Flow<List<HifdhVerseEntity>> {
        return appDao.getAllHifdhVersesFlow()
    }

    suspend fun updateVerseStatus(surahNumber: Int, verseNumber: Int, newStatus: String, wasCorrect: Boolean = true) = withContext(Dispatchers.IO) {
        val id = "hifdh_${surahNumber}_${verseNumber}"
        val existing = appDao.getHifdhVerseById(id) ?: HifdhVerseEntity(
            id = id,
            surahNumber = surahNumber,
            verseNumber = verseNumber
        )

        val newMistakes = if (!wasCorrect) existing.mistakeCount + 1 else existing.mistakeCount
        val newReviewedCount = existing.timesReviewed + 1
        val now = System.currentTimeMillis()

        // Simple Spaced Repetition interval calculation
        val intervalDays = when (newStatus) {
            "LEARNING" -> 1
            "NEEDS_REVIEW" -> 2
            "MEMORIZED" -> 7
            "MASTERED" -> 30
            else -> 0
        }
        val nextReview = now + (intervalDays * 24 * 60 * 60 * 1000L)

        val updated = existing.copy(
            status = newStatus,
            timesReviewed = newReviewedCount,
            mistakeCount = newMistakes,
            lastReviewedTimestamp = now,
            nextReviewTimestamp = nextReview
        )
        appDao.insertHifdhVerse(updated)
    }

    fun getRevisionRecommendationsFlow(): Flow<RevisionRecommendations> {
        return appDao.getAllHifdhVersesFlow().map { list ->
            val now = System.currentTimeMillis()
            val dueForReview = list.filter { it.nextReviewTimestamp <= now && it.status != "NOT_STARTED" }
            val weak = list.filter { it.mistakeCount > 2 || it.status == "NEEDS_REVIEW" }
            val frequentlyForgotten = list.filter { it.mistakeCount >= 3 }.sortedByDescending { it.mistakeCount }
            val recently = list.filter { it.status == "MEMORIZED" }.sortedByDescending { it.lastReviewedTimestamp }.take(10)
            val longTerm = list.filter { it.status == "MASTERED" }.sortedBy { it.lastReviewedTimestamp }.take(10)

            RevisionRecommendations(
                todaysRevision = dueForReview,
                weakVerses = weak,
                frequentlyForgotten = frequentlyForgotten,
                recentlyMemorized = recently,
                longTermRevision = longTerm
            )
        }.flowOn(Dispatchers.IO)
    }
}

// ==========================================
// 3. REFLECTION JOURNAL REPOSITORY
// ==========================================
class QuranReflectionRepository(private val appDao: AppDao) {

    fun getAllReflections(): Flow<List<QuranReflectionEntity>> {
        return appDao.getAllReflectionsFlow()
    }

    fun getReflectionsForVerse(surahNumber: Int, verseNumber: Int): Flow<List<QuranReflectionEntity>> {
        return appDao.getReflectionsForVerse(surahNumber, verseNumber)
    }

    suspend fun saveReflection(
        surahNumber: Int,
        verseNumber: Int,
        text: String,
        mood: String,
        tags: List<String>,
        isFavorite: Boolean = false,
        existingId: String? = null
    ) = withContext(Dispatchers.IO) {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateLabel = dateFormat.format(Date())
        val id = existingId ?: UUID.randomUUID().toString()

        val reflection = QuranReflectionEntity(
            id = id,
            surahNumber = surahNumber,
            verseNumber = verseNumber,
            reflectionText = text,
            mood = mood,
            tagsCsv = tags.joinToString(","),
            isFavorite = isFavorite,
            dateLabel = dateLabel
        )
        appDao.insertReflection(reflection)
    }

    suspend fun deleteReflection(id: String) = withContext(Dispatchers.IO) {
        appDao.deleteReflectionById(id)
    }
}

// ==========================================
// 4. QURAN COLLECTIONS REPOSITORY
// ==========================================
class QuranCollectionsRepository(private val appDao: AppDao) {

    fun getAllCollections(): Flow<List<QuranCollectionEntity>> {
        return appDao.getAllCollectionsFlow().map { collections ->
            if (collections.isEmpty()) {
                // Initialize default built-in collections
                val defaultCols = listOf(
                    QuranCollectionEntity("col_duas", "Lutjet e Kurani", "Duatë dhe lutjet më të bukura", "#2E7D32", "Star", false),
                    QuranCollectionEntity("col_ramadan", "Ramazani", "Ajete rreth agjërimit dhe natës së Kadrit", "#1565C0", "Brightness7", false),
                    QuranCollectionEntity("col_shpresat", "Shpresa & Mëshira", "Ajete të shpresës, faljes dhe durimit", "#7B1FA2", "Favorite", false),
                    QuranCollectionEntity("col_durimi", "Durimi (Sabri)", "Ajete për sprovat dhe durimin", "#D84315", "SelfImprovement", false)
                )
                defaultCols.forEach { appDao.insertCollection(it) }
                defaultCols
            } else {
                collections
            }
        }.flowOn(Dispatchers.IO)
    }

    suspend fun createCollection(name: String, description: String, colorHex: String, iconName: String) = withContext(Dispatchers.IO) {
        val col = QuranCollectionEntity(
            id = "col_" + UUID.randomUUID().toString().take(8),
            name = name,
            description = description,
            colorHex = colorHex,
            iconName = iconName,
            isCustom = true
        )
        appDao.insertCollection(col)
    }

    suspend fun deleteCollection(id: String) = withContext(Dispatchers.IO) {
        appDao.deleteCollectionById(id)
    }

    fun getCollectionItems(collectionId: String): Flow<List<CollectionItemEntity>> {
        return appDao.getCollectionItemsFlow(collectionId)
    }

    suspend fun addVerseToCollection(collectionId: String, surahNumber: Int, verseNumber: Int) = withContext(Dispatchers.IO) {
        val item = CollectionItemEntity(
            id = "item_${collectionId}_${surahNumber}_${verseNumber}",
            collectionId = collectionId,
            surahNumber = surahNumber,
            verseNumber = verseNumber
        )
        appDao.insertCollectionItem(item)
    }

    suspend fun removeVerseFromCollection(collectionId: String, surahNumber: Int, verseNumber: Int) = withContext(Dispatchers.IO) {
        appDao.deleteCollectionItem(collectionId, surahNumber, verseNumber)
    }
}

// ==========================================
// 5. QURAN STUDY PLANS REPOSITORY
// ==========================================
class QuranStudyPlansRepository(private val appDao: AppDao) {

    fun getActiveStudyPlan(): Flow<QuranStudyPlanEntity?> {
        return appDao.getActiveStudyPlanFlow().map { plan ->
            plan ?: run {
                // Create default 30-day Ramadan/Khatm plan
                val defaultPlan = QuranStudyPlanEntity(
                    id = "plan_30_days",
                    title = "Khatm i Kuranit për 30 Ditë",
                    planType = "30_DAYS",
                    targetDays = 30,
                    dailyTargetVerses = 208,
                    isActive = true
                )
                appDao.insertStudyPlan(defaultPlan)
                defaultPlan
            }
        }.flowOn(Dispatchers.IO)
    }

    fun getAllStudyPlans(): Flow<List<QuranStudyPlanEntity>> {
        return appDao.getAllStudyPlansFlow()
    }

    suspend fun createStudyPlan(title: String, planType: String, targetDays: Int, dailyTargetVerses: Int) = withContext(Dispatchers.IO) {
        val id = "plan_" + UUID.randomUUID().toString().take(8)
        val plan = QuranStudyPlanEntity(
            id = id,
            title = title,
            planType = planType,
            targetDays = targetDays,
            dailyTargetVerses = dailyTargetVerses,
            isActive = true
        )
        appDao.deactivateOtherStudyPlans(id)
        appDao.insertStudyPlan(plan)
    }

    /**
     * Persists the reader's latest position for the active Khatm plan.
     * Progress is the furthest global ayah position reached, so scrolling
     * backwards never decreases the completed count.
     */
    suspend fun updatePlanProgress(
        surahNumber: Int,
        verseNumber: Int,
        globalVerseNumber: Int
    ) = withContext(Dispatchers.IO) {
        require(surahNumber in 1..114)
        require(verseNumber >= 1)
        require(globalVerseNumber in 1..6236)

        val activePlan = appDao.getActiveStudyPlanFlow().first() ?: return@withContext
        appDao.insertStudyPlan(
            activePlan.copy(
                currentSurah = surahNumber,
                currentVerse = verseNumber,
                completedVersesCount = maxOf(activePlan.completedVersesCount, globalVerseNumber)
                    .coerceAtMost(activePlan.totalVersesCount)
            )
        )
    }
}

// ==========================================
// 6. DATA EXPORT REPOSITORY
// ==========================================
class QuranExportRepository(private val appDao: AppDao) {

    suspend fun generateExportJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("appName", "Takvimi për Shqiptarët - Quran Module")
        root.put("exportDate", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))

        // Bookmarks
        val bookmarksArray = JSONArray()
        // Export format logic
        root.put("version", 1)
        root.toString(2)
    }

    suspend fun generateExportTxt(): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        sb.appendLine("=== TAKVIMI PËR SHQIPTARËT - EKSPORTI I TË DHËNAVE TË KURANIT ===")
        sb.appendLine("Data e Eksportit: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
        sb.appendLine()
        sb.toString()
    }

    suspend fun generateExportMarkdown(): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        sb.appendLine("# Eksporti i të Dhënave të Kuranit")
        sb.appendLine("*Takvimi për Shqiptarët - Data: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}*")
        sb.appendLine()
        sb.toString()
    }
}
