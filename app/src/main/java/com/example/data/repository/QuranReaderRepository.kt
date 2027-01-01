package com.example.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.data.database.AppDao
import com.example.data.database.BookmarkEntity
import com.example.data.database.FavoriteEntity
import com.example.data.database.QuranNoteEntity
import com.example.data.models.AyahItem
import com.example.data.models.QuranBookmarkItem
import com.example.data.models.QuranNote
import com.example.data.models.QuranReadingProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface QuranReaderRepository {
    fun getReadingProgressFlow(): Flow<QuranReadingProgress>
    suspend fun saveReadingProgress(surahNumber: Int, verseNumber: Int, scrollPos: Int = 0)
    suspend fun addBookmark(surahNumber: Int, verseNumber: Int, title: String, subtitle: String, note: String = "")
    suspend fun removeBookmark(surahNumber: Int, verseNumber: Int)
    suspend fun isBookmarked(surahNumber: Int, verseNumber: Int): Boolean
    fun getAllBookmarksFlow(): Flow<List<QuranBookmarkItem>>

    suspend fun toggleFavoriteAyah(surahNumber: Int, verseNumber: Int, title: String, subtitle: String): Boolean
    suspend fun isFavoriteAyah(surahNumber: Int, verseNumber: Int): Boolean
    suspend fun toggleFavoriteSurah(surahNumber: Int, title: String, subtitle: String): Boolean
    suspend fun isFavoriteSurah(surahNumber: Int): Boolean

    suspend fun getNoteForAyah(surahNumber: Int, verseNumber: Int): QuranNote?
    suspend fun saveNoteForAyah(surahNumber: Int, verseNumber: Int, noteText: String)
    suspend fun deleteNoteForAyah(surahNumber: Int, verseNumber: Int)
    fun getAllNotesFlow(): Flow<List<QuranNote>>
}

