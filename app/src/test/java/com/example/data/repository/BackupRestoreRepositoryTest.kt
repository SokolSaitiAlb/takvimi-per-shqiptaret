package com.example.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.BookmarkEntity
import com.example.data.database.DhikrSessionEntity
import com.example.data.database.FavoriteEntity
import com.example.data.database.FastingLogEntity
import com.example.data.database.PrayerProgressEntity
import com.example.data.database.QuranNoteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupRestoreRepositoryTest {
    private lateinit var context: Context
    private lateinit var sourceDb: AppDatabase
    private lateinit var targetDb: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        sourceDb = inMemoryDatabase()
        targetDb = inMemoryDatabase()
    }

    @After
    fun tearDown() {
        sourceDb.close()
        targetDb.close()
    }

    @Test
    fun jsonBackupRestoresAllSupportedRecordsAndPreservesUnrelatedRows() = runBlocking {
        val sourceDao = sourceDb.appDao()
        sourceDao.insertBookmark(
            BookmarkEntity(
                id = 7,
                type = "verse",
                referenceId = "1:1",
                title = "El-Fatiha",
                subtitle = "Ajeti i parë",
                surahNumber = 1,
                verseNumber = 1,
                timestamp = 100L
            )
        )
        sourceDao.insertFavorite(FavoriteEntity("surah_1", "surah", "El-Fatiha", timestamp = 101L))
        sourceDao.insertQuranNote(QuranNoteEntity("note_1_1", 1, 1, "Shënimi im", 102L))
        sourceDao.insertDhikrSession(DhikrSessionEntity("subhanallah", 12, 33, timestamp = 103L))
        sourceDao.insertPrayerProgress(PrayerProgressEntity("2026-12-11", fajr = true, dhuhr = true, timestamp = 104L))
        sourceDao.insertFastingLog(FastingLogEntity("2026-12-10", "MONDAY_THURSDAY", true, "Agjërim", 105L))

        val targetDao = targetDb.appDao()
        targetDao.insertFavorite(FavoriteEntity("local_keep", "surah", "Ruajtur lokalisht"))

        val backup = BackupRestoreRepository(sourceDb, context).createJsonBackup()
        val restored = BackupRestoreRepository(targetDb, context).restoreFromJson(backup)

        assertTrue(restored)
        assertEquals("El-Fatiha", targetDao.getAllBookmarks().first().single().title)
        assertEquals(setOf("surah_1", "local_keep"), targetDao.getAllFavorites().first().map { it.id }.toSet())
        assertEquals("Shënimi im", targetDao.getAllQuranNotes().first().single().noteText)
        assertEquals(12, targetDao.getAllDhikrSessions().first().single().count)
        assertTrue(targetDao.getAllPrayerProgressFlow().first().single().fajr)
        assertEquals("MONDAY_THURSDAY", targetDao.getAllFastingLogsFlow().first().single().type)
    }

    @Test
    fun invalidBackupReturnsFalseWithoutChangingDatabase() = runBlocking {
        val dao = targetDb.appDao()
        dao.insertFavorite(FavoriteEntity("keep", "surah", "Mos e fshi"))

        val restored = BackupRestoreRepository(targetDb, context).restoreFromJson(
            """{"bookmarksCount":1,"rawJsonPayload":"{\"bookmarks\":[{}]}"}"""
        )

        assertFalse(restored)
        assertEquals(listOf("keep"), dao.getAllFavorites().first().map { it.id })
        assertTrue(dao.getAllBookmarks().first().isEmpty())
    }

    private fun inMemoryDatabase(): AppDatabase =
        Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
}
