package com.example.data.repository

import android.content.Context
import com.example.data.licensing.QuranAssetClearanceRegistry
import com.example.data.models.AsbabAlNuzul
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

interface AsbabRepository {
    fun getAsbabAlNuzul(surah: Int, ayah: Int): Flow<AsbabAlNuzul>
    suspend fun getAsbabSync(surah: Int, ayah: Int): AsbabAlNuzul
}

class AsbabRepositoryImpl(
    private val context: Context,
    @Suppress("UNUSED_PARAMETER") private val tafsirRepository: TafsirRepository
) : AsbabRepository {

    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(AsbabAlNuzul::class.java)
    private val clearanceRegistry = QuranAssetClearanceRegistry.load(context)

    override fun getAsbabAlNuzul(surah: Int, ayah: Int): Flow<AsbabAlNuzul> = flow {
        emit(getAsbabSync(surah, ayah))
    }.flowOn(Dispatchers.IO)

    override suspend fun getAsbabSync(surah: Int, ayah: Int): AsbabAlNuzul = withContext(Dispatchers.IO) {
        val assetPath = String.format("Quran/asbab/%03d/%03d_%03d.json", surah, surah, ayah)
        if (!clearanceRegistry.isDistributable(assetPath)) {
            return@withContext AsbabAlNuzul()
        }
        try {
            val jsonStr = clearanceRegistry.readAllowedText(context, assetPath)
                ?: return@withContext AsbabAlNuzul()
            adapter.fromJson(jsonStr) ?: AsbabAlNuzul()
        } catch (_: Exception) {
            AsbabAlNuzul()
        }
    }
}
