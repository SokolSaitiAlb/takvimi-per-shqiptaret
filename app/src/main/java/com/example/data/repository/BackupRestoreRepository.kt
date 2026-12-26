package com.example.data.repository

import android.content.Context
import com.example.data.database.AppDatabase
import com.example.data.database.BookmarkEntity
import com.example.data.database.DhikrSessionEntity
import com.example.data.database.FavoriteEntity
import com.example.data.database.FastingLogEntity
import com.example.data.database.PrayerProgressEntity
import com.example.data.database.QuranNoteEntity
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
    val exportTimestamp: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0.0",
    val bookmarksCount: Int = 0,
    val favoritesCount: Int = 0,
    val notesCount: Int = 0,
    val dhikrSessionsCount: Int = 0,
    val totalPrayersLogged: Int = 0,
    val rawJsonPayload: String = "{}"
)

class BackupRestoreRepository(
    private val db: AppDatabase,
    @Suppress("UNUSED_PARAMETER") context: Context
) {
    private val jsonFormatter = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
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

        val payload = JSONObject()
            .put("timestamp", System.currentTimeMillis())
            .put("bookmarks", bookmarks.toJsonArray { it.toJson() })
            .put("favorites", favorites.toJsonArray { it.toJson() })
            .put("quran_notes", notes.toJsonArray { it.toJson() })
            .put("dhikr_sessions", dhikrs.toJsonArray { it.toJson() })
            .put("prayer_progress", prayerProgress.toJsonArray { it.toJson() })
            .put("fasting_logs", fastingLogs.toJsonArray { it.toJson() })

        val fullBackup = FullBackupData(
            bookmarksCount = bookmarks.size,
            favoritesCount = favorites.size,
            notesCount = notes.size,
            dhikrSessionsCount = dhikrs.size,
            totalPrayersLogged = prayerProgress.size,
            rawJsonPayload = payload.toString()
        )

        return jsonFormatter.encodeToString(fullBackup)
    }

    suspend fun exportMarkdown(): String {
        val dao = db.appDao()
        val bookmarks = dao.getAllBookmarks().first()
        val notes = dao.getAllQuranNotes().first()

        val sb = StringBuilder()
        sb.append("# Takvimi për Shqiptarët - Eksporti i Të Dhënave Personale\n\n")
        sb.append("Data e eksportit: ").append(java.util.Date().toString()).append("\n\n")
        sb.append("## Bookmarks (Total: ${bookmarks.size})\n")
        bookmarks.forEach { bookmark ->
            sb.append("- **${bookmark.title}**: ${bookmark.subtitle} (${bookmark.referenceId})\n")
        }
        sb.append("\n## Shënimet e Kur'anit (Total: ${notes.size})\n")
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

    /**
     * Restores a versioned JSON backup by merging its records into the local database.
     * Existing records with the same primary key are replaced; unrelated local records
     * are preserved. All rows are parsed and validated before the transaction begins.
     */
    suspend fun restoreFromJson(backupJson: String): Boolean {
        return try {
            if (backupJson.isBlank() || backupJson.length > MAX_BACKUP_CHARS) return false

            val backup = jsonFormatter.decodeFromString<FullBackupData>(backupJson)
            if (backup.rawJsonPayload.isBlank() || backup.rawJsonPayload.length > MAX_BACKUP_CHARS) {
                return false
            }

            val payload = JSONObject(backup.rawJsonPayload)
            val bookmarks = payload.getJSONArray("bookmarks").toBookmarkList()
            val favorites = payload.getJSONArray("favorites").toFavoriteList()
            val notes = payload.getJSONArray("quran_notes").toQuranNoteList()
            val dhikrSessions = payload.getJSONArray("dhikr_sessions").toDhikrSessionList()
            val prayerProgress = payload.getJSONArray("prayer_progress").toPrayerProgressList()
            val fastingLogs = payload.getJSONArray("fasting_logs").toFastingLogList()

            if (
                bookmarks.size != backup.bookmarksCount ||
                favorites.size != backup.favoritesCount ||
                notes.size != backup.notesCount ||
                dhikrSessions.size != backup.dhikrSessionsCount ||
                prayerProgress.size != backup.totalPrayersLogged
            ) {
                return false
            }

            db.withTransaction {
                val dao = db.appDao()
                bookmarks.forEach { dao.insertBookmark(it) }
                favorites.forEach { dao.insertFavorite(it) }
                notes.forEach { dao.insertQuranNote(it) }
                dhikrSessions.forEach { dao.insertDhikrSession(it) }
                prayerProgress.forEach { dao.insertPrayerProgress(it) }
                fastingLogs.forEach { dao.insertFastingLog(it) }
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
