package com.example.data.repository

import com.example.data.database.AppDao
import com.example.data.database.DhikrSessionEntity
import com.example.data.models.Dhikr
import com.example.data.models.Dua
import com.example.data.models.Hadith
import kotlinx.coroutines.flow.Flow
import java.util.Locale

interface DhikrRepository {
    fun getDhikrs(): List<Dhikr>
    fun getDhikrsByCategory(category: String): List<Dhikr>
    fun getDhikrById(id: String): Dhikr?
    fun searchDhikrs(query: String): List<Dhikr>
    
    // Statistics & Tasbih Sessions
    fun getDhikrSessions(): Flow<List<DhikrSessionEntity>>
    suspend fun incrementDhikrCount(dhikrId: String, amount: Int, target: Int, syncStats: Boolean = true)
    suspend fun resetDhikrSession(dhikrId: String)
    suspend fun decrementDhikrCount(dhikrId: String)
    fun getDhikrHistory(): Flow<List<com.example.data.database.DhikrHistoryEntity>>
    fun getDhikrStatistics(): Flow<List<com.example.data.database.DhikrStatisticsEntity>>
    suspend fun logDhikrSessionEnd(dhikrId: String, name: String, count: Int, durationMs: Long)
}

interface DuaRepository {
    fun getDuas(): List<Dua>
    fun getDuasByCategory(category: String): List<Dua>
    fun getDuaById(id: String): Dua?
    fun searchDuas(query: String): List<Dua>
}

interface LegacyHadithRepository {
    fun getHadiths(): List<Hadith>
    fun getHadithsByCategory(category: String): List<Hadith>
    fun getHadithById(id: String): Hadith?
    fun searchHadiths(query: String): List<Hadith>
}

