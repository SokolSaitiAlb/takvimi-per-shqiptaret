package com.example.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.QuranStudyPlanEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuranStudyPlansRepositoryTest {
    private lateinit var database: AppDatabase
    private lateinit var repository: QuranStudyPlansRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = QuranStudyPlansRepository(database.appDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun readerPositionUpdatesActivePlanAndProgressNeverMovesBackwards() = runBlocking {
        val dao = database.appDao()
        dao.insertStudyPlan(
            QuranStudyPlanEntity(
                id = "active-plan",
                title = "Khatm 30 ditë",
                currentSurah = 1,
                currentVerse = 1,
                completedVersesCount = 0,
                totalVersesCount = 6236,
                isActive = true
            )
        )

        repository.updatePlanProgress(surahNumber = 2, verseNumber = 10, globalVerseNumber = 137)
        var plan = dao.getActiveStudyPlanFlow().first()!!

        assertEquals(2, plan.currentSurah)
        assertEquals(10, plan.currentVerse)
        assertEquals(137, plan.completedVersesCount)

        repository.updatePlanProgress(surahNumber = 1, verseNumber = 5, globalVerseNumber = 5)
        plan = dao.getActiveStudyPlanFlow().first()!!

        assertEquals(1, plan.currentSurah)
        assertEquals(5, plan.currentVerse)
        assertEquals(137, plan.completedVersesCount)
    }

    @Test
    fun progressUpdateDoesNothingWhenThereIsNoActivePlan() = runBlocking {
        repository.updatePlanProgress(surahNumber = 1, verseNumber = 1, globalVerseNumber = 1)
        assertEquals(emptyList<QuranStudyPlanEntity>(), database.appDao().getAllStudyPlansFlow().first())
    }
}
