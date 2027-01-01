package com.example.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.DhikrSessionEntity
import com.example.data.preferences.LocationPreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersistenceRegressionTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("quran_reader_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("reading_progress_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun trackingTogglePrayerIsIdempotentAndUpdatesStatisticsAtomically() = runBlocking {
        val repository = TrackingRepository(database.appDao())
        val date = "2026-06-19"

        repository.togglePrayer(date, "Fajr", true)
        assertEquals(1, database.appDao().getAppStatistics()?.totalPrayers)

        repository.togglePrayer(date, "Fajr", true)
        assertEquals(1, database.appDao().getAppStatistics()?.totalPrayers)

        repository.togglePrayer(date, "Fajr", false)
        assertEquals(0, database.appDao().getAppStatistics()?.totalPrayers)

        repository.togglePrayer(date, "Fajr", false)
        assertEquals(0, database.appDao().getAppStatistics()?.totalPrayers)

        listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach {
            repository.togglePrayer(date, it, true)
        }
        var stats = database.appDao().getAppStatistics()!!
        assertEquals(5, stats.totalPrayers)
        assertEquals(1, stats.perfectDays)

        // Repeating an already-applied state must not corrupt totals or perfect days.
        repository.togglePrayer(date, "Fajr", true)
        stats = database.appDao().getAppStatistics()!!
        assertEquals(5, stats.totalPrayers)
        assertEquals(1, stats.perfectDays)

        repository.togglePrayer(date, "Isha", false)
        stats = database.appDao().getAppStatistics()!!
        assertEquals(4, stats.totalPrayers)
        assertEquals(0, stats.perfectDays)
    }

    @Test
    fun quranReadingProgressPersistsScrollPositionAndReplacesSingleLastReadBookmark() = runBlocking {
        val repository = QuranReaderRepositoryImpl(context, database.appDao())

        repository.saveReadingProgress(2, 255, 420)
        val progress = repository.getReadingProgressFlow().first()
        assertEquals(2, progress.lastSurahNumber)
        assertEquals(255, progress.lastVerseNumber)
        assertEquals(420, progress.scrollPosition)

        assertEquals(
            1,
            database.appDao().getAllBookmarks().first().count { it.type == "last_read" }
        )

        repository.saveReadingProgress(3, 10, 88)
        val progressAfterUpdate = repository.getReadingProgressFlow().first()
        assertEquals(3, progressAfterUpdate.lastSurahNumber)
        assertEquals(10, progressAfterUpdate.lastVerseNumber)
        assertEquals(88, progressAfterUpdate.scrollPosition)

        val lastReadRows = database.appDao().getAllBookmarks().first().filter { it.type == "last_read" }
        assertEquals(1, lastReadRows.size)
        assertEquals("quran_last_read", lastReadRows.single().referenceId)
    }

    @Test
    fun quranConcurrentProgressSavesKeepOneLastReadRow() = runBlocking {
        val repository = QuranReaderRepositoryImpl(context, database.appDao())

        (1..24).map { index ->
            async(Dispatchers.IO) {
                repository.saveReadingProgress(2, index, index * 10)
            }
        }.awaitAll()

        val lastReadRows = database.appDao().getAllBookmarks().first().filter { it.type == "last_read" }
        assertEquals(1, lastReadRows.size)
        assertEquals("quran_last_read", lastReadRows.single().referenceId)
    }

    @Test
    fun readingProgressRepositoryPersistsSectionAndScrollTogether() {
        val repository = ReadingProgressRepository(context)
        repository.saveProgress("Kapitulli i Fikhut", 77)
        repository.markArticleAsRead("fiqh", "Kapitulli i Fikhut")

        val recreated = ReadingProgressRepository(context)
        assertEquals("Kapitulli i Fikhut", recreated.lastReadSection)
        assertEquals(77, recreated.lastScrollPosition)
        val prefs = context.getSharedPreferences("reading_progress_prefs", Context.MODE_PRIVATE)
        assertTrue(prefs.getBoolean("fiqh_Kapitulli i Fikhut_read", false))
    }

    @Test
    fun dhikrConcurrentIncrementsKeepSessionAndDailyStatisticsConsistent() = runBlocking {
        val dao = database.appDao()
        val assetRepository = AssetRepository(
            context,
            LocationRepository(
                context,
                LocationPreferencesManager(context),
                DatasetResolver(context)
            )
        )
        val repository = DhikrRepositoryImpl(dao, assetRepository)
        val dhikrId = "test_repo_concurrent_stats"
        dao.insertDhikrSession(
            DhikrSessionEntity(
                dhikrId = dhikrId,
                count = 0,
                target = 100,
                isCustom = false,
                orderIndex = 0,
                timestamp = 1000L
            )
        )

        (1..40).map {
            async(Dispatchers.IO) {
                repository.incrementDhikrCount(dhikrId, 1, 100, syncStats = true)
            }
        }.awaitAll()

        assertEquals(40, dao.getDhikrSessionById(dhikrId)?.count)
        val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val stats = dao.getDhikrStatistics(dateLabel)
        assertEquals(40, stats?.totalCount)
        assertEquals(20_000L, stats?.activeTimeMs)
    }
}
