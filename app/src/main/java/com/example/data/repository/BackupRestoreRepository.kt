package com.example.data.repository

import android.content.Context
import com.example.data.database.AppDatabase
import com.example.data.database.BookmarkEntity
import com.example.data.database.CollectionItemEntity
import com.example.data.database.CustomDhikrEntity
import com.example.data.database.DhikrSessionEntity
import com.example.data.database.FastingLogEntity
import com.example.data.database.FavoriteEntity
import com.example.data.database.HifdhVerseEntity
import com.example.data.database.PrayerProgressEntity
import com.example.data.database.QuranCollectionEntity
import com.example.data.database.QuranHighlightEntity
import com.example.data.database.QuranNoteEntity
import com.example.data.database.QuranReflectionEntity
import com.example.data.database.QuranStudyPlanEntity
import com.example.data.database.QuranStudyProgressEntity
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

@Serializable
data class FullBackupData(
    val backupFormatVersion: Int? = null,
    val exportTimestamp: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0.0",
    val bookmarksCount: Int = 0,
    val favoritesCount: Int = 0,
    val notesCount: Int = 0,
    val dhikrSessionsCount: Int = 0,
    val totalPrayersLogged: Int = 0,
    val fastingLogsCount: Int = 0,
    val customDhikrsCount: Int = 0,
    val highlightsCount: Int = 0,
    val studyProgressCount: Int = 0,
    val hifdhVersesCount: Int = 0,
    val reflectionsCount: Int = 0,
    val collectionsCount: Int = 0,
    val collectionItemsCount: Int = 0,
    val studyPlansCount: Int = 0,
    val rawJsonPayload: String = "{}"
)

