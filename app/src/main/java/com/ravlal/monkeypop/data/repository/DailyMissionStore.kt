package com.ravlal.monkeypop.data.repository

import android.content.Context
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.mission.DailyMission
import com.ravlal.monkeypop.game.mission.DailyMissionGenerator
import com.ravlal.monkeypop.game.mission.DailyMissionKind
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.monkeypop.shop.Item
import java.util.TimeZone

enum class DailyMissionState {
    IN_PROGRESS,
    READY_TO_CLAIM,
    CLAIMED
}

data class DailyMissionChestReward(
    val coins: Int = DailyMissionPolicy.CHEST_COIN_REWARD,
    val adCoins: Int = DailyMissionPolicy.CHEST_AD_COIN_REWARD,
    val boosterItem: String,
    val boosterAmount: Int = 1
)

data class DailyMissionEntry(
    val mission: DailyMission,
    val title: String,
    val subtitle: String,
    val progress: Int,
    val rewardCoins: Int,
    val state: DailyMissionState
) {
    val fraction: Float
        get() {
            val goal = DailyMissionPolicy.displayGoal(mission)
            return if (goal <= 0) 1f else (progress.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        }
}

data class DailyMissionStatus(
    val effectiveDay: Long,
    val entries: List<DailyMissionEntry>,
    val chestReward: DailyMissionChestReward,
    val chestClaimed: Boolean,
    val millisUntilReset: Long
) {
    val completedCount: Int
        get() = entries.count { it.state != DailyMissionState.IN_PROGRESS }

    val claimedCount: Int
        get() = entries.count { it.state == DailyMissionState.CLAIMED }

    val claimableMissionCount: Int
        get() = entries.count { it.state == DailyMissionState.READY_TO_CLAIM }

    val chestReady: Boolean
        get() = !chestClaimed && claimedCount >= entries.size && entries.isNotEmpty()

    val hasClaimableReward: Boolean
        get() = claimableMissionCount > 0 || chestReady

    val totalClaimableCount: Int
        get() = claimableMissionCount + if (chestReady) 1 else 0

    val allDoneAndClaimed: Boolean
        get() = chestClaimed && claimedCount >= entries.size
}

/**
 * Pure, testable Daily Missions policy:
 * - 5 deterministic missions per local calendar day via [DailyMissionGenerator].
 * - Mission rewards: strictly 2..4 bananas (coins) each.
 * - 5/5 bonus chest (strictly either/or): 15 bananas free, OR watch an ad for 10 bananas + 1 random booster.
 */
object DailyMissionPolicy {
    const val CHEST_COIN_REWARD = 15
    const val CHEST_AD_COIN_REWARD = 10
    const val MIN_MISSION_REWARD = 2
    const val MAX_MISSION_REWARD = 4

    internal val rotatingBoosters = listOf(Item.COLOR_BALL, Item.FIREBALL, Item.BOMB)

    fun chestRewardForDay(epochDay: Long): DailyMissionChestReward {
        val idx = ((epochDay % rotatingBoosters.size) + rotatingBoosters.size) % rotatingBoosters.size
        return DailyMissionChestReward(
            coins = CHEST_COIN_REWARD,
            adCoins = CHEST_AD_COIN_REWARD,
            boosterItem = rotatingBoosters[idx.toInt()],
            boosterAmount = 1
        )
    }

    fun pickRandomBooster(random: kotlin.random.Random = kotlin.random.Random.Default): String =
        rotatingBoosters[random.nextInt(rotatingBoosters.size)]

    fun boosterDisplayName(item: String): String = when (item) {
        Item.COLOR_BALL -> "Color Ball"
        Item.FIREBALL -> "Fireball"
        Item.BOMB -> "Bomb"
        else -> "Booster"
    }

    fun rewardCoinsFor(mission: DailyMission): Int {
        val raw = when (mission.kind) {
            DailyMissionKind.WIN_WITHOUT_BOOSTERS -> 4
            DailyMissionKind.WIN_WITHIN_SHOT_LIMIT -> 4
            DailyMissionKind.WIN_LEVELS -> (1 + mission.target).coerceIn(2, 4)
            DailyMissionKind.EARN_STARS -> if (mission.target >= 6) 4 else 3
            DailyMissionKind.POP_BUBBLES -> when {
                mission.target >= 75 -> 4
                mission.target >= 50 -> 3
                else -> 2
            }
            DailyMissionKind.POP_COLOR_BUBBLES -> when {
                mission.target >= 48 -> 4
                mission.target >= 32 -> 3
                else -> 2
            }
            DailyMissionKind.TRIGGER_COMBOS -> when {
                mission.target >= 8 -> 4
                mission.target >= 5 -> 3
                else -> 2
            }
            DailyMissionKind.USE_BOOSTERS -> when {
                mission.target >= 4 -> 4
                mission.target >= 3 -> 3
                else -> 2
            }
            DailyMissionKind.COLLECT_BANANAS -> when {
                mission.target >= 16 -> 4
                mission.target >= 10 -> 3
                else -> 2
            }
            DailyMissionKind.PLAY_LEVELS -> when {
                mission.target >= 4 -> 3
                else -> 2
            }
        }
        return raw.coerceIn(MIN_MISSION_REWARD, MAX_MISSION_REWARD)
    }

    /** Display target used by progress bars (challenge missions are 1-shot completions). */
    fun displayGoal(mission: DailyMission): Int = when (mission.kind) {
        DailyMissionKind.WIN_WITHIN_SHOT_LIMIT -> 1
        else -> mission.target.coerceAtLeast(1)
    }

    fun colorDisplayName(color: BubbleColor?): String = when (color) {
        BubbleColor.BLUE -> "Blue"
        BubbleColor.RED -> "Red"
        BubbleColor.YELLOW -> "Yellow"
        BubbleColor.GREEN -> "Green"
        BubbleColor.PURPLE -> "Purple"
        BubbleColor.PINK -> "Pink"
        else -> "Color"
    }

    fun titleFor(mission: DailyMission): String = when (mission.kind) {
        DailyMissionKind.POP_BUBBLES -> "Pop ${mission.target} Bubbles"
        DailyMissionKind.WIN_LEVELS -> if (mission.target == 1) "Win 1 Level" else "Win ${mission.target} Levels"
        DailyMissionKind.POP_COLOR_BUBBLES -> "Pop ${mission.target} ${colorDisplayName(mission.color)}"
        DailyMissionKind.TRIGGER_COMBOS -> "Trigger ${mission.target} Combos"
        DailyMissionKind.WIN_WITHOUT_BOOSTERS -> if (mission.target == 1) "Pure Win" else "${mission.target} Pure Wins"
        DailyMissionKind.WIN_WITHIN_SHOT_LIMIT -> "Sharp Shooter"
        DailyMissionKind.USE_BOOSTERS -> "Use ${mission.target} Boosters"
        DailyMissionKind.COLLECT_BANANAS -> "Collect ${mission.target} Bananas"
        DailyMissionKind.PLAY_LEVELS -> "Play ${mission.target} Levels"
        DailyMissionKind.EARN_STARS -> "Earn ${mission.target} Stars"
    }

    fun subtitleFor(mission: DailyMission): String = when (mission.kind) {
        DailyMissionKind.POP_BUBBLES -> "During any level play"
        DailyMissionKind.WIN_LEVELS -> "Complete levels today"
        DailyMissionKind.POP_COLOR_BUBBLES -> "Pop ${colorDisplayName(mission.color).lowercase()} bubbles"
        DailyMissionKind.TRIGGER_COMBOS -> "Chain big hits in a shot"
        DailyMissionKind.WIN_WITHOUT_BOOSTERS -> "Win using zero boosters"
        DailyMissionKind.WIN_WITHIN_SHOT_LIMIT -> "Win in ${mission.target} shots or fewer"
        DailyMissionKind.USE_BOOSTERS -> "Fire any jungle booster"
        DailyMissionKind.COLLECT_BANANAS -> "From levels & rewards"
        DailyMissionKind.PLAY_LEVELS -> "Finish any level attempt"
        DailyMissionKind.EARN_STARS -> "Stack stars from wins"
    }

    fun effectiveDay(
        nowMillis: Long,
        lastSeenDay: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val rawToday = DailyLoginPolicy.localEpochDay(nowMillis, timeZone).coerceAtLeast(1L)
        return maxOf(rawToday, lastSeenDay)
    }

    fun evaluate(
        effectiveDay: Long,
        progressById: Map<String, Int>,
        claimedIds: Set<String>,
        chestClaimed: Boolean,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyMissionStatus {
        val missions = DailyMissionGenerator.generate(effectiveDay)
        val entries = missions.map { mission ->
            val goal = displayGoal(mission)
            val progress = (progressById[mission.id] ?: 0).coerceIn(0, goal)
            val state = when {
                mission.id in claimedIds -> DailyMissionState.CLAIMED
                progress >= goal -> DailyMissionState.READY_TO_CLAIM
                else -> DailyMissionState.IN_PROGRESS
            }
            DailyMissionEntry(
                mission = mission,
                title = titleFor(mission),
                subtitle = subtitleFor(mission),
                progress = progress,
                rewardCoins = rewardCoinsFor(mission),
                state = state
            )
        }
        return DailyMissionStatus(
            effectiveDay = effectiveDay,
            entries = entries,
            chestReward = chestRewardForDay(effectiveDay),
            chestClaimed = chestClaimed,
            millisUntilReset = DailyLoginPolicy.millisUntilNextLocalMidnight(effectiveDay, nowMillis, timeZone)
        )
    }
}

/** Snapshot of in-level progress flushed once when a level ends or exits. */
data class MissionLevelDelta(
    val bubblesPopped: Int = 0,
    val colorPops: Map<BubbleColor, Int> = emptyMap(),
    val combos: Int = 0,
    val boostersUsed: Int = 0,
    val bananasCollected: Int = 0,
    val levelFinished: Boolean = false,
    val won: Boolean = false,
    val starsEarned: Int = 0,
    val shotsUsed: Int = 0,
    val firstClear: Boolean = false,
    val newStarsEarned: Int = 0
)

/**
 * Daily Missions store backed by the encrypted Room profile via [UserProfileRepository],
 * so mission progress, claimed rewards, and the 5/5 bonus chest sync through Play Games Cloud Save
 * and survive app reinstalls just like Daily Login.
 */
class DailyMissionStore private constructor(context: Context) {

    private val repo: UserProfileRepository = UserProfileRepository.getInstance(context.applicationContext)
    private val lock = Any()
    private val completedLogged = mutableSetOf<String>()

    fun getStatus(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyMissionStatus = synchronized(lock) {
        buildStatus(repo.snapshot, nowMillis, timeZone)
    }

    /** Applies a single batched gameplay delta and logs newly completed missions. */
    fun recordLevelDelta(
        delta: MissionLevelDelta,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyMissionStatus = synchronized(lock) {
        var changed = false
        val analyticsQueue = mutableListOf<Pair<Event, Map<Parameter, Any?>>>()

        val updated = repo.updateDailyMissions { profile ->
            val rolled = rollDayIfNeeded(profile, nowMillis, timeZone)
            val day = rolled.missionActiveDay
            val missions = DailyMissionGenerator.generate(day)
            val progressMap = decodeProgress(rolled.missionProgressJson).toMutableMap()
            var localChanged = rolled !== profile

            for (mission in missions) {
                val goal = DailyMissionPolicy.displayGoal(mission)
                val before = (progressMap[mission.id] ?: 0).coerceIn(0, goal)
                if (before >= goal) continue

                val increment = when (mission.kind) {
                    DailyMissionKind.POP_BUBBLES -> delta.bubblesPopped
                    DailyMissionKind.POP_COLOR_BUBBLES -> mission.color?.let { delta.colorPops[it] ?: 0 } ?: 0
                    DailyMissionKind.TRIGGER_COMBOS -> delta.combos
                    DailyMissionKind.USE_BOOSTERS -> delta.boostersUsed
                    DailyMissionKind.COLLECT_BANANAS -> delta.bananasCollected
                    DailyMissionKind.PLAY_LEVELS -> if (delta.levelFinished) 1 else 0
                    DailyMissionKind.WIN_LEVELS -> if (delta.won) 1 else 0
                    DailyMissionKind.WIN_WITHOUT_BOOSTERS -> if (delta.won && delta.boostersUsed == 0) 1 else 0
                    DailyMissionKind.WIN_WITHIN_SHOT_LIMIT -> if (delta.won && delta.shotsUsed > 0 && delta.shotsUsed <= mission.target) 1 else 0
                    DailyMissionKind.EARN_STARS -> if (delta.won) delta.starsEarned else 0
                }.coerceAtLeast(0)

                if (increment <= 0) continue
                val after = (before + increment).coerceAtMost(goal)
                if (after == before) continue

                progressMap[mission.id] = after
                localChanged = true
                if (after >= goal) {
                    if (completedLogged.add(mission.id)) {
                        analyticsQueue += Event.DAILY_MISSION_COMPLETED to mapOf(
                            Parameter.MISSION_ID to mission.id,
                            Parameter.MISSION_TYPE to mission.kind.name.lowercase(),
                            Parameter.MISSION_TARGET to mission.target
                        )
                    }
                } else {
                    analyticsQueue += Event.DAILY_MISSION_PROGRESS to mapOf(
                        Parameter.MISSION_ID to mission.id,
                        Parameter.MISSION_TYPE to mission.kind.name.lowercase(),
                        Parameter.MISSION_TARGET to mission.target
                    )
                }
            }

            changed = localChanged
            if (!localChanged) profile
            else rolled.copy(missionProgressJson = encodeProgress(progressMap))
        }

        if (changed) {
            analyticsQueue.forEach { (event, params) -> AnalyticsTracker.log(event, params) }
        }
        buildStatus(updated, nowMillis, timeZone)
    }

    /** Marks a completed mission as claimed (idempotent). Returns entry or null if ineligible. */
    fun markMissionClaimed(
        missionId: String,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyMissionEntry? = synchronized(lock) {
        var claimedEntry: DailyMissionEntry? = null
        repo.updateDailyMissions { profile ->
            val rolled = rollDayIfNeeded(profile, nowMillis, timeZone)
            val status = buildStatus(rolled, nowMillis, timeZone)
            val index = status.entries.indexOfFirst { it.mission.id == missionId }
            if (index < 0) return@updateDailyMissions profile
            val entry = status.entries[index]
            if (entry.state != DailyMissionState.READY_TO_CLAIM) return@updateDailyMissions profile
            claimedEntry = entry
            rolled.copy(missionClaimedMask = rolled.missionClaimedMask or (1 shl index))
        }
        claimedEntry?.let { entry ->
            AnalyticsTracker.log(
                Event.DAILY_MISSION_CLAIMED,
                mapOf(
                    Parameter.MISSION_ID to entry.mission.id,
                    Parameter.MISSION_TYPE to entry.mission.kind.name.lowercase(),
                    Parameter.MISSION_TARGET to entry.mission.target,
                    Parameter.REWARD_TYPE to Item.COIN,
                    Parameter.REWARD_AMOUNT to entry.rewardCoins
                )
            )
        }
        claimedEntry
    }

    /** Marks a mission un-claimed only if the durable wallet grant failed. */
    fun rollbackMissionClaim(missionId: String) = synchronized(lock) {
        repo.updateDailyMissions { profile ->
            val day = profile.missionActiveDay
            if (day <= 0L) return@updateDailyMissions profile
            val index = DailyMissionGenerator.generate(day).indexOfFirst { it.id == missionId }
            if (index < 0) return@updateDailyMissions profile
            profile.copy(missionClaimedMask = profile.missionClaimedMask and (1 shl index).inv())
        }
    }

    /**
     * Marks today's 5/5 bonus chest claimed (strictly either/or, idempotent).
     * - [watchedAd] = false -> 15 bananas only (no booster).
     * - [watchedAd] = true  -> 10 bananas + 1 random booster.
     */
    fun markChestClaimed(
        watchedAd: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyMissionChestReward? = synchronized(lock) {
        var reward: DailyMissionChestReward? = null
        var day = 0L
        repo.updateDailyMissions { profile ->
            val rolled = rollDayIfNeeded(profile, nowMillis, timeZone)
            val status = buildStatus(rolled, nowMillis, timeZone)
            if (!status.chestReady) return@updateDailyMissions profile
            reward = if (watchedAd) {
                DailyMissionChestReward(
                    coins = DailyMissionPolicy.CHEST_AD_COIN_REWARD,
                    adCoins = DailyMissionPolicy.CHEST_AD_COIN_REWARD,
                    boosterItem = DailyMissionPolicy.pickRandomBooster(),
                    boosterAmount = 1
                )
            } else {
                DailyMissionChestReward(
                    coins = DailyMissionPolicy.CHEST_COIN_REWARD,
                    adCoins = DailyMissionPolicy.CHEST_AD_COIN_REWARD,
                    boosterItem = "",
                    boosterAmount = 0
                )
            }
            day = status.effectiveDay
            rolled.copy(missionClaimedMask = rolled.missionClaimedMask or CHEST_CLAIMED_BIT)
        }
        reward?.let { r ->
            val type = if (watchedAd) "bonus_chest_ad" else "bonus_chest"
            val rewardType = if (watchedAd) "${Item.COIN}+${r.boosterItem}" else Item.COIN
            AnalyticsTracker.log(
                Event.DAILY_MISSION_CLAIMED,
                mapOf(
                    Parameter.MISSION_ID to "$day-chest",
                    Parameter.MISSION_TYPE to type,
                    Parameter.MISSION_TARGET to DailyMissionGenerator.MISSIONS_PER_DAY,
                    Parameter.REWARD_TYPE to rewardType,
                    Parameter.REWARD_AMOUNT to r.coins
                )
            )
        }
        reward
    }

    fun rollbackChestClaim() = synchronized(lock) {
        repo.updateDailyMissions { profile ->
            profile.copy(missionClaimedMask = profile.missionClaimedMask and CHEST_CLAIMED_BIT.inv())
        }
    }

    private fun rollDayIfNeeded(
        profile: com.ravlal.monkeypop.data.local.UserProfileEntity,
        nowMillis: Long,
        timeZone: TimeZone
    ): com.ravlal.monkeypop.data.local.UserProfileEntity {
        val day = DailyMissionPolicy.effectiveDay(nowMillis, profile.missionLastSeenDay, timeZone)
        if (profile.missionActiveDay == day && profile.missionLastSeenDay == day) return profile
        return if (profile.missionActiveDay != day) {
            completedLogged.clear()
            profile.copy(
                missionActiveDay = day,
                missionLastSeenDay = day,
                missionProgressJson = "{}",
                missionClaimedMask = 0
            )
        } else {
            profile.copy(missionLastSeenDay = day)
        }
    }

    private fun buildStatus(
        profile: com.ravlal.monkeypop.data.local.UserProfileEntity,
        nowMillis: Long,
        timeZone: TimeZone
    ): DailyMissionStatus {
        val effective = rollDayIfNeeded(profile, nowMillis, timeZone)
        val day = effective.missionActiveDay
        val missions = DailyMissionGenerator.generate(day)
        val progress = decodeProgress(effective.missionProgressJson)
        val claimedIds = buildSet {
            missions.forEachIndexed { index, mission ->
                if ((effective.missionClaimedMask and (1 shl index)) != 0) {
                    add(mission.id)
                }
            }
        }
        val chestClaimed = (effective.missionClaimedMask and CHEST_CLAIMED_BIT) != 0
        return DailyMissionPolicy.evaluate(
            effectiveDay = day,
            progressById = progress,
            claimedIds = claimedIds,
            chestClaimed = chestClaimed,
            nowMillis = nowMillis,
            timeZone = timeZone
        )
    }

    private fun decodeProgress(raw: String): Map<String, Int> = runCatching {
        val obj = org.json.JSONObject(raw.ifBlank { "{}" })
        buildMap {
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, obj.optInt(key, 0).coerceAtLeast(0))
            }
        }
    }.getOrDefault(emptyMap())

    private fun encodeProgress(map: Map<String, Int>): String =
        org.json.JSONObject().apply {
            for ((key, value) in map) {
                if (value > 0) put(key, value)
            }
        }.toString()

    companion object {
        private const val CHEST_CLAIMED_BIT = 1 shl 5

        @Volatile
        private var instance: DailyMissionStore? = null

        fun getInstance(context: Context): DailyMissionStore =
            instance ?: synchronized(this) {
                instance ?: DailyMissionStore(context).also { instance = it }
            }
    }
}
