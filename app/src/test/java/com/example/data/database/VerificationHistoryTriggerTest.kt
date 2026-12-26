package com.example.data.database

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerificationHistoryTriggerTest {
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


    private fun db() = AppDatabase.getDatabase(ApplicationProvider.getApplicationContext<Context>()).openHelper.readableDatabase

    @Test
    fun triggerBlocksUpdateOnVerificationHistory() {
        val database = db()
        // Insert a test row first
        database.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated) " +
                "VALUES ('trigger-test-1', 'content_1', 'hadith', 1, 'hash1', 'NOT_VERIFIED', 'PENDING_REVIEW', 1000, 'owner', 'T02', 1)"
        )

        // Attempt UPDATE — should be blocked by trigger
        try {
            database.execSQL("UPDATE verification_history SET toStatus = 'VERIFIED' WHERE eventId = 'trigger-test-1'")
            fail("UPDATE should have been blocked by trigger")
        } catch (e: Exception) {
            assertTrue("Exception should mention UPDATE not allowed", e.message?.contains("UPDATE not allowed") == true)
        }
    }

    @Test
    fun triggerBlocksDeleteOnVerificationHistory() {
        val database = db()
        // Insert a test row first
        database.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated) " +
                "VALUES ('trigger-test-2', 'content_2', 'hadith', 1, 'hash1', 'NOT_VERIFIED', 'PENDING_REVIEW', 1000, 'owner', 'T02', 1)"
        )

        // Attempt DELETE — should be blocked by trigger
        try {
            database.execSQL("DELETE FROM verification_history WHERE eventId = 'trigger-test-2'")
            fail("DELETE should have been blocked by trigger")
        } catch (e: Exception) {
            assertTrue("Exception should mention DELETE not allowed", e.message?.contains("DELETE not allowed") == true)
        }
    }

    @Test
    fun insertStillWorksOnVerificationHistory() {
        val database = db()
        // INSERT should succeed
        database.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated) " +
                "VALUES ('trigger-test-3', 'content_3', 'hadith', 1, 'hash1', 'NOT_VERIFIED', 'PENDING_REVIEW', 1000, 'owner', 'T02', 1)"
        )
        // Verify it was inserted
        val cursor = database.query("SELECT COUNT(*) FROM verification_history WHERE eventId = 'trigger-test-3'")
        cursor.use {
            assertTrue(it.moveToFirst())
            org.junit.Assert.assertEquals(1, it.getInt(0))
        }
    }

    @Test
    fun selectStillWorksOnVerificationHistory() {
        val database = db()
        // SELECT should work
        val cursor2 = database.query("SELECT eventId FROM verification_history LIMIT 1")
        cursor2.use {
            // Just verify query doesn't throw
            assertTrue(true)
        }
    }
}