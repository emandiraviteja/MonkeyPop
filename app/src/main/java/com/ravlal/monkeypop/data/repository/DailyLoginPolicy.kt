package com.ravlal.monkeypop.data.repository

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.shop.Item
import java.util.Calendar
import java.util.TimeZone

enum class DailyDayState {
    CLAIMED,
    TODAY,
    MISSED_RECOVERABLE,
    MISSED_LOCKED,
    UPCOMING
}

data class DailyReward(
    val day: Int, // 1..9
    val item: String,
    val amount: Int,
    val isMilestone: Boolean = false,
    val bonusAllBoosters: Int = 0
)

data class DailyDayEntry(
    val dayIndex: Int, // 0..8
    val reward: DailyReward,
    val state: DailyDayState
)

data class DailyLoginStatus(
    val cycle: Int,
    val startDay: Long,
    val effectiveToday: Long,
    val todayIndex: Int, // 0..8
    val claimedMask: Int,
    val recoveriesUsed: Int,
    val maxRecoveries: Int,
    val entries: List<DailyDayEntry>,
    val millisUntilNextUnlock: Long
) {
    val todayEntry: DailyDayEntry get() = entries[todayIndex]
    val canClaimToday: Boolean get() = todayEntry.state == DailyDayState.TODAY
    val remainingRecoveries: Int get() = (maxRecoveries - recoveriesUsed).coerceAtLeast(0)
    val claimedCount: Int get() = Integer.bitCount(claimedMask and DailyLoginPolicy.FULL_MASK)
}

/**
 * Pure, testable 9-day (3×3) Daily Login schedule & state engine.
 * - Fixed 9-day cycle anchored at [UserProfileEntity.dailyStartDay] (local epoch day).
 * - Resets at 00:00 local midnight in [TimeZone.getDefault] (DST-safe via [Calendar]).
 * - Clock rollback guard: [DailyLoginStatus.effectiveToday] never moves earlier than [UserProfileEntity.dailyLastSeenDay].
 * - Max [MAX_RECOVERIES_PER_CYCLE] missed-day ad recovery per 9-day cycle.
 */
object DailyLoginPolicy {
    const val TOTAL_DAYS = 9
    const val MAX_RECOVERIES_PER_CYCLE = 1
    const val MILLIS_PER_DAY = 86_400_000L
    const val FULL_MASK = (1 shl TOTAL_DAYS) - 1

    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    val rewards: List<DailyReward> = listOf(
        DailyReward(1, Item.COIN, 25),
        DailyReward(2, Item.COIN, 40),
        DailyReward(3, Item.COLOR_BALL, 1, isMilestone = true),
        DailyReward(4, Item.COIN, 50),
        DailyReward(5, Item.COIN, 65),
        DailyReward(6, Item.FIREBALL, 1, isMilestone = true),
        DailyReward(7, Item.COIN, 85),
        DailyReward(8, Item.BOMB, 1),
        DailyReward(9, Item.COIN, 200, isMilestone = true, bonusAllBoosters = 1)
    )