class BackupRestoreRepository(
    private val db: AppDatabase,
    @Suppress("UNUSED_PARAMETER") context: Context
) {
    private val jsonFormatter = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    companion object {
        private const val MAX_BACKUP_CHARS = 20_000_000
        private const val MAX_RECORDS_PER_TABLE = 100_000
        private const val MAX_NOTE_LENGTH = 20_000
    }

    suspend fun createJsonBackup(): String {
        val dao = db.appDao()
        val bookmarks = dao.getAllBookmarks().first()
        val favorites = dao.getAllFavorites().first()
        val notes = dao.getAllQuranNotes().first()
        val dhikrs = dao.getAllDhikrSessions().first()
        val prayerProgress = dao.getAllPrayerProgressFlow().first()
        val fastingLogs = dao.getAllFastingLogsFlow().first()
        val customDhikrs = dao.getAllCustomDhikrs().first()
        val highlights = dao.getAllQuranHighlights().first()
        val studyProgress = dao.getQuranStudyProgress()
        val hifdhVerses = dao.getAllHifdhVersesFlow().first()
        val reflections = dao.getAllReflectionsFlow().first()
        val collections = dao.getAllCollectionsFlow().first()
        val collectionItems = dao.getAllCollectionItemsFlow().first()
        val studyPlans = dao.getAllStudyPlansFlow().first()

        val payload = JSONObject()
            .put("timestamp", System.currentTimeMillis())
            .put("bookmarks", bookmarks.toJsonArray { it.toJson() })
            .put("favorites", favorites.toJsonArray { it.toJson() })
            .put("quran_notes", notes.toJsonArray { it.toJson() })
            .put("dhikr_sessions", dhikrs.toJsonArray { it.toJson() })
            .put("prayer_progress", prayerProgress.toJsonArray { it.toJson() })
            .put("fasting_logs", fastingLogs.toJsonArray { it.toJson() })
            .put("custom_dhikrs", customDhikrs.toJsonArray { it.toJson() })
            .put("quran_highlights", highlights.toJsonArray { it.toJson() })
            .put("quran_study_progress", if (studyProgress != null) JSONArray().put(studyProgress.toJson()) else JSONArray())
            .put("hifdh_verses", hifdhVerses.toJsonArray { it.toJson() })
            .put("quran_reflections", reflections.toJsonArray { it.toJson() })
            .put("quran_collections", collections.toJsonArray { it.toJson() })
            .put("quran_collection_items", collectionItems.toJsonArray { it.toJson() })
            .put("quran_study_plans", studyPlans.toJsonArray { it.toJson() })

        val fullBackup = FullBackupData(
            backupFormatVersion = 2,
            bookmarksCount = bookmarks.size,
            favoritesCount = favorites.size,
            notesCount = notes.size,
            dhikrSessionsCount = dhikrs.size,
            totalPrayersLogged = prayerProgress.size,
            fastingLogsCount = fastingLogs.size,
            customDhikrsCount = customDhikrs.size,
            highlightsCount = highlights.size,
            studyProgressCount = if (studyProgress != null) 1 else 0,
            hifdhVersesCount = hifdhVerses.size,
            reflectionsCount = reflections.size,
            collectionsCount = collections.size,
            collectionItemsCount = collectionItems.size,
            studyPlansCount = studyPlans.size,
            rawJsonPayload = payload.toString()
        )

        return jsonFormatter.encodeToString(fullBackup)
    }

    suspend fun exportMarkdown(): String {
        val dao = db.appDao()
        val bookmarks = dao.getAllBookmarks().first()
        val notes = dao.getAllQuranNotes().first()

        val sb = StringBuilder()
        sb.append("# Takvimi per Shqiptaret - Eksporti i Te Dhenave Personale\n\n")
        sb.append("Data e eksportit: ").append(java.util.Date().toString()).append("\n\n")
        sb.append("## Bookmarks (Total: ${bookmarks.size})\n")
        bookmarks.forEach { bookmark ->
            sb.append("- **${bookmark.title}**: ${bookmark.subtitle} (${bookmark.referenceId})\n")
        }
        sb.append("\n## Shenimet e Kur'anit (Total: ${notes.size})\n")
        notes.forEach { note ->
            sb.append("- **Sure ${note.surahNumber}, Ajeti ${note.verseNumber}**: ${note.noteText}\n")
        }
        return sb.toString()
    }

    suspend fun exportCsv(): String {
        val prayerProgress = db.appDao().getAllPrayerProgressFlow().first()
        val sb = StringBuilder()
        sb.append("Date,Fajr,Dhuhr,Asr,Maghrib,Isha\n")
        prayerProgress.forEach { progress ->
            sb.append("${progress.date},${progress.fajr},${progress.dhuhr},${progress.asr},${progress.maghrib},${progress.isha}\n")
        }
        return sb.toString()
    }

    suspend fun restoreFromJson(backupJson: String): Boolean {
        return try {
            if (backupJson.isBlank() || backupJson.length > MAX_BACKUP_CHARS) return false

            val backup = jsonFormatter.decodeFromString<FullBackupData>(backupJson)
            if (backup.rawJsonPayload.isBlank() || backup.rawJsonPayload.length > MAX_BACKUP_CHARS) {
                return false
            }

            val version = backup.backupFormatVersion  // null for legacy
            when {
                version == null -> {}  // Legacy: accept
                version == 1 -> {}     // V1: accept
                version == 2 -> {}     // V2: accept
                else -> return false   // 0, negative, >2: reject
            }

            val payload = JSONObject(backup.rawJsonPayload)

            // V1/V2 required key presence check
            if (version == 1 || version == 2) {
                val requiredKeys = listOf("bookmarks", "favorites", "quran_notes",
                    "dhikr_sessions", "prayer_progress", "fasting_logs",
                    "custom_dhikrs", "quran_highlights", "quran_study_progress",
                    "hifdh_verses", "quran_reflections", "quran_collections",
                    "quran_collection_items", "quran_study_plans")
                // V1 only requires 6 original keys
                val keysToCheck = if (version == 1) requiredKeys.take(6) else requiredKeys
                for (key in keysToCheck) {
                    if (!payload.has(key)) return false
                    if (payload.get(key) !is JSONArray) return false
                }
                // V1/V2 required count presence check (outer JSON)
                val requiredCounts = if (version == 1) {
                    listOf("bookmarksCount", "favoritesCount", "notesCount",
                        "dhikrSessionsCount", "totalPrayersLogged", "fastingLogsCount")
                } else {
                    listOf("bookmarksCount", "favoritesCount", "notesCount",
                        "dhikrSessionsCount", "totalPrayersLogged", "fastingLogsCount",
                        "customDhikrsCount", "highlightsCount", "studyProgressCount",
                        "hifdhVersesCount", "reflectionsCount", "collectionsCount",
                        "collectionItemsCount", "studyPlansCount")
                }
                for (key in requiredCounts) {
                    if (!backupJson.contains("\"$key\"")) return false
                }
            }

            // Parse with optJSONArray (handles missing keys gracefully for legacy)
            val bookmarks = payload.optJSONArray("bookmarks")?.toBookmarkList() ?: emptyList()
            val favorites = payload.optJSONArray("favorites")?.toFavoriteList() ?: emptyList()
            val notes = payload.optJSONArray("quran_notes")?.toQuranNoteList() ?: emptyList()
            val dhikrSessions = payload.optJSONArray("dhikr_sessions")?.toDhikrSessionList() ?: emptyList()
            val prayerProgress = payload.optJSONArray("prayer_progress")?.toPrayerProgressList() ?: emptyList()
            val fastingLogs = payload.optJSONArray("fasting_logs")?.toFastingLogList() ?: emptyList()
            val customDhikrs = payload.optJSONArray("custom_dhikrs")?.toCustomDhikrList() ?: emptyList()
            val highlights = payload.optJSONArray("quran_highlights")?.toQuranHighlightList() ?: emptyList()
            val studyProgress = payload.optJSONArray("quran_study_progress")?.toQuranStudyProgressList() ?: emptyList()
            val hifdhVerses = payload.optJSONArray("hifdh_verses")?.toHifdhVerseList() ?: emptyList()
            val reflections = payload.optJSONArray("quran_reflections")?.toQuranReflectionList() ?: emptyList()
            val collections = payload.optJSONArray("quran_collections")?.toQuranCollectionList() ?: emptyList()
            val collectionItems = payload.optJSONArray("quran_collection_items")?.toCollectionItemList() ?: emptyList()
            val studyPlans = payload.optJSONArray("quran_study_plans")?.toQuranStudyPlanList() ?: emptyList()

            // Collection integrity validation (pre-write)
            val collectionIds = collections.map { it.id }.toSet()
            val orphanedItems = collectionItems.filter { it.collectionId !in collectionIds }
            if (orphanedItems.isNotEmpty()) return false
            if (collections.map { it.id }.distinct().size != collections.size) return false
            if (collectionItems.map { it.id }.distinct().size != collectionItems.size) return false
            if (studyProgress.map { it.id }.distinct().size != studyProgress.size) return false
            if (studyProgress.size > 1) return false  // cardinality check

            // Count validation (version-aware)
            if (bookmarks.size != backup.bookmarksCount) return false
            if (favorites.size != backup.favoritesCount) return false
            if (notes.size != backup.notesCount) return false
            if (dhikrSessions.size != backup.dhikrSessionsCount) return false
            if (prayerProgress.size != backup.totalPrayersLogged) return false

            // Fasting count validation (version-aware)
            if (version == 1) {
                if (fastingLogs.size != backup.fastingLogsCount) return false
            } else if (version == 2) {
                if (fastingLogs.size != backup.fastingLogsCount) return false
                // V2: validate 8 new table counts
                if (customDhikrs.size != backup.customDhikrsCount) return false
                if (highlights.size != backup.highlightsCount) return false
                if (studyProgress.size != backup.studyProgressCount) return false
                if (hifdhVerses.size != backup.hifdhVersesCount) return false
                if (reflections.size != backup.reflectionsCount) return false
                if (collections.size != backup.collectionsCount) return false
                if (collectionItems.size != backup.collectionItemsCount) return false
                if (studyPlans.size != backup.studyPlansCount) return false
            }
            // Legacy (null): skip fasting and new table count validation

            // Negative count checks (all 14 counts)
            if (backup.bookmarksCount < 0 || backup.favoritesCount < 0 ||
                backup.notesCount < 0 || backup.dhikrSessionsCount < 0 ||
                backup.totalPrayersLogged < 0 || backup.fastingLogsCount < 0 ||
                backup.customDhikrsCount < 0 || backup.highlightsCount < 0 ||
                backup.studyProgressCount < 0 || backup.hifdhVersesCount < 0 ||
                backup.reflectionsCount < 0 || backup.collectionsCount < 0 ||
                backup.collectionItemsCount < 0 || backup.studyPlansCount < 0) {
                return false
            }

            db.withTransaction {
                val dao = db.appDao()
                bookmarks.forEach { dao.insertBookmarkForRestore(it) }
                favorites.forEach { dao.insertFavoriteForRestore(it) }
                notes.forEach { dao.insertQuranNoteForRestore(it) }
                dhikrSessions.forEach { dao.insertDhikrSessionForRestore(it) }
                prayerProgress.forEach { dao.insertPrayerProgressForRestore(it) }
                fastingLogs.forEach { dao.insertFastingLogForRestore(it) }
                customDhikrs.forEach { dao.insertCustomDhikrForRestore(it) }
                highlights.forEach { dao.insertQuranHighlightForRestore(it) }
                studyProgress.forEach { dao.insertQuranStudyProgressForRestore(it) }
                hifdhVerses.forEach { dao.insertHifdhVerseForRestore(it) }
                reflections.forEach { dao.insertReflectionForRestore(it) }
                collections.forEach { dao.insertCollectionForRestore(it) }
                collectionItems.forEach { dao.insertCollectionItemForRestore(it) }
                studyPlans.forEach { dao.insertStudyPlanForRestore(it) }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private inline fun <T> List<T>.toJsonArray(transform: (T) -> JSONObject): JSONArray {
        return JSONArray().also { array -> forEach { array.put(transform(it)) } }
    }

    private fun BookmarkEntity.toJson() = JSONObject()
        .put("id", id)
        .put("type", type)
        .put("referenceId", referenceId)
        .put("surahNumber", surahNumber)
        .put("verseNumber", verseNumber)
        .put("title", title)
        .put("subtitle", subtitle)
        .put("timestamp", timestamp)

    private fun FavoriteEntity.toJson() = JSONObject()
        .put("id", id)
        .put("type", type)
        .put("title", title)
        .put("subtitle", subtitle)
        .put("timestamp", timestamp)

    private fun QuranNoteEntity.toJson() = JSONObject()
        .put("id", id)
        .put("surahNumber", surahNumber)
        .put("verseNumber", verseNumber)
        .put("noteText", noteText)
        .put("timestamp", timestamp)

    private fun DhikrSessionEntity.toJson() = JSONObject()
        .put("dhikrId", dhikrId)
        .put("count", count)
        .put("target", target)
        .put("isCustom", isCustom)
        .put("orderIndex", orderIndex)
        .put("timestamp", timestamp)

    private fun PrayerProgressEntity.toJson() = JSONObject()
        .put("date", date)
        .put("fajr", fajr)
        .put("dhuhr", dhuhr)
        .put("asr", asr)
        .put("maghrib", maghrib)
        .put("isha", isha)
        .put("timestamp", timestamp)

    private fun FastingLogEntity.toJson() = JSONObject()
        .put("date", date)
        .put("type", type)
        .put("isCompleted", isCompleted)
        .put("note", note)
        .put("timestamp", timestamp)

    private fun CustomDhikrEntity.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("translation", translation)
        .put("defaultTarget", defaultTarget)
        .put("notes", notes)
        .put("timestamp", timestamp)

    private fun QuranHighlightEntity.toJson() = JSONObject()
        .put("id", id)
        .put("surahNumber", surahNumber)
        .put("verseNumber", verseNumber)
        .put("colorHex", colorHex)
        .put("timestamp", timestamp)

    private fun QuranStudyProgressEntity.toJson() = JSONObject()
        .put("id", id)
        .put("lastSurahNumber", lastSurahNumber)
        .put("lastVerseNumber", lastVerseNumber)
        .put("totalStudyTimeMs", totalStudyTimeMs)
        .put("completedSurahsJson", completedSurahsJson)
        .put("completedJuzJson", completedJuzJson)
        .put("lastStudyTimestamp", lastStudyTimestamp)

    private fun HifdhVerseEntity.toJson() = JSONObject()
        .put("id", id)
        .put("surahNumber", surahNumber)
        .put("verseNumber", verseNumber)
        .put("status", status)
        .put("timesReviewed", timesReviewed)
        .put("mistakeCount", mistakeCount)
        .put("lastReviewedTimestamp", lastReviewedTimestamp)
        .put("nextReviewTimestamp", nextReviewTimestamp)
        .put("easeFactor", easeFactor.toDouble())

    private fun QuranReflectionEntity.toJson() = JSONObject()
        .put("id", id)
        .put("surahNumber", surahNumber)
        .put("verseNumber", verseNumber)
        .put("reflectionText", reflectionText)
        .put("mood", mood)
        .put("tagsCsv", tagsCsv)
        .put("isFavorite", isFavorite)
        .put("dateLabel", dateLabel)
        .put("timestamp", timestamp)

    private fun QuranCollectionEntity.toJson() = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("description", description)
        .put("colorHex", colorHex)
        .put("iconName", iconName)
        .put("isCustom", isCustom)
        .put("createdAt", createdAt)

    private fun CollectionItemEntity.toJson() = JSONObject()
        .put("id", id)
        .put("collectionId", collectionId)
        .put("surahNumber", surahNumber)
        .put("verseNumber", verseNumber)
        .put("addedAt", addedAt)

    private fun QuranStudyPlanEntity.toJson() = JSONObject()
        .put("id", id)
        .put("title", title)
        .put("planType", planType)
        .put("targetDays", targetDays)
        .put("startTimestamp", startTimestamp)
        .put("currentSurah", currentSurah)
        .put("currentVerse", currentVerse)
        .put("completedVersesCount", completedVersesCount)
        .put("totalVersesCount", totalVersesCount)
        .put("isActive", isActive)
        .put("dailyTargetVerses", dailyTargetVerses)

    private fun JSONArray.toBookmarkList(): List<BookmarkEntity> = parseRecords { item ->
        BookmarkEntity(
            id = item.getInt("id"),
            type = item.requiredString("type", 64),
            referenceId = item.requiredString("referenceId", 256),
            surahNumber = item.optInt("surahNumber", 0).also { require(it in 0..114) },
            verseNumber = item.optInt("verseNumber", 0).also { require(it in 0..286) },
            title = item.requiredString("title", 256),
            subtitle = item.optString("subtitle", "").take(1_000),
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toFavoriteList(): List<FavoriteEntity> = parseRecords { item ->
        FavoriteEntity(
            id = item.requiredString("id", 256),
            type = item.requiredString("type", 64),
            title = item.requiredString("title", 256),
            subtitle = item.optString("subtitle", "").take(1_000),
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toQuranNoteList(): List<QuranNoteEntity> = parseRecords { item ->
        QuranNoteEntity(
            id = item.requiredString("id", 256),
            surahNumber = item.getInt("surahNumber").also { require(it in 1..114) },
            verseNumber = item.getInt("verseNumber").also { require(it in 1..286) },
            noteText = item.requiredString("noteText", MAX_NOTE_LENGTH),
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toDhikrSessionList(): List<DhikrSessionEntity> = parseRecords { item ->
        DhikrSessionEntity(
            dhikrId = item.requiredString("dhikrId", 256),
            count = item.getInt("count").also { require(it in 0..1_000_000) },
            target = item.optInt("target", 33).also { require(it in 1..1_000_000) },
            isCustom = item.optBoolean("isCustom", false),
            orderIndex = item.optInt("orderIndex", 0).also { require(it >= 0) },
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toPrayerProgressList(): List<PrayerProgressEntity> = parseRecords { item ->
        PrayerProgressEntity(
            date = item.requiredDate("date"),
            fajr = item.optBoolean("fajr", false),
            dhuhr = item.optBoolean("dhuhr", false),
            asr = item.optBoolean("asr", false),
            maghrib = item.optBoolean("maghrib", false),
            isha = item.optBoolean("isha", false),
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toFastingLogList(): List<FastingLogEntity> = parseRecords { item ->
        FastingLogEntity(
            date = item.requiredDate("date"),
            type = item.optString("type", "RAMADAN").take(64),
            isCompleted = item.optBoolean("isCompleted", true),
            note = item.optString("note", "").take(1_000),
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toCustomDhikrList(): List<CustomDhikrEntity> = parseRecords { item ->
        CustomDhikrEntity(
            id = item.requiredString("id", 256),
            name = item.requiredString("name", 256),
            translation = item.requiredString("translation", 1000),
            defaultTarget = item.optInt("defaultTarget", 33).also { require(it in 1..1_000_000) },
            notes = item.optString("notes", "").take(1_000),
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toQuranHighlightList(): List<QuranHighlightEntity> = parseRecords { item ->
        QuranHighlightEntity(
            id = item.requiredString("id", 256),
            surahNumber = item.getInt("surahNumber").also { require(it in 1..114) },
            verseNumber = item.getInt("verseNumber").also { require(it in 1..286) },
            colorHex = item.requiredString("colorHex", 16),
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toQuranStudyProgressList(): List<QuranStudyProgressEntity> = parseRecords { item ->
        QuranStudyProgressEntity(
            id = item.requiredString("id", 256),
            lastSurahNumber = item.optInt("lastSurahNumber", 1).also { require(it in 1..114) },
            lastVerseNumber = item.optInt("lastVerseNumber", 1).also { require(it in 1..286) },
            totalStudyTimeMs = item.optLong("totalStudyTimeMs", 0L).also { require(it >= 0L) },
            completedSurahsJson = item.optString("completedSurahsJson", "[]").take(10_000),
            completedJuzJson = item.optString("completedJuzJson", "[]").take(10_000),
            lastStudyTimestamp = item.optLong("lastStudyTimestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toHifdhVerseList(): List<HifdhVerseEntity> = parseRecords { item ->
        HifdhVerseEntity(
            id = item.requiredString("id", 256),
            surahNumber = item.getInt("surahNumber").also { require(it in 1..114) },
            verseNumber = item.getInt("verseNumber").also { require(it in 1..286) },
            status = item.optString("status", "NOT_STARTED").take(32),
            timesReviewed = item.optInt("timesReviewed", 0).also { require(it >= 0) },
            mistakeCount = item.optInt("mistakeCount", 0).also { require(it >= 0) },
            lastReviewedTimestamp = item.optLong("lastReviewedTimestamp", 0L).also { require(it >= 0L) },
            nextReviewTimestamp = item.optLong("nextReviewTimestamp", 0L).also { require(it >= 0L) },
            easeFactor = item.optDouble("easeFactor", 2.5).toFloat().also { require(it >= 0f) }
        )
    }

    private fun JSONArray.toQuranReflectionList(): List<QuranReflectionEntity> = parseRecords { item ->
        QuranReflectionEntity(
            id = item.requiredString("id", 256),
            surahNumber = item.getInt("surahNumber").also { require(it in 1..114) },
            verseNumber = item.getInt("verseNumber").also { require(it in 1..286) },
            reflectionText = item.requiredString("reflectionText", MAX_NOTE_LENGTH),
            mood = item.optString("mood", "Grateful").take(32),
            tagsCsv = item.optString("tagsCsv", "").take(1_000),
            isFavorite = item.optBoolean("isFavorite", false),
            dateLabel = item.optString("dateLabel", "").take(10),
            timestamp = item.optLong("timestamp", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toQuranCollectionList(): List<QuranCollectionEntity> = parseRecords { item ->
        QuranCollectionEntity(
            id = item.requiredString("id", 256),
            name = item.requiredString("name", 256),
            description = item.optString("description", "").take(1_000),
            colorHex = item.optString("colorHex", "#2E7D32").take(16),
            iconName = item.optString("iconName", "Bookmark").take(64),
            isCustom = item.optBoolean("isCustom", true),
            createdAt = item.optLong("createdAt", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toCollectionItemList(): List<CollectionItemEntity> = parseRecords { item ->
        CollectionItemEntity(
            id = item.requiredString("id", 256),
            collectionId = item.requiredString("collectionId", 256),
            surahNumber = item.getInt("surahNumber").also { require(it in 1..114) },
            verseNumber = item.getInt("verseNumber").also { require(it in 1..286) },
            addedAt = item.optLong("addedAt", 0L).also { require(it >= 0L) }
        )
    }

    private fun JSONArray.toQuranStudyPlanList(): List<QuranStudyPlanEntity> = parseRecords { item ->
        QuranStudyPlanEntity(
            id = item.requiredString("id", 256),
            title = item.requiredString("title", 256),
            planType = item.optString("planType", "30_DAYS").take(32),
            targetDays = item.optInt("targetDays", 30).also { require(it in 1..365) },
            startTimestamp = item.optLong("startTimestamp", 0L).also { require(it >= 0L) },
            currentSurah = item.optInt("currentSurah", 1).also { require(it in 1..114) },
            currentVerse = item.optInt("currentVerse", 1).also { require(it in 1..286) },
            completedVersesCount = item.optInt("completedVersesCount", 0).also { require(it >= 0) },
            totalVersesCount = item.optInt("totalVersesCount", 6236).also { require(it >= 0) },
            isActive = item.optBoolean("isActive", true),
            dailyTargetVerses = item.optInt("dailyTargetVerses", 208).also { require(it >= 0) }
        )
    }

    private inline fun <T> JSONArray.parseRecords(transform: (JSONObject) -> T): List<T> {
        require(length() <= MAX_RECORDS_PER_TABLE)
        return buildList(length()) {
            for (index in 0 until length()) add(transform(getJSONObject(index)))
        }
    }

    private fun JSONObject.requiredString(key: String, maxLength: Int): String {
        val value = getString(key)
        require(value.isNotBlank() && value.length <= maxLength)
        return value
    }

    private fun JSONObject.requiredDate(key: String): String {
        val value = requiredString(key, 10)
        require(value.matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        LocalDate.parse(value)
        return value
    }
}