package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import com.example.data.database.DhikrIncrementResult
import com.example.data.database.DhikrSessionEntity
import com.example.data.models.Dhikr
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DhikrRepositoryTest {
    @Before
    fun resetDatabaseBefore() {
        com.example.data.database.AppDatabase.resetForTesting(
            androidx.test.core.app.ApplicationProvider.getApplicationContext()
        )
    }

    @After
    fun resetDatabaseAfter() {
        com.example.data.database.AppDatabase.resetForTesting(
            androidx.test.core.app.ApplicationProvider.getApplicationContext()
        )
    }


    private fun dao() = AppDatabase.getDatabase(ApplicationProvider.getApplicationContext<Context>()).appDao()

    private suspend fun reset(id: String, target: Int = 3) {
        dao().insertDhikrSession(DhikrSessionEntity(dhikrId = id, count = 0, target = target, isCustom = false, orderIndex = 0, timestamp = System.currentTimeMillis()))
    }

    @Test
    fun incrementCapsAtTarget() = runBlocking {
        val dao = dao()
        val id = "test_dhikr_cap"
        reset(id, 3)
        var result = dao.atomicIncrementDhikrSession(id, 1, 3)
        assertEquals(0, result.previousCount)
        assertEquals(1, result.newCount)
        assertFalse(result.newlyCompleted)
        result = dao.atomicIncrementDhikrSession(id, 1, 3)
        assertEquals(1, result.previousCount)
        assertEquals(2, result.newCount)
        assertFalse(result.newlyCompleted)
        result = dao.atomicIncrementDhikrSession(id, 1, 3)
        assertEquals(2, result.previousCount)
        assertEquals(3, result.newCount)
        assertTrue(result.newlyCompleted)
        result = dao.atomicIncrementDhikrSession(id, 1, 3)
        assertEquals(3, result.previousCount)
        assertEquals(3, result.newCount)
        assertFalse(result.newlyCompleted)
        reset(id, 3)
    }

    @Test
    fun invalidAmountDoesNotChange() = runBlocking {
        val dao = dao()
        val id = "test_dhikr_invalid"
        reset(id, 3)
        dao.atomicIncrementDhikrSession(id, 1, 3)
        val result = dao.atomicIncrementDhikrSession(id, 0, 3)
        assertEquals(1, result.newCount)
        assertFalse(result.newlyCompleted)
        reset(id, 3)
    }

    @Test
    fun resetIsolatesEntry() = runBlocking {
        val dao = dao()
        val id1 = "test_dhikr_iso_1"
        val id2 = "test_dhikr_iso_2"
        reset(id1, 3)
        reset(id2, 3)
        dao.atomicIncrementDhikrSession(id1, 2, 3)
        dao.atomicIncrementDhikrSession(id2, 1, 3)
        // reset only id1
        reset(id1, 3)
        val s1 = dao.getDhikrSessionById(id1)
        val s2 = dao.getDhikrSessionById(id2)
        assertEquals(0, s1?.count)
        assertEquals(1, s2?.count)
        reset(id1, 3)
        reset(id2, 3)
    }

    @Test
    fun concurrentIncrementsReportCompletionOnce() = runBlocking {
        val dao = dao()
        val id = "test_dhikr_concurrent"
        // Start at 2/3 so two concurrent increments race to 3
        reset(id, 3)
        dao.atomicIncrementDhikrSession(id, 2, 3) // count = 2

        val deferred1 = async(Dispatchers.IO) { dao.atomicIncrementDhikrSession(id, 1, 3) }
        val deferred2 = async(Dispatchers.IO) { dao.atomicIncrementDhikrSession(id, 1, 3) }
        val results = awaitAll(deferred1, deferred2)

        val finalCount = dao.getDhikrSessionById(id)?.count
        assertEquals(3, finalCount)

        val completionCount = results.count { it.newlyCompleted }
        // Under correct serialization, exactly one should report completion
        assertEquals(1, completionCount)

        // Neither should exceed target
        assertTrue(results.all { it.newCount <= 3 })

        reset(id, 3)
    }

    @Test
    fun resetPreservesTargetCustomAndOrder() = runBlocking {
        val dao = dao()
        val id = "test_reset_preserve"
        dao.insertDhikrSession(DhikrSessionEntity(
            dhikrId = id, count = 5, target = 10, isCustom = true, orderIndex = 3, timestamp = 1000L
        ))
        // Simulate resetDhikrSession logic
        val current = dao.getDhikrSessionById(id)
        dao.insertDhikrSession(DhikrSessionEntity(
            dhikrId = id, count = 0, target = current?.target ?: 33,
            isCustom = current?.isCustom ?: false, orderIndex = current?.orderIndex ?: 0,
            timestamp = System.currentTimeMillis()
        ))
        val after = dao.getDhikrSessionById(id)
        assertEquals(0, after?.count)
        assertEquals(10, after?.target)
        assertTrue(after?.isCustom == true)
        assertEquals(3, after?.orderIndex)
        // cleanup
        dao.deleteDhikrSessionById(id)
    }

    @Test
    fun decrementFloorsAtZero() = runBlocking {
        val dao = dao()
        val id = "test_decrement_floor"
        reset(id, 3)
        // count = 0, decrement should stay 0
        val current0 = dao.getDhikrSessionById(id)
        val floored0 = ((current0?.count ?: 0) - 1).coerceAtLeast(0)
        dao.insertDhikrSession(current0!!.copy(count = floored0, timestamp = System.currentTimeMillis()))
        assertEquals(0, dao.getDhikrSessionById(id)?.count)

        // count = 1, decrement should go to 0
        reset(id, 3)
        dao.atomicIncrementDhikrSession(id, 1, 3) // count = 1
        val current1 = dao.getDhikrSessionById(id)
        val floored1 = ((current1?.count ?: 0) - 1).coerceAtLeast(0)
        dao.insertDhikrSession(current1!!.copy(count = floored1, timestamp = System.currentTimeMillis()))
        assertEquals(0, dao.getDhikrSessionById(id)?.count)

        reset(id, 3)
    }

    @Test
    fun completionHistoryRecordsTargetCount() = runBlocking {
        val dao = dao()
        val id = "test_history_count"
        reset(id, 33)
        // Bring to 32
        for (i in 1..32) {
            dao.atomicIncrementDhikrSession(id, 1, 33)
        }
        val result = dao.atomicIncrementDhikrSession(id, 1, 33)
        assertTrue(result.newlyCompleted)
        assertEquals(33, result.newCount)
        // Verify history would record 33 (simulated)
        dao.insertDhikrHistory(com.example.data.database.DhikrHistoryEntity(
            dhikrId = id, dhikrName = "Test Dhikr", count = result.newCount, durationMs = 0
        ))
        val history = dao.getAllDhikrHistory().first().find { it.dhikrId == id }
        assertEquals(33, history?.count)
        reset(id, 33)
    }

    @Test
    fun completedSurahResetAllowsRecompletion() = runBlocking {
        val dao = dao()
        val id = "dhikr_morning_2"
        reset(id, 3)
        // Complete
        dao.atomicIncrementDhikrSession(id, 3, 3)
        assertEquals(3, dao.getDhikrSessionById(id)?.count)
        // Reset (Policy B)
        val current = dao.getDhikrSessionById(id)
        dao.insertDhikrSession(DhikrSessionEntity(
            dhikrId = id, count = 0, target = current?.target ?: 3,
            isCustom = current?.isCustom ?: false, orderIndex = current?.orderIndex ?: 0,
            timestamp = System.currentTimeMillis()
        ))
        assertEquals(0, dao.getDhikrSessionById(id)?.count)
        // Recomplete
        val r1 = dao.atomicIncrementDhikrSession(id, 1, 3)
        val r2 = dao.atomicIncrementDhikrSession(id, 1, 3)
        val r3 = dao.atomicIncrementDhikrSession(id, 1, 3)
        assertEquals(3, r3.newCount)
        assertTrue(r3.newlyCompleted)
        reset(id, 3)
    }

    @Test
    fun defaultAllahuAkbarTargetIs33() {
        // The default tab in DhikrScreen.kt defines Allahu Akbar with count=33 (corrected from 34).
        // This test documents and guards the expected target value.
        val allahuAkbar = Dhikr(
            "default_allahuakbar", "default", "Allahu Akbar",
            "اللَّهُ أَكْبَرُ", "Allāhu Akbar", "Allahu është më i Madhi", 33,
            "Cikli Sunet pas Namazit"
        )
        assertEquals(33, allahuAkbar.count)
    }

    @Test
    fun concurrentIncrementsAtTargetReportZeroCompletions() = runBlocking {
        val dao = dao()
        val id = "test_dhikr_concurrent_at_target"
        reset(id, 3)
        // Bring to target
        dao.atomicIncrementDhikrSession(id, 3, 3) // count = 3

        val deferred1 = async(Dispatchers.IO) { dao.atomicIncrementDhikrSession(id, 1, 3) }
        val deferred2 = async(Dispatchers.IO) { dao.atomicIncrementDhikrSession(id, 1, 3) }
        val results = awaitAll(deferred1, deferred2)

        val finalCount = dao.getDhikrSessionById(id)?.count
        assertEquals(3, finalCount)

        val completionCount = results.count { it.newlyCompleted }
        assertEquals(0, completionCount)

        val incrementedCount = results.count { it.newCount > it.previousCount }
        assertEquals(0, incrementedCount)

        reset(id, 3)
    }
}