class QuranReaderRepositoryImpl(
    private val context: Context,
    private val appDao: AppDao
) : QuranReaderRepository {

    private val prefs: SharedPreferences = context.getSharedPreferences("quran_reader_prefs", Context.MODE_PRIVATE)
    private val saveProgressMutex = Mutex()

    override fun getReadingProgressFlow(): Flow<QuranReadingProgress> {
        return appDao.getAllBookmarks().map { bookmarks ->
            val lastRead = bookmarks.firstOrNull { it.type == "last_read" }
            if (lastRead != null) {
                val prefSurah = prefs.getInt("last_surah", 0)
                val prefVerse = prefs.getInt("last_verse", 0)
                val scroll = if (
                    prefSurah == lastRead.surahNumber && prefVerse == lastRead.verseNumber
                ) {
                    prefs.getInt("last_scroll", 0)
                } else {
                    0
                }
                QuranReadingProgress(
                    lastSurahNumber = lastRead.surahNumber.coerceAtLeast(1),
                    lastVerseNumber = lastRead.verseNumber.coerceAtLeast(1),
                    scrollPosition = scroll,
                    completionPercentage = ((lastRead.surahNumber.toFloat() / 114f) * 100f).coerceIn(0f, 100f),
                    lastReadTimestamp = lastRead.timestamp
                )
            } else {
                val lastS = prefs.getInt("last_surah", 1)
                val lastV = prefs.getInt("last_verse", 1)
                val scroll = prefs.getInt("last_scroll", 0)
                val ts = prefs.getLong("last_ts", System.currentTimeMillis())
                QuranReadingProgress(
                    lastSurahNumber = lastS,
                    lastVerseNumber = lastV,
                    scrollPosition = scroll,
                    completionPercentage = ((lastS.toFloat() / 114f) * 100f).coerceIn(0f, 100f),
                    lastReadTimestamp = ts
                )
            }
        }
    }

    override suspend fun saveReadingProgress(surahNumber: Int, verseNumber: Int, scrollPos: Int) {
        saveProgressMutex.withLock {
            withContext(Dispatchers.IO) {
                val timestamp = System.currentTimeMillis()
                prefs.edit()
                    .putInt("last_surah", surahNumber)
                    .putInt("last_verse", verseNumber)
                    .putInt("last_scroll", scrollPos)
                    .putLong("last_ts", timestamp)
                    .apply()

                // Atomically replace the database bookmark representation for last_read.
                appDao.replaceLastReadBookmark(
                    BookmarkEntity(
                        type = "last_read",
                        referenceId = "quran_last_read",
                        surahNumber = surahNumber,
                        verseNumber = verseNumber,
                        title = "Sure $surahNumber, Ajeti $verseNumber",
                        subtitle = "Lexuar së fundmi",
                        timestamp = timestamp
                    )
                )
            }
        }
    }

    override suspend fun addBookmark(
        surahNumber: Int,
        verseNumber: Int,
        title: String,
        subtitle: String,
        note: String
    ) {
        withContext(Dispatchers.IO) {
            val refId = "quran_${surahNumber}_${verseNumber}"
            appDao.insertBookmark(
                BookmarkEntity(
                    type = "verse",
                    referenceId = refId,
                    surahNumber = surahNumber,
                    verseNumber = verseNumber,
                    title = title,
                    subtitle = subtitle,
                    timestamp = System.currentTimeMillis()
                )
            )
            if (note.isNotBlank()) {
                saveNoteForAyah(surahNumber, verseNumber, note)
            }
        }
    }

    override suspend fun removeBookmark(surahNumber: Int, verseNumber: Int) {
        withContext(Dispatchers.IO) {
            val refId = "quran_${surahNumber}_${verseNumber}"
            appDao.deleteBookmarkByRef("verse", refId)
        }
    }

    override suspend fun isBookmarked(surahNumber: Int, verseNumber: Int): Boolean {
        return withContext(Dispatchers.IO) {
            val refId = "quran_${surahNumber}_${verseNumber}"
            appDao.isBookmarkExists("verse", refId)
        }
    }

    override fun getAllBookmarksFlow(): Flow<List<QuranBookmarkItem>> {
        return appDao.getAllBookmarks().map { entities ->
            entities.filter { it.type == "verse" }.map { e ->
                QuranBookmarkItem(
                    id = e.id,
                    type = e.type,
                    surahNumber = e.surahNumber,
                    verseNumber = e.verseNumber,
                    title = e.title,
                    subtitle = e.subtitle,
                    timestamp = e.timestamp
                )
            }
        }
    }

    override suspend fun toggleFavoriteAyah(
        surahNumber: Int,
        verseNumber: Int,
        title: String,
        subtitle: String
    ): Boolean {
        return withContext(Dispatchers.IO) {
            val id = "verse_${surahNumber}_${verseNumber}"
            val exists = appDao.isFavoriteExists(id)
            if (exists) {
                appDao.deleteFavoriteById(id)
                false
            } else {
                appDao.insertFavorite(
                    FavoriteEntity(
                        id = id,
                        type = "verse",
                        title = title,
                        subtitle = subtitle,
                        timestamp = System.currentTimeMillis()
                    )
                )
                true
            }
        }
    }

    override suspend fun isFavoriteAyah(surahNumber: Int, verseNumber: Int): Boolean {
        return withContext(Dispatchers.IO) {
            val id = "verse_${surahNumber}_${verseNumber}"
            appDao.isFavoriteExists(id)
        }
    }

    override suspend fun toggleFavoriteSurah(surahNumber: Int, title: String, subtitle: String): Boolean {
        return withContext(Dispatchers.IO) {
            val id = "surah_${surahNumber}"
            val exists = appDao.isFavoriteExists(id)
            if (exists) {
                appDao.deleteFavoriteById(id)
                false
            } else {
                appDao.insertFavorite(
                    FavoriteEntity(
                        id = id,
                        type = "surah",
                        title = title,
                        subtitle = subtitle,
                        timestamp = System.currentTimeMillis()
                    )
                )
                true
            }
        }
    }

    override suspend fun isFavoriteSurah(surahNumber: Int): Boolean {
        return withContext(Dispatchers.IO) {
            val id = "surah_${surahNumber}"
            appDao.isFavoriteExists(id)
        }
    }

    override suspend fun getNoteForAyah(surahNumber: Int, verseNumber: Int): QuranNote? {
        return withContext(Dispatchers.IO) {
            val entity = appDao.getQuranNoteForAyah(surahNumber, verseNumber)
            entity?.let {
                QuranNote(
                    id = it.id,
                    surahNumber = it.surahNumber,
                    verseNumber = it.verseNumber,
                    noteText = it.noteText,
                    timestamp = it.timestamp
                )
            }
        }
    }

    override suspend fun saveNoteForAyah(surahNumber: Int, verseNumber: Int, noteText: String) {
        withContext(Dispatchers.IO) {
            val id = "note_${surahNumber}_${verseNumber}"
            if (noteText.isBlank()) {
                appDao.deleteQuranNoteById(id)
            } else {
                appDao.insertQuranNote(
                    QuranNoteEntity(
                        id = id,
                        surahNumber = surahNumber,
                        verseNumber = verseNumber,
                        noteText = noteText,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    override suspend fun deleteNoteForAyah(surahNumber: Int, verseNumber: Int) {
        withContext(Dispatchers.IO) {
            appDao.deleteQuranNoteByAyah(surahNumber, verseNumber)
        }
    }

    override fun getAllNotesFlow(): Flow<List<QuranNote>> {
        return appDao.getAllQuranNotes().map { entities ->
            entities.map {
                QuranNote(
                    id = it.id,
                    surahNumber = it.surahNumber,
                    verseNumber = it.verseNumber,
                    noteText = it.noteText,
                    timestamp = it.timestamp
                )
            }
        }
    }
}
