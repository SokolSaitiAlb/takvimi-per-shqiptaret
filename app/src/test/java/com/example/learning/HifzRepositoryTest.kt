package com.example.learning

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.learning.data.HifzRepositoryImpl
import com.example.learning.domain.HifzSession
import com.example.learning.domain.HifzStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HifzRepositoryTest {

    private fun repo(): HifzRepositoryImpl {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return HifzRepositoryImpl(context, null)
    }

    @Test
    fun createAndRestoreSession() = runBlocking {
        val r = repo()
        val s = HifzSession(id = "s1", surahNumber = 1, startAyah = 1, endAyah = 5)
        assertTrue(r.addSession(s).isSuccess)
        val sessions = r.sessions.first()
        assertEquals(1, sessions.size)
        assertEquals("s1", sessions[0].id)
        assertEquals(HifzStatus.NOT_STARTED, sessions[0].status)
        r.deleteSession("s1")
        Unit
    }

    @Test
    fun updateStatusPreservesFields() = runBlocking {
        val r = repo()
        r.addSession(HifzSession(id = "s2", surahNumber = 2, startAyah = 1, endAyah = 3))
        r.updateStatus("s2", HifzStatus.MEMORIZED, "E qëndrueshme")
        val s = r.sessions.first().first { it.id == "s2" }
        assertEquals(HifzStatus.MEMORIZED, s.status)
        assertEquals("E qëndrueshme", s.selfAssessment)
        assertEquals(2, s.surahNumber)
        assertEquals(1, s.startAyah)
        assertEquals(3, s.endAyah)
        r.deleteSession("s2")
        Unit
    }

    @Test
    fun deleteRemovesOnlySelected() = runBlocking {
        val r = repo()
        r.addSession(HifzSession(id = "a", surahNumber = 1, startAyah = 1, endAyah = 2))
        r.addSession(HifzSession(id = "b", surahNumber = 1, startAyah = 3, endAyah = 4))
        r.deleteSession("a")
        val ids = r.sessions.first().map { it.id }
        assertTrue("a" !in ids)
        assertTrue("b" in ids)
        r.deleteSession("b")
        Unit
    }

    @Test
    fun preservesUnrelatedSessionsOnUpdate() = runBlocking {
        val r = repo()
        r.addSession(HifzSession(id = "x", surahNumber = 1, startAyah = 1, endAyah = 2))
        r.addSession(HifzSession(id = "y", surahNumber = 2, startAyah = 1, endAyah = 2))
        r.updateStatus("x", HifzStatus.LEARNING, null)
        val ids = r.sessions.first().map { it.id }
        assertTrue("x" in ids && "y" in ids)
        r.deleteSession("x")
        r.deleteSession("y")
        Unit
    }

    @Test
    fun invalidSessionRejected() = runBlocking {
        val r = repo()
        assertTrue(r.addSession(HifzSession(id = "", surahNumber = 1, startAyah = 1, endAyah = 2)).isFailure)
        assertTrue(r.addSession(HifzSession(id = "z", surahNumber = 0, startAyah = 1, endAyah = 2)).isFailure)
        assertTrue(r.addSession(HifzSession(id = "z", surahNumber = 1, startAyah = 5, endAyah = 2)).isFailure)
        Unit
    }

    @Test
    fun duplicateIdRejected() = runBlocking {
        val r = repo()
        r.addSession(HifzSession(id = "dup", surahNumber = 1, startAyah = 1, endAyah = 2))
        assertTrue(r.addSession(HifzSession(id = "dup", surahNumber = 1, startAyah = 1, endAyah = 2)).isFailure)
        r.deleteSession("dup")
        Unit
    }

    @Test
    fun emptyStorageReturnsEmpty() = runBlocking {
        val r = repo()
        r.sessions.first().forEach { r.deleteSession(it.id) }
        assertEquals(0, r.sessions.first().size)
        Unit
    }
}
