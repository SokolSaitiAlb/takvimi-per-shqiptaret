package com.example.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.database.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerificationMigrationPathTest {

    private fun inMemoryDb(): androidx.sqlite.db.SupportSQLiteDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        return db.openHelper.writableDatabase
    }

    @Test
    fun migration20To21CreatesHistoryTableAndTriggers() {
        val db = inMemoryDb()
        // Simulate v20: drop verification tables if present (in-memory DB starts at v23)
        db.execSQL("DROP TABLE IF EXISTS verification_history")
        db.execSQL("DROP TABLE IF EXISTS verification_state")

        // Run migration 20->21
        AppDatabase.MIGRATION_20_21.migrate(db)

        // Verify table exists
        val tables = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) tables.add(c.getString(0))
        }
        assertTrue("verification_history should exist", tables.contains("verification_history"))

        // Verify triggers
        val triggers = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='trigger'").use { c ->
            while (c.moveToNext()) triggers.add(c.getString(0))
        }
        assertTrue("update trigger should exist", triggers.contains("prevent_verification_history_update"))
        assertTrue("delete trigger should exist", triggers.contains("prevent_verification_history_delete"))

        // Verify indexes
        val indexes = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='index' AND tbl_name='verification_history'").use { c ->
            while (c.moveToNext()) indexes.add(c.getString(0))
        }
        assertTrue("contentId index should exist", indexes.contains("index_verification_history_contentId"))
        assertTrue("contentType index should exist", indexes.contains("index_verification_history_contentType"))
        assertTrue("timestamp index should exist", indexes.contains("index_verification_history_timestamp"))

        db.close()
    }

    @Test
    fun migration20To21PreservesDataOnReRun() {
        val db = inMemoryDb()
        db.execSQL("DROP TABLE IF EXISTS verification_history")
        db.execSQL("DROP TABLE IF EXISTS verification_state")

        AppDatabase.MIGRATION_20_21.migrate(db)

        // Insert a history event
        db.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, " +
                "fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated) " +
                "VALUES ('evt-1','c1','hadith',1,'h1','NOT_VERIFIED','PENDING_REVIEW',1000,'owner','T02',1)"
        )

        // Re-running migration should be idempotent (IF NOT EXISTS)
        AppDatabase.MIGRATION_20_21.migrate(db)

        // Data preserved
        db.query("SELECT eventId FROM verification_history").use { c ->
            assertTrue("history event should survive re-run", c.moveToNext())
            assertEquals("evt-1", c.getString(0))
        }

        db.close()
    }

    @Test
    fun migration21To22CreatesStateTable() {
        val db = inMemoryDb()
        db.execSQL("DROP TABLE IF EXISTS verification_history")
        db.execSQL("DROP TABLE IF EXISTS verification_state")

        // First create history table
        AppDatabase.MIGRATION_20_21.migrate(db)

        // Preserve a history event
        db.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, " +
                "fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated) " +
                "VALUES ('evt-1','c1','hadith',1,'h1','NOT_VERIFIED','PENDING_REVIEW',1000,'owner','T02',1)"
        )

        // Run migration 21->22
        AppDatabase.MIGRATION_21_22.migrate(db)

        // verification_state table created
        val tables = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) tables.add(c.getString(0))
        }
        assertTrue("verification_state should exist", tables.contains("verification_state"))

        // History preserved
        db.query("SELECT eventId FROM verification_history").use { c ->
            assertTrue("history should be preserved", c.moveToNext())
            assertEquals("evt-1", c.getString(0))
        }

        // State indexes
        val indexes = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='index' AND tbl_name='verification_state'").use { c ->
            while (c.moveToNext()) indexes.add(c.getString(0))
        }
        assertTrue("contentType index should exist", indexes.contains("index_verification_state_contentType"))
        assertTrue("verificationStatus index should exist", indexes.contains("index_verification_state_verificationStatus"))

        db.close()
    }

    @Test
    fun migration22To23AddsIdempotencyKeyColumnAndIndex() {
        val db = inMemoryDb()
        db.execSQL("DROP TABLE IF EXISTS verification_history")
        db.execSQL("DROP TABLE IF EXISTS verification_state")

        AppDatabase.MIGRATION_20_21.migrate(db)
        AppDatabase.MIGRATION_21_22.migrate(db)

        // Insert a history event (without idempotencyKey)
        db.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, " +
                "fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated) " +
                "VALUES ('evt-1','c1','hadith',1,'h1','NOT_VERIFIED','PENDING_REVIEW',1000,'owner','T02',1)"
        )

        // Run migration 22->23
        AppDatabase.MIGRATION_22_23.migrate(db)

        // idempotencyKey column exists
        val cols = mutableSetOf<String>()
        db.query("PRAGMA table_info(verification_history)").use { c ->
            while (c.moveToNext()) cols.add(c.getString(1))
        }
        assertTrue("idempotencyKey column should exist", cols.contains("idempotencyKey"))

        // Existing data preserved with null idempotencyKey
        db.query("SELECT eventId, idempotencyKey FROM verification_history").use { c ->
            assertTrue("history event should survive", c.moveToNext())
            assertEquals("evt-1", c.getString(0))
            assertTrue("idempotencyKey should be null for old data", c.isNull(1))
        }

        // Unique index exists
        val indexes = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='index' AND tbl_name='verification_history'").use { c ->
            while (c.moveToNext()) indexes.add(c.getString(0))
        }
        assertTrue("idempotencyKey unique index should exist", indexes.contains("index_verification_history_idempotencyKey"))

        db.close()
    }

    @Test
    fun migration22To23EnforcesIdempotencyUniqueness() {
        val db = inMemoryDb()
        db.execSQL("DROP TABLE IF EXISTS verification_history")
        db.execSQL("DROP TABLE IF EXISTS verification_state")

        AppDatabase.MIGRATION_20_21.migrate(db)
        AppDatabase.MIGRATION_21_22.migrate(db)
        AppDatabase.MIGRATION_22_23.migrate(db)

        db.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, " +
                "fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated, idempotencyKey) " +
                "VALUES ('evt-1','c1','hadith',1,'h1','NOT_VERIFIED','PENDING_REVIEW',1000,'owner','T02',1,'key-1')"
        )

        // Duplicate idempotencyKey should fail
        var threw = false
        try {
            db.execSQL(
                "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, " +
                    "fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated, idempotencyKey) " +
                    "VALUES ('evt-2','c2','hadith',1,'h1','NOT_VERIFIED','PENDING_REVIEW',1001,'owner','T02',1,'key-1')"
            )
        } catch (e: Exception) {
            threw = true
        }
        assertTrue("duplicate idempotencyKey should be rejected", threw)

        db.close()
    }

    @Test
    fun triggerBlocksUpdateAfterMigration() {
        val db = inMemoryDb()
        db.execSQL("DROP TABLE IF EXISTS verification_history")
        db.execSQL("DROP TABLE IF EXISTS verification_state")

        AppDatabase.MIGRATION_20_21.migrate(db)

        db.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, contentHash, " +
                "fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated) " +
                "VALUES ('evt-1','c1','hadith',1,'h1','NOT_VERIFIED','PENDING_REVIEW',1000,'owner','T02',1)"
        )

        var threw = false
        try {
            db.execSQL("UPDATE verification_history SET toStatus = 'VERIFIED' WHERE eventId = 'evt-1'")
        } catch (e: Exception) {
            threw = true
        }
        assertTrue("UPDATE should be blocked by trigger", threw)

        var threwDelete = false
        try {
            db.execSQL("DELETE FROM verification_history WHERE eventId = 'evt-1'")
        } catch (e: Exception) {
            threwDelete = true
        }
        assertTrue("DELETE should be blocked by trigger", threwDelete)

        db.close()
    }

    @Test
    fun fullMigrationChainCreatesAllTables() {
        val db = inMemoryDb()
        db.execSQL("DROP TABLE IF EXISTS verification_history")
        db.execSQL("DROP TABLE IF EXISTS verification_state")

        // Run full chain
        AppDatabase.MIGRATION_20_21.migrate(db)
        AppDatabase.MIGRATION_21_22.migrate(db)
        AppDatabase.MIGRATION_22_23.migrate(db)

        val tables = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='table'").use { c ->
            while (c.moveToNext()) tables.add(c.getString(0))
        }
        assertTrue("verification_history should exist", tables.contains("verification_history"))
        assertTrue("verification_state should exist", tables.contains("verification_state"))

        db.close()
    }
}
