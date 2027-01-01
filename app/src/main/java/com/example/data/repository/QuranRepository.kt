package com.example.data.repository

import android.content.Context
import com.example.data.database.AppDao
import com.example.data.database.ReadingSessionEntity
import com.example.data.database.ReadingStatsEntity
import com.example.data.models.AyahItem
import com.example.data.models.QuranSearchTarget
import com.example.data.models.SearchResult
import com.example.data.models.Surah
import com.example.data.models.SurahMeta
import com.example.data.models.Verse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.random.Random

interface QuranRepository {
    fun getSurahs(): List<Surah>
    fun getSurahVerses(surahNumber: Int): List<Verse>
    fun getDailyAyah(): Flow<Pair<Surah, Verse>>
    
    // Statistics & Streak features
    fun getAllReadingSessions(): Flow<List<ReadingSessionEntity>>
    fun getReadingStatsFlow(): Flow<ReadingStatsEntity>
    suspend fun recordReadingSession(surahNumber: Int, ayahsRead: Int, durationMs: Long)

    // Phase 12A Enhancements
    fun getSurahMetaList(): List<SurahMeta>
    fun getSurahMeta(number: Int): SurahMeta?
    fun getAyahItems(surahNumber: Int): List<AyahItem>
    fun getRandomAyah(): Pair<SurahMeta, AyahItem>?
    fun searchQuranFull(query: String, target: QuranSearchTarget = QuranSearchTarget.ALL): List<SearchResult>
}

