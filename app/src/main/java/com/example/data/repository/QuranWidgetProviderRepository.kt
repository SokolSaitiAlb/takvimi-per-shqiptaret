package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.ReadingStatsEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

// Data classes representing Widget state payloads for App Widgets (Daily Ayah, Continue Reading, Today's Goal, Random Ayah)
data class DailyAyahWidgetData(
    val surahNumber: Int = 0,
    val surahNameAlbanian: String = "",
    val verseNumber: Int = 0,
    val textArabic: String = "",
    val textAlbanian: String = "",
    val dateLabel: String = "",
    val isContentAvailable: Boolean = false
)

data class ContinueReadingWidgetData(
    val surahNumber: Int = 0,
    val surahNameAlbanian: String = "",
    val verseNumber: Int = 0,
    val progressPercentage: Float = 0f,
    val lastReadTimeFormatted: String = "Sot",
    val isContentAvailable: Boolean = false
)

data class TodaysGoalWidgetData(
    val targetVerses: Int = 20,
    val completedVerses: Int = 0,
    val goalPercentage: Float = 0f,
    val streakDays: Int = 1,
    val isCompleted: Boolean = false
)

data class RandomAyahWidgetData(
    val surahNumber: Int = 0,
    val surahNameAlbanian: String = "",
    val verseNumber: Int = 0,
    val textArabic: String = "",
    val textAlbanian: String = "",
    val isContentAvailable: Boolean = false
)

/**
 * Repository architecture provider for App Widgets.
 * Prepares data payloads for Android Home Screen Glance/AppWidgets cleanly without UI binding.
 * Quran text is emitted only from available/cleared content; no hardcoded Quran text fallback.
 */
class QuranWidgetProviderRepository(
    private val appDao: AppDao,
    private val quranRepository: QuranRepository
) {

    fun getDailyAyahWidgetData(): Flow<DailyAyahWidgetData> = flow {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val dateStr = dateFormat.format(Date())
        val daySeed = dateStr.hashCode().toLong()
        val random = Random(daySeed)
        val surahNum = random.nextInt(1, 115)
        val surahMeta = quranRepository.getSurahMeta(surahNum)
        val ayahs = if (surahMeta != null) quranRepository.getAyahItems(surahNum) else emptyList()
        val targetAyah = ayahs.firstOrNull()
        if (surahMeta != null && targetAyah != null) {
            emit(
                DailyAyahWidgetData(
                    surahNumber = surahNum,
                    surahNameAlbanian = surahMeta.albanianName,
                    verseNumber = targetAyah.verseNumber,
                    textArabic = targetAyah.arabic,
                    textAlbanian = targetAyah.translationSq,
                    dateLabel = dateStr,
                    isContentAvailable = true
                )
            )
        } else {
            emit(DailyAyahWidgetData(dateLabel = dateStr, isContentAvailable = false))
        }
    }.flowOn(Dispatchers.IO)

    fun getContinueReadingWidgetData(): Flow<ContinueReadingWidgetData> = flow {
        val stats = appDao.getReadingStats() ?: ReadingStatsEntity()
        val surahMeta = quranRepository.getSurahMeta(1)
        val dateFormat = SimpleDateFormat("HH:mm, d MMM", Locale.getDefault())
        val formattedTime = if (stats.lastReadTimestamp > 0) dateFormat.format(Date(stats.lastReadTimestamp)) else "Sot"
        if (surahMeta != null) {
            val totalVerses = surahMeta.verses.coerceAtLeast(1)
            val pct = (1f / totalVerses.toFloat()).coerceIn(0f, 1f) * 100f
            emit(
                ContinueReadingWidgetData(
                    surahNumber = 1,
                    surahNameAlbanian = surahMeta.albanianName,
                    verseNumber = 1,
                    progressPercentage = pct,
                    lastReadTimeFormatted = formattedTime,
                    isContentAvailable = true
                )
            )
        } else {
            emit(
                ContinueReadingWidgetData(
                    lastReadTimeFormatted = formattedTime,
                    isContentAvailable = false
                )
            )
        }
    }.flowOn(Dispatchers.IO)

    fun getTodaysGoalWidgetData(): Flow<TodaysGoalWidgetData> = flow {
        val stats = appDao.getReadingStats() ?: ReadingStatsEntity()
        val target = 20
        val completed = stats.totalAyahsRead.coerceAtMost(target)
        val pct = (completed.toFloat() / target.toFloat()).coerceIn(0f, 1f) * 100f

        emit(
            TodaysGoalWidgetData(
                targetVerses = target,
                completedVerses = completed,
                goalPercentage = pct,
                streakDays = stats.streakDays,
                isCompleted = completed >= target
            )
        )
    }.flowOn(Dispatchers.IO)

    fun getRandomAyahWidgetData(): Flow<RandomAyahWidgetData> = flow {
        val surahMeta = quranRepository.getSurahMetaList().firstOrNull()
        if (surahMeta == null) {
            emit(RandomAyahWidgetData(isContentAvailable = false))
            return@flow
        }
        val surahNum = surahMeta.number
        val ayahs = quranRepository.getAyahItems(surahNum)
        val targetAyah = ayahs.firstOrNull()
        if (targetAyah != null) {
            emit(
                RandomAyahWidgetData(
                    surahNumber = surahNum,
                    surahNameAlbanian = surahMeta.albanianName,
                    verseNumber = targetAyah.verseNumber,
                    textArabic = targetAyah.arabic,
                    textAlbanian = targetAyah.translationSq,
                    isContentAvailable = true
                )
            )
        } else {
            emit(RandomAyahWidgetData(isContentAvailable = false))
        }
    }.flowOn(Dispatchers.IO)
}
