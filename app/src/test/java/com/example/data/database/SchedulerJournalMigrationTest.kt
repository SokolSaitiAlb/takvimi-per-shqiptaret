package com.example.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SchedulerJournalMigrationTest {
    @Test
    fun `fresh database has scheduler tables`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val cursor = db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='table'")
        val tables = mutableSetOf<String>()
        while (cursor.moveToNext()) tables.add(cursor.getString(0))
        cursor.close()
        assertTrue("scheduler_journal missing", tables.contains("scheduler_journal"))
        assertTrue("scheduler_dedupe_keys missing", tables.contains("scheduler_dedupe_keys"))
        assertTrue("scheduler_retry_state missing", tables.contains("scheduler_retry_state"))
        db.close()
    }
}