package com.example.data.repository

import android.content.Context
import com.example.data.licensing.QuranAssetClearanceRegistry
import com.example.data.licensing.QuranContentPolicy
import com.example.data.models.AyahTafsirDetail
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

interface TafsirRepository {
    fun getTafsirForAyah(surah: Int, ayah: Int): Flow<AyahTafsirDetail>
    suspend fun getTafsirSync(surah: Int, ayah: Int): AyahTafsirDetail
    suspend fun searchTafsir(query: String): List<AyahTafsirDetail>
}

class TafsirRepositoryImpl(
    private val context: Context,
    private val quranRepository: QuranRepository? = null
) : TafsirRepository {

    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(AyahTafsirDetail::class.java)
    private val qulRepository = QulContentRepository(context)
    private val clearanceRegistry = QuranAssetClearanceRegistry.load(context)

    // Memory cache for parsed tafsirs (including explicit unavailable states)
    private val tafsirCache = mutableMapOf<Pair<Int, Int>, AyahTafsirDetail>()

    override fun getTafsirForAyah(surah: Int, ayah: Int): Flow<AyahTafsirDetail> = flow {
        val detail = getTafsirSync(surah, ayah)
        emit(detail)
    }.flowOn(Dispatchers.IO)

    override suspend fun getTafsirSync(surah: Int, ayah: Int): AyahTafsirDetail = withContext(Dispatchers.IO) {
        val key = Pair(surah, ayah)
        tafsirCache[key]?.let { return@withContext it }

        // 1. Legacy asset file, only when the resource is explicitly cleared and hash-verified.
        var detailFromAsset: AyahTafsirDetail? = null
        val assetPath = String.format("Quran/tafsir/%03d/%03d_%03d.json", surah, surah, ayah)
        if (clearanceRegistry.isDistributable(assetPath)) {
            try {
                val jsonStr = clearanceRegistry.readAllowedText(context, assetPath)
                if (jsonStr != null) {
                    detailFromAsset = adapter.fromJson(jsonStr)
                }
            } catch (_: Exception) {
                detailFromAsset = null
            }
        }

        // 2. QUL tafsir, only when explicitly cleared (QulContentRepository enforces the gate).
        val qulText = if (detailFromAsset == null) {
            qulRepository.getTafsirText(surah, ayah)
        } else {
            null
        }

        val result = when {
            detailFromAsset != null -> detailFromAsset
            !qulText.isNullOrBlank() -> AyahTafsirDetail(
                surah = surah,
                ayah = ayah,
                summary = "Tafsir As-Saadi (Shqip)",
                tafsirShort = qulText.take(240),
                tafsirDetailed = qulText,
                references = listOf("Tafsir As-Saadi (Albanian) – QUL")
            )
            else -> AyahTafsirDetail(
                surah = surah,
                ayah = ayah,
                summary = QuranContentPolicy.TAFSIR_UNAVAILABLE_MESSAGE
            )
        }
        tafsirCache[key] = result
        result
    }

    override suspend fun searchTafsir(query: String): List<AyahTafsirDetail> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return@withContext emptyList()

        val results = mutableListOf<AyahTafsirDetail>()
        val surahMetas = quranRepository?.getSurahMetaList() ?: emptyList()
        for (meta in surahMetas) {
            if (results.size >= 50) break
            val count = meta.verses.coerceAtMost(10)
            for (v in 1..count) {
                val tafsir = getTafsirSync(meta.number, v)
                if (isUnavailable(tafsir)) continue
                val matches = tafsir.summary.lowercase().contains(q) ||
                    tafsir.tafsirShort.lowercase().contains(q) ||
                    tafsir.tafsirDetailed.lowercase().contains(q) ||
                    tafsir.lessons.any { it.lowercase().contains(q) } ||
                    tafsir.historicalContext.lowercase().contains(q) ||
                    tafsir.keywords.any { it.lowercase().contains(q) } ||
                    tafsir.topics.any { it.lowercase().contains(q) }
                if (matches) results.add(tafsir)
            }
        }
        results
    }

    companion object {
        fun isUnavailable(detail: AyahTafsirDetail): Boolean =
            detail.summary == QuranContentPolicy.TAFSIR_UNAVAILABLE_MESSAGE ||
                (detail.tafsirShort.isBlank() && detail.tafsirDetailed.isBlank())
    }
}
