package com.example.data.repository

import android.content.Context
import com.example.data.licensing.QuranAssetClearanceRegistry
import com.example.data.models.AyahWordByWordData
import com.example.data.models.QuranWordItem
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

interface WordByWordRepository {
    fun getWordByWord(surah: Int, ayah: Int): Flow<AyahWordByWordData>
    suspend fun getWordByWordSync(surah: Int, ayah: Int): AyahWordByWordData
    suspend fun getWordDetail(surah: Int, ayah: Int, position: Int): QuranWordItem?
}

class WordByWordRepositoryImpl(
    private val context: Context,
    @Suppress("UNUSED_PARAMETER") private val quranRepository: QuranRepository
) : WordByWordRepository {

    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(AyahWordByWordData::class.java)
    private val clearanceRegistry = QuranAssetClearanceRegistry.load(context)

    override fun getWordByWord(surah: Int, ayah: Int): Flow<AyahWordByWordData> = flow {
        emit(getWordByWordSync(surah, ayah))
    }.flowOn(Dispatchers.IO)

    override suspend fun getWordByWordSync(surah: Int, ayah: Int): AyahWordByWordData = withContext(Dispatchers.IO) {
        val assetPath = String.format("Quran/word_by_word/%03d/%03d_%03d.json", surah, surah, ayah)
        if (!clearanceRegistry.isDistributable(assetPath)) {
            return@withContext AyahWordByWordData(surah = surah, ayah = ayah, words = emptyList())
        }
        try {
            val jsonStr = clearanceRegistry.readAllowedText(context, assetPath)
                ?: return@withContext AyahWordByWordData(surah = surah, ayah = ayah, words = emptyList())
            val item = adapter.fromJson(jsonStr)
            item ?: AyahWordByWordData(surah = surah, ayah = ayah, words = emptyList())
        } catch (_: Exception) {
            AyahWordByWordData(surah = surah, ayah = ayah, words = emptyList())
        }
    }

    override suspend fun getWordDetail(surah: Int, ayah: Int, position: Int): QuranWordItem? {
        val data = getWordByWordSync(surah, ayah)
        return data.words.firstOrNull { it.position == position } ?: data.words.getOrNull(position - 1)
    }
}
