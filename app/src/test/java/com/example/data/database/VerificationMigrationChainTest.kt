package com.example.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class VerificationMigrationChainTest {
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


    private fun createVersionDatabase(version: Int): androidx.sqlite.db.SupportSQLiteDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .fallbackToDestructiveMigration()
            .build()
        // We can't easily set version via builder, so we use the helper
        return db.openHelper.readableDatabase
    }

    @Test
    fun freshDatabaseHasVerificationHistoryTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val tables = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }
        assertTrue("verification_history should exist", tables.contains("verification_history"))
        assertTrue("verification_state should exist", tables.contains("verification_state"))
        db.close()
    }

    @Test
    fun freshDatabaseHasVerificationHistoryTriggers() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val triggers = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='trigger'").use { cursor ->
            while (cursor.moveToNext()) triggers.add(cursor.getString(0))
        }
        assertTrue("prevent_verification_history_update should exist", triggers.contains("prevent_verification_history_update"))
        assertTrue("prevent_verification_history_delete should exist", triggers.contains("prevent_verification_history_delete"))
        db.close()
    }

    @Test
    fun freshDatabaseHasIdempotencyKeyColumn() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val columns = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("PRAGMA table_info(verification_history)").use { cursor ->
            while (cursor.moveToNext()) columns.add(cursor.getString(1))
        }
        assertTrue("idempotencyKey should exist", columns.contains("idempotencyKey"))
        db.close()
    }

    @Test
    fun freshDatabaseHasVerificationStateIndexes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val indexes = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='index' AND tbl_name='verification_state'").use { cursor ->
            while (cursor.moveToNext()) indexes.add(cursor.getString(0))
        }
        assertTrue("index_verification_state_contentType should exist", indexes.contains("index_verification_state_contentType"))
        assertTrue("index_verification_state_verificationStatus should exist", indexes.contains("index_verification_state_verificationStatus"))
        db.close()
    }

    @Test
    fun freshDatabaseHasVerificationHistoryIndexes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getDatabase(context)
        val indexes = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='index' AND tbl_name='verification_history'").use { cursor ->
            while (cursor.moveToNext()) indexes.add(cursor.getString(0))
        }
        assertTrue("index_verification_history_contentId should exist", indexes.contains("index_verification_history_contentId"))
        assertTrue("index_verification_history_contentType should exist", indexes.contains("index_verification_history_contentType"))
        assertTrue("index_verification_history_timestamp should exist", indexes.contains("index_verification_history_timestamp"))
        assertTrue("index_verification_history_idempotencyKey should exist", indexes.contains("index_verification_history_idempotencyKey"))
        db.close()
    }
}