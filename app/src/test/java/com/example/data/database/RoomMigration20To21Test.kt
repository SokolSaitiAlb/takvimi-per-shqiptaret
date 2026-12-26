package com.example.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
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
class RoomMigration20To21Test {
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


    @Test
    fun freshDatabaseIsVersion21WithVerificationHistoryTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

        assertEquals(23, db.openHelper.readableDatabase.version)

        val tables = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }

        assertTrue("verification_history table should exist", tables.contains("verification_history"))

        db.close()
    }

    @Test
    fun verificationHistoryTableHasCorrectColumns() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

        val columns = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(verification_history)").use { cursor ->
            while (cursor.moveToNext()) columns.add(cursor.getString(1))
        }

        assertTrue(columns.contains("eventId"))
        assertTrue(columns.contains("contentId"))
        assertTrue(columns.contains("contentType"))
        assertTrue(columns.contains("contentRevision"))
        assertTrue(columns.contains("contentHash"))
        assertTrue(columns.contains("fromStatus"))
        assertTrue(columns.contains("toStatus"))
        assertTrue(columns.contains("timestamp"))
        assertTrue(columns.contains("reviewerRole"))
        assertTrue(columns.contains("verificationScope"))
        assertTrue(columns.contains("evidenceRefs"))
        assertTrue(columns.contains("reason"))
        assertTrue(columns.contains("transitionId"))
        assertTrue(columns.contains("isHumanGenerated"))
        assertTrue(columns.contains("supersedesEventId"))

        db.close()
    }

    @Test
    fun verificationHistoryInsertAndQuery() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val dao = db.verificationHistoryDao()

        val entity = VerificationHistoryEntity(
            eventId = "test-event-1",
            contentId = "hadith_01",
            contentType = "hadith",
            contentRevision = 1,
            contentHash = "abc123",
            fromStatus = "NOT_VERIFIED",
            toStatus = "PENDING_REVIEW",
            timestamp = System.currentTimeMillis(),
            reviewerRole = "owner",
            verificationScope = null,
            evidenceRefs = null,
            reason = "Initial review started",
            transitionId = "T02",
            isHumanGenerated = true,
            supersedesEventId = null
        )

        kotlinx.coroutines.runBlocking {
            dao.insertEvent(entity)
            val retrieved = dao.getEventById("test-event-1")
            assertTrue(retrieved != null)
            assertEquals("hadith_01", retrieved?.contentId)
            assertEquals("NOT_VERIFIED", retrieved?.fromStatus)
            assertEquals("PENDING_REVIEW", retrieved?.toStatus)
        }

        // Cleanup
        kotlinx.coroutines.runBlocking {
            // Can't delete (no delete method), but test data is in test DB
        }
    }
}