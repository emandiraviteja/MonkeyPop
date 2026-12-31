package com.ravlal.monkeypop.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import com.ravlal.monkeypop.data.security.SecureKeyStoreManager

@Database(
    entities = [UserProfileEntity::class, LevelProgress::class, EconomyTransaction::class, OfflineAnalytics::class, ActiveGameCheckpoint::class],
    version = UserProfileEntity.CURRENT_SCHEMA_VERSION,
    exportSchema = false
)
abstract class MonkeyPopDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun levelProgressDao(): LevelProgressDao
    abstract fun economyTransactionDao(): EconomyTransactionDao
    abstract fun offlineAnalyticsDao(): OfflineAnalyticsDao
    abstract fun activeGameCheckpointDao(): ActiveGameCheckpointDao

    companion object {
        const val DB_NAME = "monkeypop_secure.db"

        @Volatile
        private var instance: MonkeyPopDatabase? = null

        fun getInstance(context: Context): MonkeyPopDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildDatabase(context.applicationContext).also { instance = it }
            }
        }

        /** Reset an unreadable encrypted profile database after preserving a fresh key setup. */
        fun resetAfterOpenFailure(context: Context) {
            synchronized(this) {
                instance?.close()
                instance = null
                val appContext = context.applicationContext
                appContext.deleteDatabase(DB_NAME)
                SecureKeyStoreManager.clearDatabasePassphrase(appContext)
            }
        }

        private fun buildDatabase(appContext: Context): MonkeyPopDatabase {
            System.loadLibrary("sqlcipher")
            val passphrase = SecureKeyStoreManager.getOrCreateDatabasePassphrase(appContext)
            val factory = SupportOpenHelperFactory(passphrase)
            return Room.databaseBuilder(
                appContext,
                MonkeyPopDatabase::class.java,
                DB_NAME
            )
                .openHelperFactory(factory)
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                .fallbackToDestructiveMigrationFrom(true, 1)
                .build()
        }

        internal val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS economy_transactions (" +
                        "transactionId TEXT NOT NULL, operation TEXT NOT NULL, item TEXT NOT NULL, " +
                        "coinsDelta INTEGER NOT NULL, itemDelta INTEGER NOT NULL, coinsAfter INTEGER NOT NULL, " +
                        "itemAfter INTEGER NOT NULL, createdAt INTEGER NOT NULL, PRIMARY KEY(transactionId))"
                )
            }
        }

        internal val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE economy_transactions ADD COLUMN status TEXT NOT NULL DEFAULT 'COMMITTED'"
                )
            }
        }

        internal val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN hapticsEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        internal val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS offline_analytics (" +
                        "id INTEGER NOT NULL, attemptsStarted INTEGER NOT NULL DEFAULT 0, " +
                        "attemptsFinished INTEGER NOT NULL DEFAULT 0, wins INTEGER NOT NULL DEFAULT 0, " +
                        "losses INTEGER NOT NULL DEFAULT 0, shots INTEGER NOT NULL DEFAULT 0, " +
                        "successfulShots INTEGER NOT NULL DEFAULT 0, bubblesPopped INTEGER NOT NULL DEFAULT 0, " +
                        "PRIMARY KEY(id))"
                )
            }
        }

        internal val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS active_game_checkpoint (" +
                        "id INTEGER NOT NULL, formatVersion INTEGER NOT NULL, level INTEGER NOT NULL, " +
                        "payload TEXT NOT NULL, savedAtMillis INTEGER NOT NULL, PRIMARY KEY(id))"
                )
            }
        }

        internal val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN dailyCycle INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN dailyStartDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN dailyClaimedMask INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN dailyRecoveriesUsed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN dailyLastSeenDay INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN reducedMotionEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN colorAssistEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN wheelAdSpinsUsed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN wheelAdSpinsDay INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN missionActiveDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN missionLastSeenDay INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN missionProgressJson TEXT NOT NULL DEFAULT '{}'")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN missionClaimedMask INTEGER NOT NULL DEFAULT 0")
            }
        }

        internal val MIGRATION_11_12 = object : androidx.room.migration.Migration(11, 12) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN weeklyStarWeekKey INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN weeklyStarsEarned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN weeklyChestClaimed INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN weeklyStarLastSeenWeek INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
