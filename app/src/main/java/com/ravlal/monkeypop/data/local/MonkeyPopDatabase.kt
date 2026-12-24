package com.ravlal.monkeypop.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import com.ravlal.monkeypop.data.security.SecureKeyStoreManager

@Database(
    entities = [UserProfileEntity::class, LevelProgress::class],
    version = UserProfileEntity.CURRENT_SCHEMA_VERSION,
    exportSchema = false
)
abstract class MonkeyPopDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun levelProgressDao(): LevelProgressDao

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
                context.applicationContext.deleteDatabase(DB_NAME)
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
                .fallbackToDestructiveMigrationFrom(true, 1)
                .build()
        }
    }
}
