package com.ravlal.monkeypop.data.repository

import android.content.Context
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.game.mission.WeeklyMission
import com.ravlal.monkeypop.game.mission.WeeklyMissionGenerator
import com.ravlal.monkeypop.game.mission.WeeklyMissionKind
import com.ravlal.monkeypop.shop.Item
import java.util.TimeZone

data class WeeklyChestReward(
    val weekKey: Long,
    val coins: Int,
    val boosterItem: String? = null,
    val boosterAmount: Int = 0
)

data class WeeklyStarChestStatus(
    val weekKey: Long,
    val starsEarned: Int,
    val targetStars: Int = WeeklyStarChestPolicy.DEFAULT_STAR_TARGET,
    val claimed: Boolean,
    val millisUntilReset: Long,
    val clockTamperDetected: Boolean = false,
    val mission: WeeklyMission = WeeklyMissionGenerator.forWeek(weekKey)
) {
    val isReady: Boolean
        get() = !claimed && !clockTamperDetected && starsEarned >= targetStars

    val fraction: Float
        get() = (starsEarned.toFloat() / targetStars.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

/**
 * Pure, testable 7-day Weekly Star Chest policy (Monday 00:00 -> Sunday 23:59 local time).
 * - Cycles through 8 rotating weekly missions via [WeeklyMissionGenerator].
 * - Stored in encrypted Room `user_profile` (schema v12, `MIGRATION_11_12`) and synced via Play Games Cloud Save.
 * - Replay-proof tracking: `EARN_STARS` counts only newly earned stars, and `REACH_NEXT_LEVELS` counts only first clears.
 * - Economy-safe reward (either/or, once per week): Free 30 Bananas, OR Watch Ad for 30 Bananas + 1 Color Ball.
 * - Clock-rollback protected: blocks progress and claim if local date moves earlier than [lastSeenWeekKey].
 */
object WeeklyStarChestPolicy {
    const val DEFAULT_STAR_TARGET = 45
    const val FREE_COIN_REWARD = 30
    const val AD_COIN_REWARD = 30
    const val AD_BOOSTER_ITEM = Item.COLOR_BALL

    /** Monday-anchored epoch week index (epoch day 0 = Thursday Jan 1 1970, +3 shifts to Monday). */
    fun weekKeyForEpochDay(epochDay: Long): Long =
        Math.floorDiv(epochDay + 3L, 7L)

    /** Returns the Monday epoch day when [weekKey] ends (start of next week). */
    fun nextWeekStartEpochDay(weekKey: Long): Long =
        (weekKey + 1L) * 7L - 3L

    fun evaluate(
        storedWeekKey: Long,
        storedStars: Int,
        storedClaimed: Boolean,
        lastSeenWeekKey: Long,
        nowMillis: Long,
        currentLevel: Int = 1,
        timeZone: TimeZone = TimeZone.getDefault()
    ): WeeklyStarChestStatus {
        val rawToday = DailyLoginPolicy.localEpochDay(nowMillis, timeZone).coerceAtLeast(1L)
        val rawWeek = weekKeyForEpochDay(rawToday)
        val tampered = lastSeenWeekKey > 0L && rawWeek < lastSeenWeekKey
        val effectiveWeek = maxOf(rawWeek, lastSeenWeekKey)
        val rolled = storedWeekKey > 0L && effectiveWeek > storedWeekKey
        val needsInit = storedWeekKey <= 0L

        val week = if (needsInit || rolled) effectiveWeek else storedWeekKey
        val rawProgress = if (needsInit || rolled) 0 else storedStars.coerceAtLeast(0)
        val mission = WeeklyMissionGenerator.forWeek(
            weekKey = week,
            currentLevel = currentLevel,
            progressAlreadyMade = rawProgress
        )
        val progress = rawProgress.coerceIn(0, mission.target)
        val claimed = if (needsInit || rolled) false else storedClaimed

        val nextStartDay = nextWeekStartEpochDay(week)
        val nextMidnight = DailyLoginPolicy.localMidnightMillis(nextStartDay, timeZone)
        val remaining = (nextMidnight - nowMillis).coerceIn(0L, 8L * DailyLoginPolicy.MILLIS_PER_DAY)

        return WeeklyStarChestStatus(
            weekKey = week,
            starsEarned = progress,
            targetStars = mission.target,
            claimed = claimed,
            millisUntilReset = remaining,
            clockTamperDetected = tampered,
            mission = mission
        )
    }

    /** Computes the replay-proof progress increment for a given weekly mission kind. */
    fun computeDelta(mission: WeeklyMission, delta: MissionLevelDelta): Int = when (mission.kind) {
        WeeklyMissionKind.EARN_STARS -> if (delta.won) delta.newStarsEarned else 0
        WeeklyMissionKind.POP_BUBBLES -> delta.bubblesPopped
        WeeklyMissionKind.WIN_LEVELS -> if (delta.won) 1 else 0
        WeeklyMissionKind.TRIGGER_COMBOS -> delta.combos
        WeeklyMissionKind.THREE_STAR_WINS -> if (delta.won && delta.starsEarned >= 3) 1 else 0
        WeeklyMissionKind.REACH_NEXT_LEVELS -> if (delta.won && delta.firstClear) 1 else 0
        WeeklyMissionKind.USE_BOOSTERS -> delta.boostersUsed
        WeeklyMissionKind.POP_COLOR_BUBBLES -> mission.color?.let { delta.colorPops[it] ?: 0 } ?: 0
    }.coerceAtLeast(0)

    fun applyProgressDelta(current: Int, delta: Int, target: Int): Int {
        val safeTarget = target.coerceAtLeast(1)
        if (delta <= 0) return current.coerceIn(0, safeTarget)
        return (current.coerceAtLeast(0) + delta).coerceAtMost(safeTarget)
    }
}

/**
 * Durable Room-backed store for the Weekly Star Chest (synced via Play Games Cloud Save).
 * Reward grants are driven by `MonkeyPopNavHost` so `WATCH AD` always plays a real rewarded ad,
 * refreshes the map HUD balances immediately, and shows the reward popup.
 */
class WeeklyStarChestStore private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val repo: UserProfileRepository = UserProfileRepository.getInstance(appContext)
    private val lock = Any()

    fun getStatus(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): WeeklyStarChestStatus = synchronized(lock) {
        val snap = repo.snapshot
        val status = readStatusLocked(snap, nowMillis, timeZone)
        if (status.weekKey != snap.weeklyStarWeekKey && !status.clockTamperDetected) {
            repo.updateDailyMissions { profile ->
                profile.copy(
                    weeklyStarWeekKey = status.weekKey,
                    weeklyStarsEarned = status.starsEarned,
                    weeklyChestClaimed = status.claimed,
                    weeklyStarLastSeenWeek = maxOf(profile.weeklyStarLastSeenWeek, status.weekKey)
                )
            }
        }
        status
    }

    /** Records gameplay progress for whichever of the 8 weekly missions is active this week. */
    fun recordMissionDelta(
        delta: MissionLevelDelta,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): WeeklyStarChestStatus = synchronized(lock) {
        val current = repo.snapshot
        val status = readStatusLocked(current, nowMillis, timeZone)
        if (status.clockTamperDetected || status.claimed) return@synchronized status
        val increment = WeeklyStarChestPolicy.computeDelta(status.mission, delta)
        if (increment <= 0) return@synchronized status
        val nextProgress = WeeklyStarChestPolicy.applyProgressDelta(
            current = status.starsEarned,
            delta = increment,
            target = status.mission.target
        )
        if (nextProgress == status.starsEarned) return@synchronized status
        repo.updateDailyMissions { profile ->
            val nextSeen = maxOf(profile.weeklyStarLastSeenWeek, status.weekKey)
            profile.copy(
                weeklyStarWeekKey = status.weekKey,
                weeklyStarsEarned = nextProgress,
                weeklyChestClaimed = status.claimed,
                weeklyStarLastSeenWeek = nextSeen
            )
        }
        status.copy(starsEarned = nextProgress)
    }

    /**
     * Atomically marks the weekly chest claimed before the caller executes durable item grants.
     * Caller MUST invoke [rollbackChestClaim] if the coin transaction fails.
     */
    fun markChestClaimed(
        watchedAd: Boolean,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): WeeklyChestReward? = synchronized(lock) {
        val status = readStatusLocked(repo.snapshot, nowMillis, timeZone)
        if (!status.isReady) return@synchronized null
        repo.updateDailyMissions { profile ->
            profile.copy(
                weeklyStarWeekKey = status.weekKey,
                weeklyStarsEarned = status.starsEarned,
                weeklyChestClaimed = true,
                weeklyStarLastSeenWeek = maxOf(profile.weeklyStarLastSeenWeek, status.weekKey)
            )
        }
        if (watchedAd) {
            WeeklyChestReward(
                weekKey = status.weekKey,
                coins = WeeklyStarChestPolicy.AD_COIN_REWARD,
                boosterItem = WeeklyStarChestPolicy.AD_BOOSTER_ITEM,
                boosterAmount = 1
            )
        } else {
            WeeklyChestReward(
                weekKey = status.weekKey,
                coins = WeeklyStarChestPolicy.FREE_COIN_REWARD
            )
        }
    }

    fun rollbackChestClaim() = synchronized(lock) {
        repo.updateDailyMissions { profile ->
            profile.copy(weeklyChestClaimed = false)
        }
    }

    private fun readStatusLocked(
        profile: UserProfileEntity,
        nowMillis: Long,
        timeZone: TimeZone
    ): WeeklyStarChestStatus =
        WeeklyStarChestPolicy.evaluate(
            storedWeekKey = profile.weeklyStarWeekKey,
            storedStars = profile.weeklyStarsEarned,
            storedClaimed = profile.weeklyChestClaimed,
            lastSeenWeekKey = profile.weeklyStarLastSeenWeek,
            nowMillis = nowMillis,
            currentLevel = profile.currentLevel,
            timeZone = timeZone
        )

    companion object {
        @Volatile
        private var instance: WeeklyStarChestStore? = null

        fun getInstance(context: Context): WeeklyStarChestStore =
            instance ?: synchronized(this) {
                instance ?: WeeklyStarChestStore(context).also { instance = it }
            }
    }
}
