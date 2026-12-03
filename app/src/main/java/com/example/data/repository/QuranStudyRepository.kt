package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.QuranHighlightEntity
import com.example.data.database.QuranNoteEntity
import com.example.data.database.QuranStudyProgressEntity
import com.example.data.models.RelatedHadith
import com.example.data.models.RelatedVerse
import com.example.data.models.SurahHistoricalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

interface QuranStudyRepository {
    fun getSurahHistoricalContext(surah: Int): Flow<SurahHistoricalContext>
    fun getRelatedHadiths(surah: Int, ayah: Int): Flow<List<RelatedHadith>>
    fun getRelatedVerses(surah: Int, ayah: Int): Flow<List<RelatedVerse>>
    
    // User notes, highlights, study progress
    fun getUserNote(surah: Int, ayah: Int): Flow<QuranNoteEntity?>
    suspend fun saveUserNote(surah: Int, ayah: Int, noteText: String)
    suspend fun deleteUserNote(surah: Int, ayah: Int)
    
    fun getHighlight(surah: Int, ayah: Int): Flow<QuranHighlightEntity?>
    suspend fun setHighlightColor(surah: Int, ayah: Int, colorHex: String?)

    fun getStudyProgress(): Flow<QuranStudyProgressEntity>
    suspend fun updateStudyProgress(surah: Int, ayah: Int, additionalStudyTimeMs: Long)
}

class QuranStudyRepositoryImpl(
    private val appDao: AppDao,
    private val tafsirRepository: TafsirRepository,
    private val quranRepository: QuranRepository? = null
) : QuranStudyRepository {

    override fun getSurahHistoricalContext(surah: Int): Flow<SurahHistoricalContext> = flow {
        val meta = quranRepository?.getSurahMeta(surah)
        val surahName = meta?.albanianName ?: "Sure $surah"
        val isMekke = meta?.revelation?.contains("Mek", ignoreCase = true) ?: true
        val place = if (isMekke) "Mekë" else "Medinë"
        val order = meta?.revelationOrder ?: surah

        val context = SurahHistoricalContext(
            surahNumber = surah,
            surahName = surahName,
            placeOfRevelation = place,
            revelationOrder = order,
            historicalBackground = if (isMekke) {
                "Sureja $surahName është shpallur në periudhën e hershme të Mektit kur myslimanët po përballeshin me goditje sociale dhe ekonomike. Shpallja solli shpresë, fortësi shpirtërore dhe qëndrueshmëri."
            } else {
                "Sureja $surahName është shpallur në Medinë pas Hixhretit. Ajo trajton ndërtimin e shtetit Islam, ligjet shoqërore, mbrojtjen e besimit dhe marrëdhëniet midis bashkësive."
            },
            mainAudience = if (isMekke) "Banojtë e Mekës, Sahabët e hershëm dhe njerëzimi i përgjithshëm" else "Shoqëria myslimane në Medinë, besimtarët dhe Njerëzit e Librit",
            keyEvents = listOf(
                "Fillimi i shpalljes me mesazhe të qarta të Tevhidit",
                "Mbrojtja e besimtarëve nga padrejtësitë",
                "Vendosja e parimeve morale dhe sociale"
            ),
            centralThemes = listOf("Besimi në Një Zot", "Ahireti dhe Dita e Gjykimit", "Karakteri dhe Moraliteti", "Drejtësia Shoqërore")
        )
        emit(context)
    }.flowOn(Dispatchers.IO)

    override fun getRelatedHadiths(surah: Int, ayah: Int): Flow<List<RelatedHadith>> = flow {
        val tafsir = tafsirRepository.getTafsirSync(surah, ayah)
        emit(tafsir.relatedHadith)
    }.flowOn(Dispatchers.IO)

    override fun getRelatedVerses(surah: Int, ayah: Int): Flow<List<RelatedVerse>> = flow {
        val tafsir = tafsirRepository.getTafsirSync(surah, ayah)
        emit(tafsir.relatedVerses)
    }.flowOn(Dispatchers.IO)

    override fun getUserNote(surah: Int, ayah: Int): Flow<QuranNoteEntity?> = flow {
        emit(appDao.getQuranNoteForAyah(surah, ayah))
    }.flowOn(Dispatchers.IO)

    override suspend fun saveUserNote(surah: Int, ayah: Int, noteText: String) = withContext(Dispatchers.IO) {
        val note = QuranNoteEntity(
            id = "note_${surah}_${ayah}",
            surahNumber = surah,
            verseNumber = ayah,
            noteText = noteText,
            timestamp = System.currentTimeMillis()
        )
        appDao.insertQuranNote(note)
    }

    override suspend fun deleteUserNote(surah: Int, ayah: Int) = withContext(Dispatchers.IO) {
        appDao.deleteQuranNoteByAyah(surah, ayah)
    }

    override fun getHighlight(surah: Int, ayah: Int): Flow<QuranHighlightEntity?> = flow {
        emit(appDao.getQuranHighlightForAyah(surah, ayah))
    }.flowOn(Dispatchers.IO)

    override suspend fun setHighlightColor(surah: Int, ayah: Int, colorHex: String?) = withContext(Dispatchers.IO) {
        if (colorHex == null) {
            appDao.deleteQuranHighlightForAyah(surah, ayah)
        } else {
            val highlight = QuranHighlightEntity(
                id = "highlight_${surah}_${ayah}",
                surahNumber = surah,
                verseNumber = ayah,
                colorHex = colorHex,
                timestamp = System.currentTimeMillis()
            )
            appDao.insertQuranHighlight(highlight)
        }
    }

    override fun getStudyProgress(): Flow<QuranStudyProgressEntity> {
        return appDao.getQuranStudyProgressFlow().map { it ?: QuranStudyProgressEntity() }
    }

    override suspend fun updateStudyProgress(surah: Int, ayah: Int, additionalStudyTimeMs: Long) = withContext(Dispatchers.IO) {
        val current = appDao.getQuranStudyProgress() ?: QuranStudyProgressEntity()
        val updated = current.copy(
            lastSurahNumber = surah,
            lastVerseNumber = ayah,
            totalStudyTimeMs = current.totalStudyTimeMs + additionalStudyTimeMs,
            lastStudyTimestamp = System.currentTimeMillis()
        )
        appDao.insertQuranStudyProgress(updated)
    }
}