class QuranRepositoryImpl(
    private val appDao: AppDao,
    private val assetRepository: AssetRepository,
    context: Context? = null
) : QuranRepository {

    private val metadataLoader: QuranMetadataLoader? = context?.let { QuranMetadataLoader(it) }
    private val qulRepository: QulContentRepository? = context?.let { QulContentRepository(it) }

    override fun getSurahs(): List<Surah> {
        return assetRepository.getSurahs()
    }

    override fun getSurahVerses(surahNumber: Int): List<Verse> {
        return assetRepository.getSurahVerses(surahNumber)
    }

    override fun getSurahMetaList(): List<SurahMeta> {
        if (metadataLoader != null) {
            return metadataLoader.loadAllSurahs()
        }
        return getSurahs().map { s ->
            SurahMeta(
                number = s.number,
                name = s.name,
                albanianName = s.name,
                englishName = s.name,
                meaning = s.meaning,
                arabic = s.arabic,
                verses = s.verses,
                revelation = s.revelation
            )
        }
    }

    override fun getSurahMeta(number: Int): SurahMeta? {
        return metadataLoader?.getSurah(number) ?: getSurahMetaList().firstOrNull { it.number == number }
    }

    override fun getAyahItems(surahNumber: Int): List<AyahItem> {
        val verses = getSurahVerses(surahNumber)
        if (verses.isEmpty()) return emptyList()
        val meta = getSurahMeta(surahNumber)
        val qulTexts = qulRepository?.getUthmaniAyahText(surahNumber).orEmpty()
        val useQulArabic = qulTexts.isNotEmpty()
        return verses.mapNotNull { v ->
            val arabic = if (useQulArabic) {
                qulTexts[v.verse] ?: return@mapNotNull null
            } else {
                v.arabic
            }
            if (arabic.isBlank() || v.albanian.isBlank()) return@mapNotNull null
            AyahItem(
                surahNumber = surahNumber,
                verseNumber = v.verse,
                arabic = arabic,
                translationSq = v.albanian,
                page = 1,
                juz = meta?.juzStart ?: 1,
                hizb = meta?.hizbStart ?: 1,
                sajdah = meta?.hasSajdah ?: false,
                footnotes = v.footnotes
            )
        }
    }

    override fun getRandomAyah(): Pair<SurahMeta, AyahItem>? {
        val candidates = getSurahMetaList().mapNotNull { meta ->
            val ayahs = getAyahItems(meta.number)
            if (ayahs.isEmpty()) null else Pair(meta, ayahs)
        }
        if (candidates.isEmpty()) return null
        val (surah, ayahs) = candidates[Random.nextInt(candidates.size)]
        return Pair(surah, ayahs[Random.nextInt(ayahs.size)])
    }

    override fun searchQuranFull(query: String, target: QuranSearchTarget): List<SearchResult> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()

        val results = mutableListOf<SearchResult>()
        val surahMetas = getSurahMetaList()

        // Match surah names
        if (target == QuranSearchTarget.ALL || target == QuranSearchTarget.SURAH_NAMES) {
            val qNum = q.toIntOrNull()
            surahMetas.forEach { s ->
                val matchesName = s.name.lowercase().contains(q) ||
                        s.albanianName.lowercase().contains(q) ||
                        s.englishName.lowercase().contains(q) ||
                        s.meaning.lowercase().contains(q) ||
                        s.arabic.contains(q) ||
                        (qNum != null && s.number == qNum)

                if (matchesName) {
                    results.add(
                        SearchResult(
                            surahNumber = s.number,
                            surahName = s.albanianName,
                            verseNumber = 1,
                            arabicText = s.arabic,
                            albanianText = "${s.meaning} • ${s.verses} Ajete (${s.revelation})",
                            matchedField = SearchResult.MatchedField.SURAH_NAME
                        )
                    )
                }
            }
        }

        // Match verse texts
        if (target == QuranSearchTarget.ALL || target == QuranSearchTarget.TRANSLATION || target == QuranSearchTarget.ARABIC) {
            for (s in surahMetas) {
                if (results.size >= 80) break // Cap search count for speed
                val ayahs = getAyahItems(s.number)
                for (a in ayahs) {
                    val matchSq = (target == QuranSearchTarget.ALL || target == QuranSearchTarget.TRANSLATION) &&
                            a.translationSq.lowercase().contains(q)
                    val matchAr = (target == QuranSearchTarget.ALL || target == QuranSearchTarget.ARABIC) &&
                            a.arabic.contains(q)

                    if (matchSq || matchAr) {
                        results.add(
                            SearchResult(
                                surahNumber = s.number,
                                surahName = s.albanianName,
                                verseNumber = a.verseNumber,
                                arabicText = a.arabic,
                                albanianText = a.translationSq,
                                matchedField = if (matchAr) SearchResult.MatchedField.ARABIC else SearchResult.MatchedField.ALBANIAN
                            )
                        )
                    }
                }
            }
        }


        return results
    }

    override fun getDailyAyah(): Flow<Pair<Surah, Verse>> = flow {
        val surahList = getSurahs()
        if (surahList.isNotEmpty()) {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            // Deterministically select a Daily Ayah from cleared, available content only.
            val startIndex = dayOfYear % surahList.size
            for (offset in surahList.indices) {
                val selectedSurah = surahList[(startIndex + offset) % surahList.size]
                val verses = getSurahVerses(selectedSurah.number)
                if (verses.isNotEmpty()) {
                    val verseIndex = dayOfYear % verses.size
                    emit(Pair(selectedSurah, verses[verseIndex]))
                    return@flow
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    override fun getAllReadingSessions(): Flow<List<ReadingSessionEntity>> {
        return appDao.getAllReadingSessions()
    }

    override fun getReadingStatsFlow(): Flow<ReadingStatsEntity> = flow {
        val stats = appDao.getReadingStats() ?: ReadingStatsEntity()
        emit(stats)
    }.flowOn(Dispatchers.IO)

    override suspend fun recordReadingSession(surahNumber: Int, ayahsRead: Int, durationMs: Long) = withContext(Dispatchers.IO) {
        // 1. Insert the reading session
        val session = ReadingSessionEntity(
            surahNumber = surahNumber,
            ayahsRead = ayahsRead,
            durationMs = durationMs,
            timestamp = System.currentTimeMillis()
        )
        appDao.insertReadingSession(session)

        // 2. Refresh and update global reading statistics and streak days
        val currentStats = appDao.getReadingStats() ?: ReadingStatsEntity()
        val now = System.currentTimeMillis()
        var streak = currentStats.streakDays

        if (currentStats.lastReadTimestamp > 0) {
            val diffMs = now - currentStats.lastReadTimestamp
            val diffDays = TimeUnit.MILLISECONDS.toDays(diffMs)

            streak = when {
                diffDays == 0L -> streak
                diffDays == 1L -> streak + 1
                else -> 1
            }
        } else {
            streak = 1
        }

        val updatedStats = ReadingStatsEntity(
            id = "global",
            streakDays = if (streak <= 0) 1 else streak,
            lastReadTimestamp = now,
            totalAyahsRead = currentStats.totalAyahsRead + ayahsRead
        )
        appDao.insertReadingStats(updatedStats)
    }
}

