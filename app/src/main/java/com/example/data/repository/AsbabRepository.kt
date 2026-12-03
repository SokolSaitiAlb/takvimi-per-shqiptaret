package com.example.data.repository

import android.content.Context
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
    private val tafsirRepository: TafsirRepository
) : AsbabRepository {

    private val moshi = Moshi.Builder().build()
    private val adapter = moshi.adapter(AsbabAlNuzul::class.java)

    override fun getAsbabAlNuzul(surah: Int, ayah: Int): Flow<AsbabAlNuzul> = flow {
        emit(getAsbabSync(surah, ayah))
    }.flowOn(Dispatchers.IO)

    override suspend fun getAsbabSync(surah: Int, ayah: Int): AsbabAlNuzul = withContext(Dispatchers.IO) {
        val pathFormatted = String.format("quran/asbab/%03d/%03d_%03d.json", surah, surah, ayah)
        val pathSimple = "quran/asbab/${surah}_${ayah}.json"

        try {
            val jsonStr = context.assets.open(pathFormatted).bufferedReader().use { it.readText() }
            val item = adapter.fromJson(jsonStr)
            if (item != null) return@withContext item
        } catch (_: Exception) {
            try {
                val jsonStr = context.assets.open(pathSimple).bufferedReader().use { it.readText() }
                val item = adapter.fromJson(jsonStr)
                if (item != null) return@withContext item
            } catch (_: Exception) { }
        }

        // Fallback to TafsirRepository's asbab
        val tafsir = tafsirRepository.getTafsirSync(surah, ayah)
        tafsir.asbabAlNuzul
    }
}
