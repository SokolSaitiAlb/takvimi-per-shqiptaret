package com.example.data.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.InputStreamReader

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigration19To20Test {

    private fun createVersionDatabase(version: Int): androidx.sqlite.db.SupportSQLiteDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name("migration_chain_test.db")
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        ).writableDatabase

        val schemaStream = javaClass.getResourceAsStream("/databases/$version.json")
            ?: throw IllegalStateException("Missing schema resource schemas/$version.json")
        val schema = JSONObject(InputStreamReader(schemaStream).readText())
        val database = schema.getJSONObject("database")
        val createMaster = database.getJSONArray("setupQueries")
        for (i in 0 until createMaster.length()) {
            db.execSQL(createMaster.getString(i))
        }
        val entities = database.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val tableName = entity.getString("tableName")
            val createSql = entity.getString("createSql").replace("\${TABLE_NAME}", tableName)
            db.execSQL(createSql)
        }
        return db
    }

    @Test
    fun migrationChain18To19To20DropsObsoleteTablesAndPreservesPersonalData() {
        val db = createVersionDatabase(18)

        db.execSQL("INSERT INTO dhikr_history (dhikrId, dhikrName, count, durationMs, timestamp) VALUES ('subhanallah', 'Subhanallah', 42, 1000, 123456)")
        db.execSQL("INSERT INTO dhikr_statistics (dateLabel, totalCount, sessionCount, activeTimeMs) VALUES ('2026-06-19', 42, 1, 1000)")
        db.execSQL("INSERT INTO dhikr_sessions (dhikrId, count, target, isCustom, orderIndex, timestamp) VALUES ('subhanallah', 42, 33, 0, 0, 123456)")
        db.execSQL("INSERT INTO prayer_progress (date, fajr, dhuhr, asr, maghrib, isha, timestamp) VALUES ('2026-06-19', 1, 1, 1, 1, 1, 123456)")
        db.execSQL("INSERT INTO quran_study_progress (id, lastSurahNumber, lastVerseNumber, totalStudyTimeMs, completedSurahsJson, completedJuzJson, lastStudyTimestamp) VALUES ('study_progress', 2, 255, 1000, '[]', '[1]', 123456)")
        db.execSQL("INSERT INTO bookmarks (type, referenceId, surahNumber, verseNumber, title, subtitle, timestamp) VALUES ('verse', '2:255', 2, 255, 'Ayatul Kursi', '', 123456)")
        db.execSQL("INSERT INTO quran_notes (id, surahNumber, verseNumber, noteText, timestamp) VALUES ('note-1', 2, 255, 'note', 123456)")
        db.execSQL("INSERT INTO fasting_logs (date, type, isCompleted, note, timestamp) VALUES ('2026-06-19', 'RAMADAN', 1, '', 123456)")
        db.execSQL("INSERT INTO unlocked_achievements (badgeId, title, description, category, unlockedAt) VALUES ('first_prayer', 'First Prayer', 'desc', 'PRAYER', 123456)")

        AppDatabase.MIGRATION_18_19.migrate(db)

        db.execSQL("INSERT INTO scheduler_journal (eventId, occurrenceKey, registrationState, deliveryOutcome, deliveryEligibility, fireObservation, retryStatus, attemptCount, idempotencyKey, schemaVersion, createdAt, updatedAt) VALUES ('event-1', 'occ-1', 'REGISTERED', 'DELIVERED', 'ELIGIBLE', 'OBSERVED', 'NONE', 0, 'key-1', 1, 123456, 123456)")

        AppDatabase.MIGRATION_19_20.migrate(db)

        val tables = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }

        assertFalse("dhikr_challenge_local should be removed", tables.contains("dhikr_challenge_local"))
        assertFalse("dhikr_participant_local should be removed", tables.contains("dhikr_participant_local"))
        assertFalse("dhikr_daily_progress_local should be removed", tables.contains("dhikr_daily_progress_local"))
        assertFalse("community_leaderboard_cache should be removed", tables.contains("community_leaderboard_cache"))
        assertFalse("community_milestones_cache should be removed", tables.contains("community_milestones_cache"))

        db.query("SELECT count FROM dhikr_history WHERE id = 1").use { cursor ->
            assertTrue("personal dhikr history should survive migration", cursor.moveToFirst())
            assertEquals(42, cursor.getInt(0))
        }
        db.query("SELECT totalCount FROM dhikr_statistics WHERE dateLabel = '2026-06-19'").use { cursor ->
            assertTrue("personal dhikr statistics should survive migration", cursor.moveToFirst())
            assertEquals(42, cursor.getInt(0))
        }
        db.query("SELECT count FROM dhikr_sessions WHERE dhikrId = 'subhanallah'").use { cursor ->
            assertTrue("personal dhikr sessions should survive migration", cursor.moveToFirst())
            assertEquals(42, cursor.getInt(0))
        }
        db.query("SELECT fajr FROM prayer_progress WHERE date = '2026-06-19'").use { cursor ->
            assertTrue("prayer progress should survive migration", cursor.moveToFirst())
            assertEquals(1, cursor.getInt(0))
        }
        db.query("SELECT lastSurahNumber FROM quran_study_progress WHERE id = 'study_progress'").use { cursor ->
            assertTrue("quran progress should survive migration", cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
        }
        db.query("SELECT surahNumber FROM bookmarks WHERE id = 1").use { cursor ->
            assertTrue("quran bookmarks should survive migration", cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
        }
        db.query("SELECT surahNumber FROM quran_notes WHERE id = 'note-1'").use { cursor ->
            assertTrue("quran notes should survive migration", cursor.moveToFirst())
            assertEquals(2, cursor.getInt(0))
        }
        db.query("SELECT type FROM fasting_logs WHERE date = '2026-06-19'").use { cursor ->
            assertTrue("fasting logs should survive migration", cursor.moveToFirst())
            assertEquals("RAMADAN", cursor.getString(0))
        }
        db.query("SELECT title FROM unlocked_achievements WHERE badgeId = 'first_prayer'").use { cursor ->
            assertTrue("personal achievements should survive migration", cursor.moveToFirst())
            assertEquals("First Prayer", cursor.getString(0))
        }
        db.query("SELECT eventId FROM scheduler_journal WHERE idempotencyKey = 'key-1'").use { cursor ->
            assertTrue("scheduler journal should survive migration", cursor.moveToFirst())
            assertEquals("event-1", cursor.getString(0))
        }

        db.close()
    }

    @Test
    fun freshDatabaseIsVersion20WithoutObsoleteTables() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()

        assertEquals(20, db.openHelper.readableDatabase.version)

        val tables = mutableSetOf<String>()
        db.openHelper.readableDatabase.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) tables.add(cursor.getString(0))
        }

        assertFalse("dhikr_challenge_local should not exist in fresh database", tables.contains("dhikr_challenge_local"))
        assertFalse("dhikr_participant_local should not exist in fresh database", tables.contains("dhikr_participant_local"))
        assertFalse("dhikr_daily_progress_local should not exist in fresh database", tables.contains("dhikr_daily_progress_local"))
        assertFalse("community_leaderboard_cache should not exist in fresh database", tables.contains("community_leaderboard_cache"))
        assertFalse("community_milestones_cache should not exist in fresh database", tables.contains("community_milestones_cache"))
        assertTrue("dhikr_history should exist in fresh database", tables.contains("dhikr_history"))

        db.close()
    }
}
