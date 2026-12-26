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
        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS scheduler_journal (" +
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
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_scheduler_journal_idempotencyKey ON scheduler_journal(idempotencyKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_scheduler_journal_occurrenceKey ON scheduler_journal(occurrenceKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_scheduler_journal_eventId ON scheduler_journal(eventId)")

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS scheduler_dedupe_keys (" +
                        "deliveryKey TEXT NOT NULL PRIMARY KEY, " +
                        "deliveredAt INTEGER NOT NULL, " +
                        "publicationUncertain INTEGER NOT NULL DEFAULT 0" +
                        ")"
                )

                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS scheduler_retry_state (" +
                        "occurrenceKey TEXT NOT NULL PRIMARY KEY, " +
                        "eventId TEXT NOT NULL, " +
                        "attemptCount INTEGER NOT NULL DEFAULT 0, " +
                        "approvedMaxAttempts INTEGER, " +
                        "retryStatus TEXT NOT NULL, " +
                        "lastAttemptAt INTEGER, " +
                        "attemptIdentity TEXT" +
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
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_verification_history_idempotencyKey ON verification_history(idempotencyKey)")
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
                context.deleteDatabase("takvimi_app_database")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "takvimi_app_database"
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