    fun evaluate(
        profile: UserProfileEntity,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DailyLoginStatus {
        val rawToday = localEpochDay(nowMillis, timeZone).coerceAtLeast(1L)
        val effectiveToday = maxOf(rawToday, profile.dailyLastSeenDay)
        val rawStart = profile.dailyStartDay
        val needsInit = rawStart <= 0L
        val elapsedDays = if (needsInit) 0L else (effectiveToday - rawStart).coerceAtLeast(0L)
        val cycleRolled = !needsInit && elapsedDays >= TOTAL_DAYS

        val cycle = when {
            needsInit -> profile.dailyCycle.coerceAtLeast(1)
            cycleRolled -> profile.dailyCycle.coerceAtLeast(1) + 1
            else -> profile.dailyCycle.coerceAtLeast(1)
        }
        val startDay = if (needsInit || cycleRolled) effectiveToday else rawStart
        val todayIndex = if (needsInit || cycleRolled) 0 else elapsedDays.toInt().coerceIn(0, TOTAL_DAYS - 1)
        val mask = if (needsInit || cycleRolled) 0 else (profile.dailyClaimedMask and FULL_MASK)
        val recoveriesUsed = if (needsInit || cycleRolled) 0 else profile.dailyRecoveriesUsed.coerceIn(0, MAX_RECOVERIES_PER_CYCLE)

        val entries = rewards.mapIndexed { idx, reward ->
            val claimed = (mask and (1 shl idx)) != 0
            val state = when {
                claimed -> DailyDayState.CLAIMED
                idx == todayIndex -> DailyDayState.TODAY
                idx < todayIndex -> {
                    if (recoveriesUsed < MAX_RECOVERIES_PER_CYCLE) DailyDayState.MISSED_RECOVERABLE
                    else DailyDayState.MISSED_LOCKED
                }
                else -> DailyDayState.UPCOMING
            }
            DailyDayEntry(dayIndex = idx, reward = reward, state = state)
        }

        val millisUntilNext = millisUntilNextLocalMidnight(effectiveToday, nowMillis, timeZone)

        return DailyLoginStatus(
            cycle = cycle,
            startDay = startDay,
            effectiveToday = effectiveToday,
            todayIndex = todayIndex,
            claimedMask = mask,
            recoveriesUsed = recoveriesUsed,
            maxRecoveries = MAX_RECOVERIES_PER_CYCLE,
            entries = entries,
            millisUntilNextUnlock = millisUntilNext
        )
    }

    fun applyClaim(
        profile: UserProfileEntity,
        dayIndex: Int,
        multiplier: Int,
        isRecovery: Boolean,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): UserProfileEntity? {
        if (dayIndex !in 0 until TOTAL_DAYS) return null
        if (multiplier !in 1..2) return null
        if (isRecovery && multiplier != 1) return null

        val status = evaluate(profile, nowMillis, timeZone)
        val entry = status.entries[dayIndex]
        if (isRecovery) {
            if (entry.state != DailyDayState.MISSED_RECOVERABLE) return null
        } else {
            if (entry.state != DailyDayState.TODAY) return null
        }

        val reward = entry.reward
        val totalPrimary = (reward.amount.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        var updated = EconomyPolicy.add(profile, reward.item, totalPrimary)
        if (reward.bonusAllBoosters > 0) {
            val bonus = (reward.bonusAllBoosters.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            updated = EconomyPolicy.add(updated, Item.COLOR_BALL, bonus)
            updated = EconomyPolicy.add(updated, Item.FIREBALL, bonus)
            updated = EconomyPolicy.add(updated, Item.BOMB, bonus)
        }

        val nextMask = status.claimedMask or (1 shl dayIndex)
        val nextRecoveries = if (isRecovery) status.recoveriesUsed + 1 else status.recoveriesUsed

        return updated.copy(
            dailyCycle = status.cycle,
            dailyStartDay = status.startDay,
            dailyClaimedMask = nextMask,
            dailyRecoveriesUsed = nextRecoveries,
            dailyLastSeenDay = status.effectiveToday
        )
    }

    internal fun localEpochDay(nowMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val offset = timeZone.getOffset(nowMillis).toLong()
        return Math.floorDiv(nowMillis + offset, MILLIS_PER_DAY)
    }

    internal fun localMidnightMillis(localEpochDay: Long, timeZone: TimeZone = TimeZone.getDefault()): Long {
        val utcCal = Calendar.getInstance(utcZone).apply {
            timeInMillis = localEpochDay * MILLIS_PER_DAY
        }
        return Calendar.getInstance(timeZone).apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    internal fun millisUntilNextLocalMidnight(
        effectiveToday: Long,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val nextUnlockAt = localMidnightMillis(effectiveToday + 1L, timeZone)
        // Clamp to 25h (covers DST fall-back day) so backward clock skew never shows multi-day countdowns.
        return (nextUnlockAt - nowMillis).coerceIn(0L, 25L * 3_600_000L)
    }

    fun formatRewardSummary(reward: DailyReward, multiplier: Int = 1): String {
        val qty = (reward.amount.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val label = when (reward.item) {
            Item.COIN -> "Coins"
            Item.COLOR_BALL -> if (qty == 1) "Color Ball" else "Color Balls"
            Item.FIREBALL -> if (qty == 1) "Fireball" else "Fireballs"
            Item.BOMB -> if (qty == 1) "Bomb" else "Bombs"
            else -> "Reward"
        }
        return if (reward.bonusAllBoosters > 0) {
            val bonus = (reward.bonusAllBoosters.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            "+$qty $label + $bonus of each booster"
        } else {
            "+$qty $label"
        }
    }

    fun formatCountdown(millis: Long): String {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return "%02dh %02dm %02ds".format(h, m, s)
    }
}
