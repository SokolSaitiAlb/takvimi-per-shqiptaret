package com.example.data.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test-only wrapper for Room 2.8.4's MigrationTestHelper under Robolectric on Windows.
 *
 * SupportSQLiteDriver compares the requested database path and helper name by taking the
 * substring after the last '/'; Robolectric returns Windows backslash paths, so the comparison
 * fails unless the helper reports the full absolute path as its database name.
 */
private class AbsolutePathOpenHelperFactory : SupportSQLiteOpenHelper.Factory {
    private val delegate = FrameworkSQLiteOpenHelperFactory()

    override fun create(configuration: SupportSQLiteOpenHelper.Configuration): SupportSQLiteOpenHelper {
        val helper = delegate.create(configuration)
        val absoluteName = configuration.context.getDatabasePath(configuration.name).absolutePath
        return object : SupportSQLiteOpenHelper {
            override val databaseName: String get() = absoluteName
            override fun setWriteAheadLoggingEnabled(enabled: Boolean) = helper.setWriteAheadLoggingEnabled(enabled)
            override val writableDatabase: SupportSQLiteDatabase get() = helper.writableDatabase
            override val readableDatabase: SupportSQLiteDatabase get() = helper.readableDatabase
            override fun close() = helper.close()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationEndToEndTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        "com.example.data.database.AppDatabase",
        AbsolutePathOpenHelperFactory()
    )

    @Before
    fun setUp() {
        AppDatabase.resetForTesting(context)
    }

    @After
    fun tearDown() {
        AppDatabase.resetForTesting(context)
    }

    @Test
    fun migration18To23_preservesEveryRetainedTableAndDropsObsoleteTables() {
        exerciseMigrationFrom(18, "migration_e2e_18.db")
    }

    @Test
    fun migration19To23_preservesSchedulerAndPersonalData() {
        exerciseMigrationFrom(19, "migration_e2e_19.db")
    }

    @Test
    fun migration20To23_preservesDataAndCreatesVerificationTables() {
        exerciseMigrationFrom(20, "migration_e2e_20.db")
    }

    @Test
    fun migration21To23_preservesDataAndAddsIdempotencyKeyAndStateTable() {
        exerciseMigrationFrom(21, "migration_e2e_21.db")
    }

    @Test
    fun migration22To23_preservesDataAndAddsIdempotencyKeyAndIndices() {
        exerciseMigrationFrom(22, "migration_e2e_22.db")
    }

    @Test
    fun migration22To23_repairsLegacyDriftedSchedulerSchemaWithoutDataLoss() {
        val dbName = "migration_e2e_legacy_drift.db"
        val db = helper.createDatabase(dbName, 22)

        // Recreate scheduler tables exactly as the legacy MIGRATION_18_19 SQL did: extra SQL
        // DEFAULT clauses and two extra indices absent from the exported schema.
        db.execSQL("DROP TABLE scheduler_journal")
        db.execSQL(
            "CREATE TABLE scheduler_journal (" +
                "rowId INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "eventId TEXT NOT NULL, " +
                "occurrenceKey TEXT NOT NULL, " +
                "registrationState TEXT NOT NULL, " +
                "deliveryOutcome TEXT NOT NULL, " +
                "deliveryEligibility TEXT NOT NULL, " +
                "fireObservation TEXT NOT NULL, " +
                "retryStatus TEXT NOT NULL, " +
                "attemptCount INTEGER NOT NULL DEFAULT 0, " +
                "approvedMaxAttempts INTEGER, " +
                "idempotencyKey TEXT NOT NULL, " +
                "schemaVersion INTEGER NOT NULL DEFAULT 1, " +
                "createdAt INTEGER NOT NULL, " +
                "updatedAt INTEGER NOT NULL" +
                ")"
        )
        db.execSQL("CREATE UNIQUE INDEX index_scheduler_journal_idempotencyKey ON scheduler_journal(idempotencyKey)")
        db.execSQL("CREATE INDEX index_scheduler_journal_occurrenceKey ON scheduler_journal(occurrenceKey)")
        db.execSQL("CREATE INDEX index_scheduler_journal_eventId ON scheduler_journal(eventId)")
        db.execSQL(
            "INSERT INTO scheduler_journal (eventId, occurrenceKey, registrationState, deliveryOutcome, " +
                "deliveryEligibility, fireObservation, retryStatus, attemptCount, approvedMaxAttempts, " +
                "idempotencyKey, schemaVersion, createdAt, updatedAt) VALUES " +
                "('legacy-event', 'legacy-occ', 'REGISTERED', 'DURABLY_RECORDED', 'ELIGIBLE', " +
                "'DURABLY_RECORDED', 'NONE', 2, 5, 'legacy-key', 1, 111, 222)"
        )

        db.execSQL("DROP TABLE scheduler_dedupe_keys")
        db.execSQL(
            "CREATE TABLE scheduler_dedupe_keys (" +
                "deliveryKey TEXT NOT NULL PRIMARY KEY, " +
                "deliveredAt INTEGER NOT NULL, " +
                "publicationUncertain INTEGER NOT NULL DEFAULT 0" +
                ")"
        )
        db.execSQL("INSERT INTO scheduler_dedupe_keys (deliveryKey, deliveredAt, publicationUncertain) VALUES ('legacy-delivery', 333, 1)")

        db.execSQL("DROP TABLE scheduler_retry_state")
        db.execSQL(
            "CREATE TABLE scheduler_retry_state (" +
                "occurrenceKey TEXT NOT NULL PRIMARY KEY, " +
                "eventId TEXT NOT NULL, " +
                "attemptCount INTEGER NOT NULL DEFAULT 0, " +
                "approvedMaxAttempts INTEGER, " +
                "retryStatus TEXT NOT NULL, " +
                "lastAttemptAt INTEGER, " +
                "attemptIdentity TEXT" +
                ")"
        )
        db.execSQL(
            "INSERT INTO scheduler_retry_state (occurrenceKey, eventId, attemptCount, approvedMaxAttempts, " +
                "retryStatus, lastAttemptAt, attemptIdentity) VALUES ('legacy-occ', 'legacy-event', 2, 5, 'FAILED', 444, 'attempt-1')"
        )
        db.close()

        val migrated = helper.runMigrationsAndValidate(
            dbName,
            23,
            true,
            AppDatabase.MIGRATION_22_23
        )
        assertMatchesExportedV23(migrated)
        migrated.query(
            "SELECT eventId, attemptCount, schemaVersion, idempotencyKey FROM scheduler_journal WHERE rowId = 1"
        ).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("legacy-event", c.getString(0))
            assertEquals(2, c.getInt(1))
            assertEquals(1, c.getInt(2))
            assertEquals("legacy-key", c.getString(3))
        }
        migrated.query("SELECT publicationUncertain FROM scheduler_dedupe_keys WHERE deliveryKey = 'legacy-delivery'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
        migrated.query("SELECT attemptIdentity FROM scheduler_retry_state WHERE occurrenceKey = 'legacy-occ'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("attempt-1", c.getString(0))
        }
        migrated.close()

        val reopened = openWithRoom(dbName)
        val raw = reopened.openHelper.writableDatabase
        assertMatchesExportedV23(raw)
        raw.query("SELECT count(*) FROM scheduler_journal").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
        reopened.close()
    }

    @Test
    fun productionGetDatabaseMigratesV18ToV23AndReopens() {
        val db = helper.createDatabase(AppDatabase.DATABASE_NAME, 18)
        seedAllTables(db, 18)
        val retained = retainedTables(18)
        val before = retained.associateWith { snapshotTable(db, it) }
        db.close()

        val production = AppDatabase.getDatabase(context)
        val raw = production.openHelper.writableDatabase
        assertEquals(23, raw.version)
        assertMatchesExportedV23(raw)
        assertDataPreserved(before, retained.associateWith { snapshotTable(raw, it) })
        production.close()

        val reopened = openWithRoom(AppDatabase.DATABASE_NAME)
        val reopenedRaw = reopened.openHelper.writableDatabase
        assertEquals(23, reopenedRaw.version)
        assertMatchesExportedV23(reopenedRaw)
        assertDataPreserved(before, retained.associateWith { snapshotTable(reopenedRaw, it) })
        assertUpdateDeleteTriggersBlock(reopenedRaw)
        reopened.close()
    }

    @Test
    fun preV18DatabaseFailsClosedWithoutModifyingOriginalFile() {
        for (version in listOf(1, 17)) {
            AppDatabase.resetForTesting(context)
            createSyntheticLegacyDatabase(AppDatabase.DATABASE_NAME, version)
            val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
            assertTrue("legacy db file should exist", dbFile.exists())
            val beforeBytes = dbFile.readBytes()

            var thrown: Throwable? = null
            try {
                AppDatabase.getDatabase(context)
            } catch (e: Throwable) {
                thrown = e
            }

            assertNotNull("v$version should be rejected", thrown)
            assertTrue(
                "Expected UnsupportedDatabaseVersionException but was ${thrown!!::class.java.name}: ${thrown.message}",
                thrown is UnsupportedDatabaseVersionException
            )
            val unsupported = thrown as UnsupportedDatabaseVersionException
            assertEquals(version, unsupported.databaseVersion)
            assertTrue(unsupported.message!!.contains("v18"))
            assertTrue("database file must still exist", dbFile.exists())
            assertArrayEquals(
                "database file must be byte-for-byte unchanged for v$version",
                beforeBytes,
                dbFile.readBytes()
            )

            val raw = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            try {
                raw.rawQuery("PRAGMA user_version", null).use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals(version, c.getInt(0))
                }
                raw.rawQuery("SELECT note FROM legacy_data WHERE id = 1", null).use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals("must-survive", c.getString(0))
                }
                raw.rawQuery("SELECT count(*) FROM sqlite_master WHERE type='table' AND name='bookmarks'", null).use { c ->
                    assertTrue(c.moveToFirst())
                    assertEquals("no Room schema should be created on rejected legacy DB", 0, c.getInt(0))
                }
            } finally {
                raw.close()
            }
        }
    }

    private fun exerciseMigrationFrom(startVersion: Int, dbName: String) {
        val db = helper.createDatabase(dbName, startVersion)
        seedAllTables(db, startVersion)
        val retained = retainedTables(startVersion)
        val before = retained.associateWith { snapshotTable(db, it) }
        db.close()

        val migrated = runTo23(dbName, startVersion)
        assertMatchesExportedV23(migrated)
        for (obsolete in OBSOLETE_TABLES) {
            assertFalse("obsolete table $obsolete must be removed", tableExists(migrated, obsolete))
        }
        assertDataPreserved(before, retained.associateWith { snapshotTable(migrated, it) })
        val existingAtStart = tableNamesForVersion(startVersion)
        val introduced = tableNamesForVersion(23) - existingAtStart
        for (table in introduced) {
            assertTrue("new table $table should have no fabricated rows", snapshotTable(migrated, table).isEmpty())
        }
        migrated.close()

        val reopened = openWithRoom(dbName)
        val raw = reopened.openHelper.writableDatabase
        assertEquals(23, raw.version)
        assertMatchesExportedV23(raw)
        assertDataPreserved(before, retained.associateWith { snapshotTable(raw, it) })
        assertUpdateDeleteTriggersBlock(raw)
        reopened.close()
    }

    private fun runTo23(dbName: String, startVersion: Int): SupportSQLiteDatabase = when (startVersion) {
        18 -> helper.runMigrationsAndValidate(
            dbName, 23, true,
            AppDatabase.MIGRATION_18_19,
            AppDatabase.MIGRATION_19_20,
            AppDatabase.MIGRATION_20_21,
            AppDatabase.MIGRATION_21_22,
            AppDatabase.MIGRATION_22_23
        )
        19 -> helper.runMigrationsAndValidate(
            dbName, 23, true,
            AppDatabase.MIGRATION_19_20,
            AppDatabase.MIGRATION_20_21,
            AppDatabase.MIGRATION_21_22,
            AppDatabase.MIGRATION_22_23
        )
        20 -> helper.runMigrationsAndValidate(
            dbName, 23, true,
            AppDatabase.MIGRATION_20_21,
            AppDatabase.MIGRATION_21_22,
            AppDatabase.MIGRATION_22_23
        )
        21 -> helper.runMigrationsAndValidate(
            dbName, 23, true,
            AppDatabase.MIGRATION_21_22,
            AppDatabase.MIGRATION_22_23
        )
        22 -> helper.runMigrationsAndValidate(dbName, 23, true, AppDatabase.MIGRATION_22_23)
        else -> error("Unsupported start version $startVersion")
    }

    private fun openWithRoom(dbName: String): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(
                AppDatabase.MIGRATION_18_19,
                AppDatabase.MIGRATION_19_20,
                AppDatabase.MIGRATION_20_21,
                AppDatabase.MIGRATION_21_22,
                AppDatabase.MIGRATION_22_23
            )
            .fallbackToDestructiveMigrationOnDowngrade()
            .build()

    private fun createSyntheticLegacyDatabase(name: String, version: Int) {
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE legacy_data (id INTEGER PRIMARY KEY, note TEXT NOT NULL)")
                        db.execSQL("INSERT INTO legacy_data (id, note) VALUES (1, 'must-survive')")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.writableDatabase
        helper.close()
    }

    private fun seedAllTables(db: SupportSQLiteDatabase, version: Int) {
        val entities = loadSchema(version).getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val table = entity.getString("tableName")
            if (table == "mosques_fts") continue
            val primaryKeyColumns = mutableSetOf<String>()
            entity.optJSONObject("primaryKey")?.optJSONArray("columnNames")?.let { names ->
                for (k in 0 until names.length()) primaryKeyColumns.add(names.getString(k))
            }
            val fields = entity.getJSONArray("fields")
            val columns = mutableListOf<String>()
            val values = mutableListOf<String>()
            for (j in 0 until fields.length()) {
                val field = fields.getJSONObject(j)
                val notNull = field.optBoolean("notNull", false)
                val columnName = field.getString("columnName")
                if (!notNull && columnName !in primaryKeyColumns) continue
                val column = field.getString("columnName")
                val affinity = field.getString("affinity")
                columns.add("`$column`")
                values.add(
                    when (affinity) {
                        "INTEGER" -> "1"
                        "REAL" -> "1.5"
                        "BLOB" -> "X'0102'"
                        else -> "'seed_${table}_$column'"
                    }
                )
            }
            db.execSQL("INSERT INTO `$table` (${columns.joinToString(",")}) VALUES (${values.joinToString(",")})")
        }
    }

    private fun snapshotTable(db: SupportSQLiteDatabase, table: String): List<Map<String, String?>> {
        val rows = mutableListOf<Map<String, String?>>()
        db.query("SELECT * FROM `$table`").use { cursor ->
            while (cursor.moveToNext()) {
                val row = linkedMapOf<String, String?>()
                for (i in 0 until cursor.columnCount) {
                    row[cursor.getColumnName(i)] = if (cursor.isNull(i)) null else cursor.getString(i)
                }
                rows.add(row)
            }
        }
        return rows
    }

    private fun sortRowsBySharedColumns(
        rows: List<Map<String, String?>>,
        sharedColumns: List<String>
    ): List<Map<String, String?>> =
        rows.sortedBy { row -> sharedColumns.joinToString("\u0001") { row[it] ?: "\u0000" } }

    private fun assertDataPreserved(
        before: Map<String, List<Map<String, String?>>>,
        after: Map<String, List<Map<String, String?>>>
    ) {
        for ((table, beforeRows) in before) {
            val afterRows = after[table] ?: error("Missing table after migration: $table")
            assertEquals("row count changed for $table", beforeRows.size, afterRows.size)
            if (beforeRows.isEmpty()) continue
            val sharedColumns = beforeRows.first().keys.toList()
            val sortedBefore = sortRowsBySharedColumns(beforeRows, sharedColumns)
            val sortedAfter = sortRowsBySharedColumns(afterRows, sharedColumns)
            for (i in sortedBefore.indices) {
                val beforeRow = sortedBefore[i]
                val afterRow = sortedAfter[i]
                for ((column, value) in beforeRow) {
                    assertTrue("Column $column missing from $table after migration", afterRow.containsKey(column))
                    assertEquals("Value changed for $table.$column", value, afterRow[column])
                }
                for (column in afterRow.keys - beforeRow.keys) {
                    assertNull(
                        "New column $table.$column should be null for pre-existing rows",
                        afterRow[column]
                    )
                }
            }
        }
    }

    private fun assertMatchesExportedV23(db: SupportSQLiteDatabase) {
        val schema = loadSchema(23)
        val entities = schema.getJSONArray("entities")
        val expectedTables = mutableSetOf<String>()
        val entityByTable = linkedMapOf<String, JSONObject>()
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val table = entity.getString("tableName")
            expectedTables.add(table)
            entityByTable[table] = entity
        }

        val actualTables = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='table'").use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                if (name == "room_master_table" || name == "android_metadata" || name == "sqlite_sequence") continue
                if (name.startsWith("mosques_fts_")) continue
                actualTables.add(name)
            }
        }
        assertEquals("table set after migration", expectedTables, actualTables)

        for ((table, entity) in entityByTable) {
            assertTableColumns(db, table, entity)
            assertTableIndices(db, table, entity)
            assertTableForeignKeys(db, table, entity)
        }

        val triggers = mutableSetOf<String>()
        db.query("SELECT name FROM sqlite_master WHERE type='trigger'").use { cursor ->
            while (cursor.moveToNext()) {
                val name = cursor.getString(0)
                if (!name.startsWith("room_fts_content_sync_")) triggers.add(name)
            }
        }
        assertEquals(
            "append-only trigger set",
            setOf("prevent_verification_history_update", "prevent_verification_history_delete"),
            triggers
        )

        db.query("PRAGMA foreign_key_check").use { cursor ->
            assertFalse("foreign_key_check must report no violations", cursor.moveToFirst())
        }
    }

    private fun assertTableColumns(db: SupportSQLiteDatabase, table: String, entity: JSONObject) {
        val createSql = entity.getString("createSql")
        val isVirtual = createSql.contains("CREATE VIRTUAL TABLE")

        val expected = linkedMapOf<String, ColumnSpec>()
        val primaryKeyColumns = mutableListOf<String>()
        val primaryKey = entity.optJSONObject("primaryKey")
        if (primaryKey != null) {
            val names = primaryKey.getJSONArray("columnNames")
            for (i in 0 until names.length()) primaryKeyColumns.add(names.getString(i))
        }
        val fields = entity.getJSONArray("fields")
        for (i in 0 until fields.length()) {
            val field = fields.getJSONObject(i)
            val columnName = field.getString("columnName")
            val defaultValue = if (field.has("defaultValue") && !field.isNull("defaultValue")) {
                field.getString("defaultValue")
            } else {
                null
            }
            expected[columnName] = ColumnSpec(
                type = field.getString("affinity"),
                notNull = field.optBoolean("notNull", false),
                primaryKeyPosition = primaryKeyColumns.indexOf(columnName).let { if (it >= 0) it + 1 else 0 },
                defaultValue = defaultValue
            )
        }

        if (isVirtual) {
            // PRAGMA table_info cannot report declared FTS4 column types/constraints. Verify the
            // stored virtual-table DDL and column names instead.
            db.query("SELECT sql FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { cursor ->
                assertTrue("virtual table $table should exist", cursor.moveToFirst())
                assertEquals(
                    "virtual table DDL for $table",
                    createSql.replace("\${TABLE_NAME}", table).replace("IF NOT EXISTS ", ""),
                    cursor.getString(0)
                )
            }
            val actualNames = mutableListOf<String>()
            db.query("PRAGMA table_info(`$table`)").use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow("name")
                while (cursor.moveToNext()) actualNames.add(cursor.getString(nameIndex))
            }
            assertEquals("columns for $table", expected.keys.toList(), actualNames)
            return
        }

        val actual = linkedMapOf<String, ColumnSpec>()
        db.query("PRAGMA table_info(`$table`)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            val typeIndex = cursor.getColumnIndexOrThrow("type")
            val notNullIndex = cursor.getColumnIndexOrThrow("notnull")
            val defaultIndex = cursor.getColumnIndexOrThrow("dflt_value")
            val pkIndex = cursor.getColumnIndexOrThrow("pk")
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex)
                actual[name] = ColumnSpec(
                    type = cursor.getString(typeIndex),
                    notNull = cursor.getInt(notNullIndex) != 0,
                    primaryKeyPosition = cursor.getInt(pkIndex),
                    defaultValue = if (cursor.isNull(defaultIndex)) null else cursor.getString(defaultIndex)
                )
            }
        }
        assertEquals("columns for $table", expected, actual)
    }

    private fun assertTableIndices(db: SupportSQLiteDatabase, table: String, entity: JSONObject) {
        val expected = mutableMapOf<String, IndexSpec>()
        val indices = entity.optJSONArray("indices") ?: JSONArray()
        for (i in 0 until indices.length()) {
            val index = indices.getJSONObject(i)
            val columns = mutableListOf<String>()
            val columnArray = index.getJSONArray("columnNames")
            for (j in 0 until columnArray.length()) columns.add(columnArray.getString(j))
            expected[index.getString("name")] = IndexSpec(index.getBoolean("unique"), columns)
        }

        val actual = mutableMapOf<String, IndexSpec>()
        db.query("PRAGMA index_list(`$table`)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            val uniqueIndex = cursor.getColumnIndexOrThrow("unique")
            while (cursor.moveToNext()) {
                val name = cursor.getString(nameIndex)
                if (name.startsWith("sqlite_autoindex_")) continue
                val columns = mutableListOf<String>()
                db.query("PRAGMA index_info(`$name`)").use { indexCursor ->
                    val seqIndex = indexCursor.getColumnIndexOrThrow("seqno")
                    val columnNameIndex = indexCursor.getColumnIndexOrThrow("name")
                    val ordered = mutableListOf<Pair<Int, String>>()
                    while (indexCursor.moveToNext()) {
                        ordered.add(indexCursor.getInt(seqIndex) to indexCursor.getString(columnNameIndex))
                    }
                    ordered.sortBy { it.first }
                    columns.addAll(ordered.map { it.second })
                }
                actual[name] = IndexSpec(cursor.getInt(uniqueIndex) != 0, columns)
            }
        }
        assertEquals("indices for $table", expected, actual)
    }

    private fun assertTableForeignKeys(db: SupportSQLiteDatabase, table: String, entity: JSONObject) {
        val expected = mutableListOf<String>()
        val foreignKeys = entity.optJSONArray("foreignKeys") ?: JSONArray()
        for (i in 0 until foreignKeys.length()) {
            val fk = foreignKeys.getJSONObject(i)
            val columns = fk.getJSONArray("columns")
            val referencedColumns = fk.getJSONArray("referencedColumns")
            for (j in 0 until columns.length()) {
                expected.add(
                    listOf(
                        columns.getString(j),
                        fk.getString("referencedTable"),
                        referencedColumns.getString(j),
                        fk.getString("onUpdate"),
                        fk.getString("onDelete")
                    ).joinToString("|")
                )
            }
        }

        val actual = mutableListOf<String>()
        db.query("PRAGMA foreign_key_list(`$table`)").use { cursor ->
            val tableIndex = cursor.getColumnIndexOrThrow("table")
            val fromIndex = cursor.getColumnIndexOrThrow("from")
            val toIndex = cursor.getColumnIndexOrThrow("to")
            val onUpdateIndex = cursor.getColumnIndexOrThrow("on_update")
            val onDeleteIndex = cursor.getColumnIndexOrThrow("on_delete")
            while (cursor.moveToNext()) {
                actual.add(
                    listOf(
                        cursor.getString(fromIndex),
                        cursor.getString(tableIndex),
                        cursor.getString(toIndex),
                        cursor.getString(onUpdateIndex),
                        cursor.getString(onDeleteIndex)
                    ).joinToString("|")
                )
            }
        }
        assertEquals("foreign keys for $table", expected.sorted(), actual.sorted())
    }

    private fun assertUpdateDeleteTriggersBlock(db: SupportSQLiteDatabase) {
        db.execSQL(
            "INSERT INTO verification_history (eventId, contentId, contentType, contentRevision, " +
                "contentHash, fromStatus, toStatus, timestamp, reviewerRole, transitionId, isHumanGenerated) " +
                "VALUES ('e2e-trigger-event', 'content', 'hadith', 1, 'hash', 'A', 'B', 1, 'owner', 'T', 1)"
        )
        try {
            db.execSQL("UPDATE verification_history SET toStatus = 'C' WHERE eventId = 'e2e-trigger-event'")
            fail("UPDATE on verification_history should be blocked by append-only trigger")
        } catch (e: Exception) {
            assertTrue(e.message?.contains("UPDATE not allowed") == true)
        }
        try {
            db.execSQL("DELETE FROM verification_history WHERE eventId = 'e2e-trigger-event'")
            fail("DELETE on verification_history should be blocked by append-only trigger")
        } catch (e: Exception) {
            assertTrue(e.message?.contains("DELETE not allowed") == true)
        }
    }

    private fun loadSchema(version: Int): JSONObject {
        val stream = javaClass.getResourceAsStream("/databases/$version.json")
            ?: error("Missing test schema resource /databases/$version.json")
        val json = stream.use { it.reader().readText() }
        return JSONObject(json).getJSONObject("database")
    }

    private fun tableNamesForVersion(version: Int): Set<String> {
        val entities = loadSchema(version).getJSONArray("entities")
        val names = mutableSetOf<String>()
        for (i in 0 until entities.length()) {
            names.add(entities.getJSONObject(i).getString("tableName"))
        }
        return names
    }

    private fun retainedTables(startVersion: Int): List<String> =
        tableNamesForVersion(startVersion).filter { it !in OBSOLETE_TABLES }.sorted()

    private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean {
        db.query("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    private data class ColumnSpec(
        val type: String,
        val notNull: Boolean,
        val primaryKeyPosition: Int,
        val defaultValue: String?
    )

    private data class IndexSpec(
        val unique: Boolean,
        val columns: List<String>
    )

    companion object {
        private val OBSOLETE_TABLES = setOf(
            "dhikr_challenge_local",
            "dhikr_participant_local",
            "dhikr_daily_progress_local",
            "community_leaderboard_cache",
            "community_milestones_cache"
        )
    }
}
