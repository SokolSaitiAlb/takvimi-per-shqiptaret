package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.ReadingStatsEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.util.*

enum class RecommendationCategory {
    CONTINUE_SURAH,
    TAFSIR,
    FRIDAY_SPECIAL,
    RAMADAN_SPECIAL,
    DHIKR_DUA,
    LIBRARY_ARTICLE,
    HADITH
}

data class RecommendationItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val category: RecommendationCategory,
    val actionType: String, // "SURAH", "TAFSIR", "DHIKR", "DUA", "LIBRARY"
    val targetSurah: Int = 1,
    val targetVerse: Int = 1,
    val badgeLabel: String = ""
)

class QuranRecommendationEngineRepository(
    private val appDao: AppDao,
    private val quranRepository: QuranRepository
) {

    fun getSmartRecommendationsFlow(): Flow<List<RecommendationItem>> = flow {
        val list = mutableListOf<RecommendationItem>()
        val cal = Calendar.getInstance()
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // 6 is Friday in Java Calendar

        // 1. Continue Current Surah
        val stats = appDao.getReadingStats() ?: ReadingStatsEntity()
        val surahMeta = quranRepository.getSurahMeta(1) // Or last read surah
        if (surahMeta != null) {
            list.add(
                RecommendationItem(
                    id = "rec_continue_${surahMeta.number}",
                    title = "Vazhdo Leximin: ${surahMeta.albanianName}",
                    subtitle = "Sura ${surahMeta.number} • ${surahMeta.verses} Ajete",
                    description = "Vazhdoni leximin e Kuranit për të arritur synimin tuaj ditor!",
                    category = RecommendationCategory.CONTINUE_SURAH,
                    actionType = "SURAH",
                    targetSurah = surahMeta.number,
                    targetVerse = 1,
                    badgeLabel = "Me rendësi"
                )
            )
        }

        // 2. Friday Recommendation (Surah Al-Kahf)
        if (dayOfWeek == Calendar.FRIDAY) {
            list.add(
                RecommendationItem(
                    id = "rec_friday_kahf",
                    title = "Sunet i së Premtes: Sureja El-Kehf",
                    subtitle = "Sureja 18 (El-Kehf)",
                    description = "Leximi i Sures El-Kehf ditën e Xhuma është dritë midis dy xhumave.",
                    category = RecommendationCategory.FRIDAY_SPECIAL,
                    actionType = "SURAH",
                    targetSurah = 18,
                    targetVerse = 1,
                    badgeLabel = "Xhuma"
                )
            )
        }

        // 3. Recommended Tafsir for Surah Al-Fatiha & Ayat al-Kursi
        list.add(
            RecommendationItem(
                id = "rec_tafsir_kursi",
                title = "Studimi i Ajetit Kursi",
                subtitle = "Sura 2:255 (El-Bekare)",
                description = "Lexoni tefsirin dhe domethënien e ajetit më të madh në Kuran.",
                category = RecommendationCategory.TAFSIR,
                actionType = "TAFSIR",
                targetSurah = 2,
                targetVerse = 255,
                badgeLabel = "Tefsir"
            )
        )

        // 4. Dhikr & Dua Recommendation
        list.add(
            RecommendationItem(
                id = "rec_dhikr_morning",
                title = "Lutjet dhe Dhiqrt e Mëngjesit & Mbrëmjes",
                subtitle = "Mbrojtje dhe Qetësi Shpirtërore",
                description = "Plotësoni leximin kranor me dhiqrt e transmetuara nga Pejgamberi a.s.",
                category = RecommendationCategory.DHIKR_DUA,
                actionType = "DHIKR",
                badgeLabel = "Dhikr"
            )
        )

        // 5. Ramadan Special
        list.add(
            RecommendationItem(
                id = "rec_ramadan_khatm",
                title = "Planifikimi i Khatmit të Kuranit",
                subtitle = "Programi i Leximit",
                description = "Ndiqni planin 30-ditor për të përfunduar Kuranin e Shenjtë.",
                category = RecommendationCategory.RAMADAN_SPECIAL,
                actionType = "SURAH",
                targetSurah = 1,
                targetVerse = 1,
                badgeLabel = "Khatm"
            )
        )

        emit(list)
    }.flowOn(Dispatchers.IO)
}
