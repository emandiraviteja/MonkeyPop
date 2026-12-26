package com.ravlal.monkeypop.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import com.ravlal.monkeypop.shop.Item
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import com.ravlal.monkeypop.data.security.SecureKeyStoreManager
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter

/**
 * One-time migrator copying legacy plaintext SQLite (stars.db) and SharedPreferences
 * (prefs_lives, prefs_setting, prefs_tutorial) into the encrypted Room user_profile table,
 * then removing the old plaintext files.
 */
object LegacyDataMigrator {

    private const val LEGACY_DB_NAME = "stars.db"
    private const val PREFS_LIVES = "prefs_lives"
    private const val PREFS_SETTING = "prefs_setting"
    private const val PREFS_TUTORIAL = "prefs_tutorial"

    fun buildInitialProfileAndCleanup(context: Context): UserProfileEntity {
        val appContext = context.applicationContext
        var coins = UserProfileEntity.INITIAL_COINS
        var colorBalls = UserProfileEntity.STARTING_COLOR_BALLS
        var fireballs = UserProfileEntity.STARTING_FIREBALLS
        var bombs = UserProfileEntity.STARTING_BOMBS
        val levelStarsJson = JSONObject()
        var totalStars = 0
        var maxCompletedLevel = 0

        // 1. Migrate legacy stars.db if present
        val legacyDbFile = appContext.getDatabasePath(LEGACY_DB_NAME)
        if (legacyDbFile.exists()) {
            try {
                SQLiteDatabase.openDatabase(
                    legacyDbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY
                ).use { db ->
                    // ITEM_TABLE
                    db.rawQuery("SELECT NAME, NUMBER FROM ITEM_TABLE", null).use { cursor ->
                        while (cursor.moveToNext()) {
                            val name = cursor.getString(0)
                            val num = cursor.getInt(1).coerceAtLeast(0)
                            when (name) {
                                Item.COIN -> coins = num
                                Item.COLOR_BALL -> colorBalls = num
                                Item.FIREBALL -> fireballs = num
                                Item.BOMB -> bombs = num
                            }
                        }
                    }
                    // STAR_TABLE
                    db.rawQuery("SELECT LEVEL, STAR FROM STAR_TABLE", null).use { cursor ->
                        while (cursor.moveToNext()) {
                            val lvl = cursor.getInt(0)
                            val star = cursor.getInt(1).coerceIn(0, 3)
                            levelStarsJson.put(lvl.toString(), star)
                            totalStars += star
                            if (lvl > maxCompletedLevel) maxCompletedLevel = lvl
                        }
                    }
                }
            } catch (error: Exception) {
                com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                    "legacy_db_migration_failed",
                    error
                )
                // Keep safe defaults if legacy DB is missing tables or unreadable.
            }
        }

        // 2. Migrate legacy SharedPreferences
        val livesPrefs = appContext.getSharedPreferences(PREFS_LIVES, Context.MODE_PRIVATE)
        val lives = livesPrefs.getInt("lives", UserProfileEntity.MAX_LIVES)
            .coerceIn(0, UserProfileEntity.MAX_LIVES)
        val livesMillisLeft = livesPrefs.getLong("millis_left", 0L).coerceAtLeast(0L)
        val livesEndTime = livesPrefs.getLong("end_time", 0L).coerceAtLeast(0L)

        val settingPrefs = appContext.getSharedPreferences(PREFS_SETTING, Context.MODE_PRIVATE)
        val hintEnabled = settingPrefs.getBoolean("hint", UserProfileEntity.DEFAULT_HINT_ENABLED)
        val wheelLastSpinTime = settingPrefs.getLong("last_play_time", 0L).coerceAtLeast(0L)

        val tutorialPrefs = appContext.getSharedPreferences(PREFS_TUTORIAL, Context.MODE_PRIVATE)
        val seenTutorials = JSONArray()
        tutorialPrefs.all.forEach { (key, value) ->
            if (key.startsWith("level") && value == false) {
                key.removePrefix("level").toIntOrNull()?.let { seenTutorials.put(it) }
            }
        }

        // 3. Delete old plaintext files so nothing sensitive remains unencrypted
        cleanupLegacyStorage(appContext, legacyDbFile)

        val now = System.currentTimeMillis()
        val profile = UserProfileEntity(
            id = UserProfileEntity.SINGLETON_ID,
            createdAt = now,
            updatedAt = now,
            coins = coins,
            colorBalls = colorBalls,
            fireballs = fireballs,
            bombs = bombs,
            lives = lives,
            livesMillisLeft = livesMillisLeft,
            livesEndTime = livesEndTime,
            wheelLastSpinTime = wheelLastSpinTime,
            currentLevel = (maxCompletedLevel + 1).coerceAtLeast(UserProfileEntity.STARTING_LEVEL),
            levelStarsJson = levelStarsJson.toString(),
            highScoresJson = "{}",
            totalStars = totalStars,
            totalScore = 0L,
            seenTutorialsJson = seenTutorials.toString(),
            hintEnabled = hintEnabled,
            musicEnabled = UserProfileEntity.DEFAULT_MUSIC_ENABLED,
            soundEnabled = UserProfileEntity.DEFAULT_SOUND_ENABLED
        )
        AnalyticsTracker.log(
            Event.DATA_MIGRATION_COMPLETED,
            mapOf(
                Parameter.LEVEL to maxCompletedLevel,
                Parameter.STARS to totalStars,
                Parameter.AMOUNT to coins,
            )
        )
        return profile.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(profile))
    }

    private fun cleanupLegacyStorage(context: Context, legacyDbFile: File) {
        if (legacyDbFile.exists()) {
            context.deleteDatabase(LEGACY_DB_NAME)
        }
        listOf(PREFS_LIVES, PREFS_SETTING, PREFS_TUTORIAL).forEach { name ->
            context.deleteSharedPreferences(name)
        }
    }
}
