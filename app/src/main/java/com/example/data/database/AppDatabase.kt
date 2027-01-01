package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookmarkEntity::class,
        FavoriteEntity::class,
        DhikrSessionEntity::class,
        CustomDhikrEntity::class,
        ReadingSessionEntity::class,
        ReadingStatsEntity::class,
        NotificationHistoryEntity::class,
        DhikrHistoryEntity::class,
        DhikrStatisticsEntity::class,
        QuranNoteEntity::class,
        QuranHighlightEntity::class,
        QuranStudyProgressEntity::class,
        WordProgressEntity::class,
        WordFavoriteEntity::class,
        RootFavoriteEntity::class,
        WordLearningStatsEntity::class,
        QuizResultEntity::class,
        HifdhVerseEntity::class,
        QuranReflectionEntity::class,
        QuranCollectionEntity::class,
        CollectionItemEntity::class,
        QuranStudyPlanEntity::class,
        QuranAnalyticsLogEntity::class,
        PrayerProgressEntity::class,
        AppStatisticsEntity::class,
        IslamicEventEntity::class,
        MosqueEntity::class,
        MosqueFtsEntity::class,
        FavoritePlaceEntity::class,
        CachedPlaceEntity::class,
        RecentSearchEntity::class,
        FastingLogEntity::class,
        TriviaStatsEntity::class,
        AchievementEntity::class,

        VerificationHistoryEntity::class,
        VerificationStateEntity::class,

        SchedulerJournalEntry::class,
        SchedulerDedupeKeyEntry::class,
        SchedulerRetryStateEntry::class
    ],
    version = 23,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun placeDao(): PlaceDao
    abstract fun schedulerJournalDao(): SchedulerJournalDao
    abstract fun verificationHistoryDao(): VerificationHistoryDao
    abstract fun verificationStateDao(): VerificationStateDao

    companion object {
        const val DATABASE_NAME = "takvimi_app_database"

        /** Earliest schema version with an exported Room schema and explicit migration path. */
        const val MIN_MIGRATABLE_SCHEMA_VERSION = 18

        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Must match exported schemas 19-23 exactly (including no SQL column defaults and
                // only the unique idempotencyKey index); Room validates TableInfo after migration.
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `scheduler_journal` (" +
                        "`rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`eventId` TEXT NOT NULL, " +
                        "`occurrenceKey` TEXT NOT NULL, " +
                        "`registrationState` TEXT NOT NULL, " +
                        "`deliveryOutcome` TEXT NOT NULL, " +
                        "`deliveryEligibility` TEXT NOT NULL, " +
                        "`fireObservation` TEXT NOT NULL, " +
                        "`retryStatus` TEXT NOT NULL, " +
                        "`attemptCount` INTEGER NOT NULL, " +
                        "`approvedMaxAttempts` INTEGER, " +
                        "`idempotencyKey` TEXT NOT NULL, " +
                        "`schemaVersion` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL" +
                        ")"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scheduler_journal_idempotencyKey` ON `scheduler_journal` (`idempotencyKey`)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `scheduler_dedupe_keys` (" +
                        "`deliveryKey` TEXT NOT NULL, " +
                        "`deliveredAt` INTEGER NOT NULL, " +
                        "`publicationUncertain` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`deliveryKey`)" +
                        ")"
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `scheduler_retry_state` (" +
                        "`occurrenceKey` TEXT NOT NULL, " +
                        "`eventId` TEXT NOT NULL, " +
                        "`attemptCount` INTEGER NOT NULL, " +
                        "`approvedMaxAttempts` INTEGER, " +
                        "`retryStatus` TEXT NOT NULL, " +
                        "`lastAttemptAt` INTEGER, " +
                        "`attemptIdentity` TEXT, " +
                        "PRIMARY KEY(`occurrenceKey`)" +
                        ")"
                )
            }
        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS dhikr_daily_progress_local")
                db.execSQL("DROP TABLE IF EXISTS dhikr_participant_local")
                db.execSQL("DROP TABLE IF EXISTS dhikr_challenge_local")
                db.execSQL("DROP TABLE IF EXISTS community_leaderboard_cache")
                db.execSQL("DROP TABLE IF EXISTS community_milestones_cache")
            }
        }

        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS verification_history (" +
                        "eventId TEXT NOT NULL PRIMARY KEY, " +
                        "contentId TEXT NOT NULL, " +
                        "contentType TEXT NOT NULL, " +
                        "contentRevision INTEGER NOT NULL, " +
                        "contentHash TEXT NOT NULL, " +
                        "fromStatus TEXT NOT NULL, " +
                        "toStatus TEXT NOT NULL, " +
                        "timestamp INTEGER NOT NULL, " +
                        "reviewerRole TEXT NOT NULL, " +
                        "verificationScope TEXT, " +
                        "evidenceRefs TEXT, " +
                        "reason TEXT, " +
                        "transitionId TEXT NOT NULL, " +
                        "isHumanGenerated INTEGER NOT NULL, " +
                        "supersedesEventId TEXT" +
                        ")"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_history_contentId ON verification_history(contentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_history_contentType ON verification_history(contentType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_history_timestamp ON verification_history(timestamp)")

                // Append-only triggers: prevent UPDATE and DELETE on verification_history
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS prevent_verification_history_update " +
                        "BEFORE UPDATE ON verification_history " +
                        "BEGIN " +
                        "SELECT RAISE(ABORT, 'UPDATE not allowed on verification_history'); " +
                        "END;"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS prevent_verification_history_delete " +
                        "BEFORE DELETE ON verification_history " +
                        "BEGIN " +
                        "SELECT RAISE(ABORT, 'DELETE not allowed on verification_history'); " +
                        "END;"
                )
            }
        }

        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS verification_state (" +
                        "contentKey TEXT NOT NULL PRIMARY KEY, " +
                        "contentType TEXT NOT NULL, " +
                        "contentId TEXT NOT NULL, " +
                        "contentRevision INTEGER NOT NULL, " +
                        "contentHash TEXT NOT NULL, " +
                        "verificationStatus TEXT NOT NULL, " +
                        "verificationScope TEXT, " +
                        "authenticityTechnicalOrigin TEXT, " +
                        "latestEventId TEXT, " +
                        "lastStateChangeTimestamp INTEGER NOT NULL, " +
                        "reviewerRole TEXT" +
                        ")"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_state_contentType ON verification_state(contentType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_state_verificationStatus ON verification_state(verificationStatus)")
            }
        }

        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE verification_history ADD COLUMN idempotencyKey TEXT")
                // Recreate verification indices defensively. Older exported v21/v22 schemas did
                // not list these indices, and we must support both migrated and fresh-installed
                // v21/v22 databases.
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_history_contentId ON verification_history(contentId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_history_contentType ON verification_history(contentType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_history_timestamp ON verification_history(timestamp)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_verification_history_idempotencyKey ON verification_history(idempotencyKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_state_contentType ON verification_state(contentType)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_verification_state_verificationStatus ON verification_state(verificationStatus)")
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS prevent_verification_history_update " +
                        "BEFORE UPDATE ON verification_history " +
                        "BEGIN " +
                        "SELECT RAISE(ABORT, 'UPDATE not allowed on verification_history'); " +
                        "END;"
                )
                db.execSQL(
                    "CREATE TRIGGER IF NOT EXISTS prevent_verification_history_delete " +
                        "BEFORE DELETE ON verification_history " +
                        "BEGIN " +
                        "SELECT RAISE(ABORT, 'DELETE not allowed on verification_history'); " +
                        "END;"
                )

                // Repair scheduler tables created by the legacy MIGRATION_18_19 SQL (which had
                // SQL DEFAULT clauses and two extra indices absent from Room's exported schema).
                // Such databases fail Room TableInfo validation at v23; rebuild only when drift
                // is detected so clean v22 databases are untouched.
                normalizeLegacySchedulerSchema(db)
            }
        }

        private fun tableExists(db: SupportSQLiteDatabase, table: String): Boolean {
            db.query("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?", arrayOf(table)).use { cursor ->
                return cursor.moveToFirst()
            }
        }

        private fun columnHasDefault(db: SupportSQLiteDatabase, table: String, column: String): Boolean {
            db.query("PRAGMA table_info(`$table`)").use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow("name")
                val defaultIndex = cursor.getColumnIndexOrThrow("dflt_value")
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIndex) == column) {
                        return !cursor.isNull(defaultIndex)
                    }
                }
            }
            return false
        }

        private fun indexExists(db: SupportSQLiteDatabase, indexName: String): Boolean {
            db.query("SELECT 1 FROM sqlite_master WHERE type='index' AND name=?", arrayOf(indexName)).use { cursor ->
                return cursor.moveToFirst()
            }
        }

        private fun normalizeLegacySchedulerSchema(db: SupportSQLiteDatabase) {
            if (!tableExists(db, "scheduler_journal")) return

            val journalDrifted =
                columnHasDefault(db, "scheduler_journal", "attemptCount") ||
                    columnHasDefault(db, "scheduler_journal", "schemaVersion") ||
                    indexExists(db, "index_scheduler_journal_occurrenceKey") ||
                    indexExists(db, "index_scheduler_journal_eventId")

            if (journalDrifted) {
                db.execSQL(
                    "CREATE TABLE `scheduler_journal_new` (" +
                        "`rowId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`eventId` TEXT NOT NULL, " +
                        "`occurrenceKey` TEXT NOT NULL, " +
                        "`registrationState` TEXT NOT NULL, " +
                        "`deliveryOutcome` TEXT NOT NULL, " +
                        "`deliveryEligibility` TEXT NOT NULL, " +
                        "`fireObservation` TEXT NOT NULL, " +
                        "`retryStatus` TEXT NOT NULL, " +
                        "`attemptCount` INTEGER NOT NULL, " +
                        "`approvedMaxAttempts` INTEGER, " +
                        "`idempotencyKey` TEXT NOT NULL, " +
                        "`schemaVersion` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL" +
                        ")"
                )
                db.execSQL(
                    "INSERT INTO `scheduler_journal_new` (" +
                        "`rowId`, `eventId`, `occurrenceKey`, `registrationState`, `deliveryOutcome`, " +
                        "`deliveryEligibility`, `fireObservation`, `retryStatus`, `attemptCount`, " +
                        "`approvedMaxAttempts`, `idempotencyKey`, `schemaVersion`, `createdAt`, `updatedAt`) " +
                        "SELECT `rowId`, `eventId`, `occurrenceKey`, `registrationState`, `deliveryOutcome`, " +
                        "`deliveryEligibility`, `fireObservation`, `retryStatus`, `attemptCount`, " +
                        "`approvedMaxAttempts`, `idempotencyKey`, `schemaVersion`, `createdAt`, `updatedAt` " +
                        "FROM `scheduler_journal`"
                )
                db.execSQL("DROP TABLE `scheduler_journal`")
                db.execSQL("ALTER TABLE `scheduler_journal_new` RENAME TO `scheduler_journal`")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_scheduler_journal_idempotencyKey` ON `scheduler_journal` (`idempotencyKey`)")
            }

            if (tableExists(db, "scheduler_dedupe_keys") &&
                columnHasDefault(db, "scheduler_dedupe_keys", "publicationUncertain")
            ) {
                db.execSQL(
                    "CREATE TABLE `scheduler_dedupe_keys_new` (" +
                        "`deliveryKey` TEXT NOT NULL, " +
                        "`deliveredAt` INTEGER NOT NULL, " +
                        "`publicationUncertain` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`deliveryKey`)" +
                        ")"
                )
                db.execSQL(
                    "INSERT INTO `scheduler_dedupe_keys_new` (`deliveryKey`, `deliveredAt`, `publicationUncertain`) " +
                        "SELECT `deliveryKey`, `deliveredAt`, `publicationUncertain` FROM `scheduler_dedupe_keys`"
                )
                db.execSQL("DROP TABLE `scheduler_dedupe_keys`")
                db.execSQL("ALTER TABLE `scheduler_dedupe_keys_new` RENAME TO `scheduler_dedupe_keys`")
            }

            if (tableExists(db, "scheduler_retry_state") &&
                columnHasDefault(db, "scheduler_retry_state", "attemptCount")
            ) {
                db.execSQL(
                    "CREATE TABLE `scheduler_retry_state_new` (" +
                        "`occurrenceKey` TEXT NOT NULL, " +
                        "`eventId` TEXT NOT NULL, " +
                        "`attemptCount` INTEGER NOT NULL, " +
                        "`approvedMaxAttempts` INTEGER, " +
                        "`retryStatus` TEXT NOT NULL, " +
                        "`lastAttemptAt` INTEGER, " +
                        "`attemptIdentity` TEXT, " +
                        "PRIMARY KEY(`occurrenceKey`)" +
                        ")"
                )
                db.execSQL(
                    "INSERT INTO `scheduler_retry_state_new` (`occurrenceKey`, `eventId`, `attemptCount`, " +
                        "`approvedMaxAttempts`, `retryStatus`, `lastAttemptAt`, `attemptIdentity`) " +
                        "SELECT `occurrenceKey`, `eventId`, `attemptCount`, `approvedMaxAttempts`, " +
                        "`retryStatus`, `lastAttemptAt`, `attemptIdentity` FROM `scheduler_retry_state`"
                )
                db.execSQL("DROP TABLE `scheduler_retry_state`")
                db.execSQL("ALTER TABLE `scheduler_retry_state_new` RENAME TO `scheduler_retry_state`")
            }
        }

        /**
         * Pre-flight check for pre-v18 databases.
         *
         * Schemas v1-v17 were never exported and are not recoverable from repository history.
         * Room cannot derive a safe migration for them. Instead of deleting or overwriting the
         * database (no destructive fallback on upgrade), fail closed with a typed error and
         * leave the original file untouched so the user can restore from a JSON backup or use
         * an older build. Runs before Room is constructed so no migration/onCreate can execute.
         */
        private fun requireSupportedDatabaseVersion(context: Context) {
            val dbFile = context.getDatabasePath(DATABASE_NAME)
            if (!dbFile.exists() || dbFile.length() == 0L) return

            val rawDb = android.database.sqlite.SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                android.database.sqlite.SQLiteDatabase.OPEN_READONLY
            )
            val version = try {
                rawDb.rawQuery("PRAGMA user_version", null).use { cursor ->
                    if (cursor.moveToFirst()) cursor.getInt(0) else 0
                }
            } finally {
                rawDb.close()
            }

            if (version in 1 until MIN_MIGRATABLE_SCHEMA_VERSION) {
                throw UnsupportedDatabaseVersionException(version, dbFile.absolutePath)
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Note on Room Migrations:
         * Prior versions (v1 - v17) did not export schemas (exportSchema was false).
         * To avoid data loss and guessing unproven historical schemas, we enable schema export
         * starting with v18. Future schema bumps (v18+) MUST provide explicit Migration objects.
         * Destructive fallback on standard upgrades is removed to protect user data.
         * fallbackToDestructiveMigrationOnDowngrade is kept to prevent crashes on intentional downgrades.
         */
        /**
         * Test-only: resets the singleton instance and deletes the backing database file.
         * Ensures clean state between tests. NOT for production use.
         */
        @androidx.annotation.VisibleForTesting
        fun resetForTesting(context: Context) {
            synchronized(this) {
                try {
                    INSTANCE?.close()
                } catch (e: Exception) {
                    // Ignore close errors during test cleanup
                }
                INSTANCE = null
                context.deleteDatabase(DATABASE_NAME)
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                requireSupportedDatabaseVersion(context.applicationContext)
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                .addMigrations(MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22, MIGRATION_22_23)
                .fallbackToDestructiveMigrationOnDowngrade()
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // Create append-only triggers for verification_history
                        db.execSQL(
                            "CREATE TRIGGER IF NOT EXISTS prevent_verification_history_update " +
                                "BEFORE UPDATE ON verification_history " +
                                "BEGIN " +
                                "SELECT RAISE(ABORT, 'UPDATE not allowed on verification_history'); " +
                                "END;"
                        )
                        db.execSQL(
                            "CREATE TRIGGER IF NOT EXISTS prevent_verification_history_delete " +
                                "BEFORE DELETE ON verification_history " +
                                "BEGIN " +
                                "SELECT RAISE(ABORT, 'DELETE not allowed on verification_history'); " +
                                "END;"
                        )
                    }
                })
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class UnsupportedDatabaseVersionException(
    val databaseVersion: Int,
    val databasePath: String
) : IllegalStateException(
    "Unsupported pre-v${AppDatabase.MIN_MIGRATABLE_SCHEMA_VERSION} Room database version $databaseVersion at $databasePath. " +
        "Schemas v1-v17 were never exported and cannot be migrated safely. " +
        "Restore from a JSON backup or use a compatible older build; the original database file was not modified."
)
