package com.example.learning

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.learning.data.LearningRepositoryImpl
import com.example.learning.domain.LessonStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LearningRepositoryTest {

    @Test
    fun repositoryEmitsEighteenLessons() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LearningRepositoryImpl(context)
        val items = repo.lessons.first()
        assertEquals(18, items.size)
        assertEquals(1, items.first().lesson.number)
        assertEquals(18, items.last().lesson.number)
        assertEquals(LessonStatus.NOT_STARTED, items.first().progress.status)
    }

    @Test
    fun progressPersists() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = LearningRepositoryImpl(context)
        repo.setLessonStatus("lesson_1", LessonStatus.COMPLETED)
        val items = repo.lessons.first()
        assertEquals(LessonStatus.COMPLETED, items.first().progress.status)
        repo.resetLesson("lesson_1")
    }
}
