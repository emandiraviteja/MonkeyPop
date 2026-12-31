package com.ravlal.monkeypop.data.local

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey
import com.ravlal.monkeypop.generated.GeneratedLevelCatalog

/**
 * Single-row encrypted table storing the entire player profile, economy, lives, timers,
 * level stars, high scores, tutorial flags, settings, and anti-cheat integrity hash.
 */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: Int = SINGLETON_ID,

    // Identity & metadata
    val playerName: String = DEFAULT_PLAYER_NAME,
    @ColumnInfo(defaultValue = "0")
    val profileNameSet: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,

    // Economy / balance
    val coins: Int = INITIAL_COINS,
    val colorBalls: Int = STARTING_COLOR_BALLS,
    val fireballs: Int = STARTING_FIREBALLS,
    val bombs: Int = STARTING_BOMBS,

    // Lives & daily wheel timers
    val lives: Int = MAX_LIVES,
    val livesMillisLeft: Long = 0L,
    val livesEndTime: Long = 0L,
    val wheelLastSpinTime: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val wheelAdSpinsUsed: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val wheelAdSpinsDay: Long = 0L,

    // 7-day Daily Login calendar
    @ColumnInfo(defaultValue = "1")
    val dailyCycle: Int = 1,
    @ColumnInfo(defaultValue = "0")
    val dailyStartDay: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val dailyClaimedMask: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val dailyRecoveriesUsed: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val dailyLastSeenDay: Long = 0L,

    // Daily Missions (synced via Play Games Cloud Save alongside Daily Login)
    @ColumnInfo(defaultValue = "0")
    val missionActiveDay: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val missionLastSeenDay: Long = 0L,
    @ColumnInfo(defaultValue = "'{}'")
    val missionProgressJson: String = "{}",
    @ColumnInfo(defaultValue = "0")
    val missionClaimedMask: Int = 0,

    // Weekly Star Chest (synced via Play Games Cloud Save)
    @ColumnInfo(defaultValue = "0")
    val weeklyStarWeekKey: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val weeklyStarsEarned: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val weeklyChestClaimed: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val weeklyStarLastSeenWeek: Long = 0L,

    // Levels & progress (JSON-encoded inside the single user row)
    val currentLevel: Int = STARTING_LEVEL,
    val levelStarsJson: String = "{}",
    val highScoresJson: String = "{}",
    val completedLevels: Int = 0,
    val totalStars: Int = 0,
    val totalScore: Long = 0L,

    // Tutorials (JSON array of level numbers already shown)
    val seenTutorialsJson: String = "[]",

    // Player preferences
    val hintEnabled: Boolean = DEFAULT_HINT_ENABLED,
    val musicEnabled: Boolean = DEFAULT_MUSIC_ENABLED,
    val soundEnabled: Boolean = DEFAULT_SOUND_ENABLED,
    @ColumnInfo(defaultValue = "1")
    val hapticsEnabled: Boolean = DEFAULT_HAPTICS_ENABLED,
    @ColumnInfo(defaultValue = "0")
    val reducedMotionEnabled: Boolean = false,
    @ColumnInfo(defaultValue = "0")
    val colorAssistEnabled: Boolean = false,

    // Anti-cheat HMAC-SHA256 digest signed with Android Keystore key
    val integrityHash: String = ""
) {
    companion object {
        const val SINGLETON_ID = 1
        const val CURRENT_SCHEMA_VERSION = 12
        // Bits 0..4: 5 missions claimed, bit 5: 5/5 bonus chest claimed (either free +15 or ad +10 & random booster).
        const val MISSION_FULL_MASK = 0x3F
        const val DEFAULT_PLAYER_NAME = "Player"
        const val MAX_PLAYER_NAME_LENGTH = 8
        const val INITIAL_COINS = 30
        const val STARTING_LEVEL = 1
        const val TOTAL_LEVELS: Int = GeneratedLevelCatalog.COUNT
        // Bounds validation for legacy cloud progress records written before the JSON-only cap.
        const val MAX_STORED_LEVEL: Int = Int.MAX_VALUE - 10
        const val STARTING_COLOR_BALLS = 1
        const val STARTING_FIREBALLS = 0
        const val STARTING_BOMBS = 0
        const val MAX_LIVES = 5
        const val DEFAULT_HINT_ENABLED = false
        const val DEFAULT_MUSIC_ENABLED = true
        const val DEFAULT_SOUND_ENABLED = true
        const val DEFAULT_HAPTICS_ENABLED = false

        const val LIVES_RECHARGE_INTERVAL_MS = 20L * 60L * 1000L
        const val WHEEL_COOLDOWN_MS = 24L * 60L * 60L * 1000L
        const val WHEEL_MAX_AD_SPINS_PER_DAY = 5
        const val WHEEL_REWARD_SEGMENT_DEGREES = 72
        const val AD_COIN_REWARD = 25
        const val AD_COIN_DAILY_CAP = 5
        const val AD_COIN_PRODUCT_PRICE = 0
        const val WHEEL_COIN_15_REWARD = 15
        const val WHEEL_COIN_25_REWARD = 25
        const val WHEEL_COIN_40_REWARD = 40
        const val WHEEL_SMALL_COIN_REWARD = 50
        const val WHEEL_LARGE_COIN_REWARD = 150

        const val LEVEL_WIN_REWARD = 3
        const val WIN_BONUS_AD_REWARD = 7
        const val LEVEL_MILESTONE_BONUS = 10
        const val EXTRA_MOVES_PRICE = 60
        const val EXTRA_MOVES_COUNT = 5
        const val COLOR_BALL_PRICE = 60
        const val FIREBALL_PRICE = 75
        const val BOMB_PRICE = 90
    }
}
