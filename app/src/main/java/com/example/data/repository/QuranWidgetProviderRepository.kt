package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.ReadingStatsEntity
import com.example.data.models.AyahItem
import com.example.data.models.SurahMeta
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.text.SimpleDateFormat
import java.util.*
import kotlin.random.Random

// Data classes representing Widget state payloads for App Widgets (Daily Ayah, Continue Reading, Today's Goal, Random Ayah)
data class DailyAyahWidgetData(
    val surahNumber: Int = 1,
    val surahNameAlbanian: String = "Fatiha",
    val verseNumber: Int = 1,
    val textArabic: String = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
    val textAlbanian: String = "Me emrin e Allahut, Mëshiruesit, Mëshirëbërësit!",
    val dateLabel: String = ""
)

data class ContinueReadingWidgetData(
    val surahNumber: Int = 1,
    val surahNameAlbanian: String = "Fatiha",
    val verseNumber: Int = 1,
    val progressPercentage: Float = 0f,
    val lastReadTimeFormatted: String = "Sot"
)

data class TodaysGoalWidgetData(
    val targetVerses: Int = 20,
    val completedVerses: Int = 0,
    val goalPercentage: Float = 0f,
    val streakDays: Int = 1,
    val isCompleted: Boolean = false
)

data class RandomAyahWidgetData(
    val surahNumber: Int = 1,
    val surahNameAlbanian: String = "Fatiha",
    val verseNumber: Int = 1,
    val textArabic: String = "",
    val textAlbanian: String = ""
)

/**
 * Repository architecture provider for App Widgets.
 * Prepares data payloads for Android Home Screen Glance/AppWidgets cleanly without UI binding.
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
        val maxVerses = surahMeta?.verses ?: 7
        val verseNum = random.nextInt(1, maxVerses + 1)

        val ayahs = quranRepository.getAyahItems(surahNum)
        val targetAyah = ayahs.find { it.verseNumber == verseNum } ?: ayahs.firstOrNull()

        emit(
            DailyAyahWidgetData(
                surahNumber = surahNum,
                surahNameAlbanian = surahMeta?.albanianName ?: "Sureja $surahNum",
                verseNumber = verseNum,
                textArabic = targetAyah?.arabic ?: "",
                textAlbanian = targetAyah?.translationSq ?: "",
                dateLabel = dateStr
            )
        )
    }.flowOn(Dispatchers.IO)

    fun getContinueReadingWidgetData(): Flow<ContinueReadingWidgetData> = flow {
        val stats = appDao.getReadingStats() ?: ReadingStatsEntity()
        val surahMeta = quranRepository.getSurahMeta(1)
        val totalVerses = surahMeta?.verses ?: 1
        val pct = (1f / totalVerses.toFloat()).coerceIn(0f, 1f) * 100f

        val dateFormat = SimpleDateFormat("HH:mm, d MMM", Locale.getDefault())
        val formattedTime = if (stats.lastReadTimestamp > 0) dateFormat.format(Date(stats.lastReadTimestamp)) else "Sot"

        emit(
            ContinueReadingWidgetData(
                surahNumber = 1,
                surahNameAlbanian = surahMeta?.albanianName ?: "Sureja 1",
                verseNumber = 1,
                progressPercentage = pct,
                lastReadTimeFormatted = formattedTime
            )
        )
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
        val surahNum = Random.nextInt(1, 115)
        val surahMeta = quranRepository.getSurahMeta(surahNum)
        val maxVerses = surahMeta?.verses ?: 7
        val verseNum = Random.nextInt(1, maxVerses + 1)

        val ayahs = quranRepository.getAyahItems(surahNum)
        val targetAyah = ayahs.find { it.verseNumber == verseNum } ?: ayahs.firstOrNull()

        emit(
            RandomAyahWidgetData(
                surahNumber = surahNum,
                surahNameAlbanian = surahMeta?.albanianName ?: "Sureja $surahNum",
                verseNumber = verseNum,
                textArabic = targetAyah?.arabic ?: "",
                textAlbanian = targetAyah?.translationSq ?: ""
            )
        )
    }.flowOn(Dispatchers.IO)
}