class DhikrRepositoryImpl(
    private val dao: AppDao,
    private val assetRepository: AssetRepository
) : DhikrRepository {

    override fun getDhikrs(): List<Dhikr> = assetRepository.getDhikrs()

    override fun getDhikrsByCategory(category: String): List<Dhikr> {
        return assetRepository.getDhikrs().filter { it.category.equals(category, ignoreCase = true) }
    }

    override fun getDhikrById(id: String): Dhikr? {
        return assetRepository.getDhikrs().find { it.id == id }
    }

    override fun searchDhikrs(query: String): List<Dhikr> {
        if (query.isBlank()) return getDhikrs()
        val q = query.lowercase(Locale.getDefault())
        return assetRepository.getDhikrs().filter {
            it.title.lowercase(Locale.getDefault()).contains(q) ||
            it.category.lowercase(Locale.getDefault()).contains(q) ||
            it.translation.lowercase(Locale.getDefault()).contains(q) ||
            it.transliteration.lowercase(Locale.getDefault()).contains(q) ||
            it.arabic.lowercase(Locale.getDefault()).contains(q) ||
            it.source.lowercase(Locale.getDefault()).contains(q)
        }
    }

    override fun getDhikrSessions(): Flow<List<DhikrSessionEntity>> = dao.getAllDhikrSessions()
    
    override fun getDhikrHistory() = dao.getAllDhikrHistory()
    override fun getDhikrStatistics() = dao.getAllDhikrStatistics()

    override suspend fun logDhikrSessionEnd(dhikrId: String, name: String, count: Int, durationMs: Long) {
        if (count > 0) {
            dao.insertDhikrHistory(
                com.example.data.database.DhikrHistoryEntity(
                    dhikrId = dhikrId,
                    dhikrName = name,
                    count = count,
                    durationMs = durationMs
                )
            )
        }
    }

    override suspend fun incrementDhikrCount(dhikrId: String, amount: Int, target: Int, syncStats: Boolean) {
        val currentSession = dao.getDhikrSessionById(dhikrId)
        val currentCount = currentSession?.count ?: 0
        dao.insertDhikrSession(
            DhikrSessionEntity(
                dhikrId = dhikrId,
                count = currentCount + amount,
                target = target,
                isCustom = currentSession?.isCustom ?: false,
                orderIndex = currentSession?.orderIndex ?: 0,
                timestamp = System.currentTimeMillis()
            )
        )
        
        if (syncStats) {
            val dateLabel = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
            val existingStats = dao.getDhikrStatistics(dateLabel)
            val newStats = if (existingStats != null) {
                existingStats.copy(
                    totalCount = existingStats.totalCount + amount,
                    activeTimeMs = existingStats.activeTimeMs + 500L // arbitrary +500ms per click
                )
            } else {
                com.example.data.database.DhikrStatisticsEntity(
                    dateLabel = dateLabel,
                    totalCount = amount,
                    sessionCount = 1,
                    activeTimeMs = 500L
                )
            }
            dao.insertDhikrStatistics(newStats)
        }
    }

    override suspend fun resetDhikrSession(dhikrId: String) {
        val currentSession = dao.getDhikrSessionById(dhikrId)
        val target = currentSession?.target ?: 33
        dao.insertDhikrSession(
            DhikrSessionEntity(
                dhikrId = dhikrId,
                count = 0,
                target = target,
                isCustom = currentSession?.isCustom ?: false,
                orderIndex = currentSession?.orderIndex ?: 0,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    override suspend fun decrementDhikrCount(dhikrId: String) {
        val currentSession = dao.getDhikrSessionById(dhikrId) ?: return
        val newCount = (currentSession.count - 1).coerceAtLeast(0)
        dao.insertDhikrSession(
            currentSession.copy(
                count = newCount,
                timestamp = System.currentTimeMillis()
            )
        )
    }
}

class DuaRepositoryImpl(
    private val assetRepository: AssetRepository
) : DuaRepository {

    override fun getDuas(): List<Dua> = assetRepository.getDuas()

    override fun getDuasByCategory(category: String): List<Dua> {
        val catLower = category.lowercase(Locale.getDefault()).trim()
        return assetRepository.getDuas().filter {
            it.category.equals(category, ignoreCase = true) ||
            (catLower in listOf("shpresë & mbështetje", "shprese & mbeshtetje", "shpresë", "shprese", "mbështetje", "mbeshtetje") && (it.category == "hope_trust" || it.category == "hope"))
        }
    }

    override fun getDuaById(id: String): Dua? {
        return assetRepository.getDuas().find { it.id == id }
    }

    override fun searchDuas(query: String): List<Dua> {
        if (query.isBlank()) return getDuas()
        val q = query.lowercase(Locale.getDefault()).trim()
        return assetRepository.getDuas().filter {
            it.title.lowercase(Locale.getDefault()).contains(q) ||
            it.category.lowercase(Locale.getDefault()).contains(q) ||
            (it.category == "hope_trust" && ("shpresë".contains(q) || "mbështetje".contains(q) || "shprese".contains(q) || "mbeshtetje".contains(q) || "shpresë & mbështetje".contains(q))) ||
            it.translation.lowercase(Locale.getDefault()).contains(q) ||
            it.transliteration.lowercase(Locale.getDefault()).contains(q) ||
            it.arabic.lowercase(Locale.getDefault()).contains(q) ||
            it.source.lowercase(Locale.getDefault()).contains(q)
        }
    }
}

class LegacyHadithRepositoryImpl(
    private val assetRepository: AssetRepository
) : LegacyHadithRepository {

    override fun getHadiths(): List<Hadith> = assetRepository.getHadithe()

    override fun getHadithsByCategory(category: String): List<Hadith> {
        return assetRepository.getHadithe().filter { it.category.equals(category, ignoreCase = true) }
    }

    override fun getHadithById(id: String): Hadith? {
        return assetRepository.getHadithe().find { it.id == id }
    }

    override fun searchHadiths(query: String): List<Hadith> {
        if (query.isBlank()) return getHadiths()
        val q = query.lowercase(Locale.getDefault())
        return assetRepository.getHadithe().filter {
            it.text.lowercase(Locale.getDefault()).contains(q) ||
            it.category.lowercase(Locale.getDefault()).contains(q) ||
            it.translation.lowercase(Locale.getDefault()).contains(q) ||
            it.narrator.lowercase(Locale.getDefault()).contains(q) ||
            it.source.lowercase(Locale.getDefault()).contains(q) ||
            it.reference.lowercase(Locale.getDefault()).contains(q)
        }
    }
}
