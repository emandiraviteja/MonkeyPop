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
    val day: Int, // 1..7
    val item: String,
    val amount: Int,
    val isMilestone: Boolean = false,
    val bonusItem: String? = null,
    val bonusAmount: Int = 0
)

data class DailyDayEntry(
    val dayIndex: Int, // 0..6
    val reward: DailyReward,
    val state: DailyDayState
)

/** Optional monotonic + wall-clock snapshot used to block clock rollback and forward-jump exploits. */
data class DailyClockGuard(
    val lastClaimWallMillis: Long = 0L,
    val lastClaimElapsedMillis: Long? = null,
    val nowElapsedMillis: Long? = null,
    val lastClaimEpochDay: Long = 0L
)

data class DailyLoginStatus(
    val cycle: Int,
    val startDay: Long,
    val effectiveToday: Long,
    val todayIndex: Int, // 0..6
    val claimedMask: Int,
    val recoveriesUsed: Int,
    val maxRecoveries: Int,
    val entries: List<DailyDayEntry>,
    val millisUntilNextUnlock: Long,
    val clockTamperDetected: Boolean = false
) {
    val todayEntry: DailyDayEntry get() = entries[todayIndex]
    val canClaimToday: Boolean get() = !clockTamperDetected && todayEntry.state == DailyDayState.TODAY
    val remainingRecoveries: Int get() = (maxRecoveries - recoveriesUsed).coerceAtLeast(0)
    val claimedCount: Int get() = Integer.bitCount(claimedMask and DailyLoginPolicy.FULL_MASK)
    val unclaimedPriorDaysCount: Int
        get() {
            val priorCount = todayIndex.coerceIn(0, DailyLoginPolicy.TOTAL_DAYS - 1)
            if (priorCount == 0) return 0
            val priorMask = (1 shl priorCount) - 1
            return priorCount - Integer.bitCount(claimedMask and priorMask)
        }
    val daySevenRequiresRecovery: Boolean
        get() = !clockTamperDetected &&
            todayIndex == DailyLoginPolicy.TOTAL_DAYS - 1 &&
            entries[DailyLoginPolicy.TOTAL_DAYS - 1].state != DailyDayState.CLAIMED &&
            unclaimedPriorDaysCount in 1..remainingRecoveries
    val daySevenStreakBroken: Boolean
        get() = entries[DailyLoginPolicy.TOTAL_DAYS - 1].state != DailyDayState.CLAIMED &&
            unclaimedPriorDaysCount > remainingRecoveries
    val recoverableDayForDaySeven: DailyDayEntry?
        get() = if (daySevenRequiresRecovery) {
            entries.take(DailyLoginPolicy.TOTAL_DAYS - 1)
                .firstOrNull { it.state == DailyDayState.MISSED_RECOVERABLE }
        } else null
}

/**
 * Pure, testable 7-day (3 + 3 + featured Day 7) Daily Login schedule & state engine.
 * - Fixed 7-day cycle anchored at [UserProfileEntity.dailyStartDay] (local epoch day).
 * - Resets at 00:00 local midnight in [TimeZone.getDefault] (DST-safe via [Calendar]).
 * - Safe 9→7 migration: clamps `dailyClaimedMask` to [FULL_MASK] (`0x7F`); profiles with
 *   `elapsedDays >= 7` cleanly roll to `cycle + 1` while mid-cycle profiles keep their streak
 *   and already-claimed days without re-claiming.
 * - Anti-cheat guards:
 *   - Clock rollback: never regresses below `dailyLastSeenDay` or `lastClaimWallMillis`.
 *   - Forward-jump skew: compares wall-clock delta vs monotonic `elapsedRealtime` delta
 *     (2h tolerance for DST spring-forward) so setting the device clock forward is rejected.
 * - Max [MAX_RECOVERIES_PER_CYCLE] missed-day ad recovery per 7-day cycle.
 * - Day 7 grand reward streak gate: Days 1–6 must all be claimed (directly or via the 1 ad recovery)
 *   to unlock Day 7; missing 2+ days locks Day 7 for the rest of the cycle.
 */
object DailyLoginPolicy {
    const val TOTAL_DAYS = 7
    const val MAX_RECOVERIES_PER_CYCLE = 1
    const val MILLIS_PER_DAY = 86_400_000L
    const val FULL_MASK = (1 shl TOTAL_DAYS) - 1 // 0x7F
    const val PRIOR_DAYS_MASK = (1 shl (TOTAL_DAYS - 1)) - 1 // 0x3F (Days 1–6)
    /** Allows normal DST shifts (+1h) and NTP drift while catching manual forward clock jumps. */
    const val MAX_FORWARD_CLOCK_SKEW_MS = 2L * 3_600_000L

    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    val rewards: List<DailyReward> = listOf(
        DailyReward(1, Item.COIN, 10),
        DailyReward(2, Item.COIN, 15),
        DailyReward(3, Item.COLOR_BALL, 1, isMilestone = true),
        DailyReward(4, Item.COIN, 20),
        DailyReward(5, Item.COIN, 30),
        DailyReward(6, Item.COIN, 40),
        DailyReward(7, Item.COIN, 75, isMilestone = true, bonusItem = Item.BOMB, bonusAmount = 1)
    )

    /** Returns true if the supplied clock snapshot indicates rollback or forward clock skew. */
    fun isClockTampered(
        rawToday: Long,
        profileLastSeenDay: Long,
        nowMillis: Long,
        clockGuard: DailyClockGuard
    ): Boolean {
        if (profileLastSeenDay > 0L && rawToday < profileLastSeenDay) return true
        if (clockGuard.lastClaimWallMillis > 0L && nowMillis < clockGuard.lastClaimWallMillis) return true
        val lastElapsed = clockGuard.lastClaimElapsedMillis
        val nowElapsed = clockGuard.nowElapsedMillis
        if (
            clockGuard.lastClaimWallMillis > 0L &&
            lastElapsed != null &&
            nowElapsed != null &&
            nowElapsed >= lastElapsed
        ) {
            val wallDelta = nowMillis - clockGuard.lastClaimWallMillis
            val realDelta = nowElapsed - lastElapsed
            if (wallDelta - realDelta > MAX_FORWARD_CLOCK_SKEW_MS) return true
        }
        return false
    }

    fun evaluate(
        profile: UserProfileEntity,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        clockGuard: DailyClockGuard = DailyClockGuard()
    ): DailyLoginStatus {
        val rawToday = localEpochDay(nowMillis, timeZone).coerceAtLeast(1L)
        val tampered = isClockTampered(rawToday, profile.dailyLastSeenDay, nowMillis, clockGuard)
        // Never move forward on a detected forward-jump skew; never move backward on rollback.
        val effectiveToday = when {
            tampered && profile.dailyLastSeenDay > 0L -> profile.dailyLastSeenDay
            else -> maxOf(rawToday, profile.dailyLastSeenDay)
        }
        val rawStart = profile.dailyStartDay
        val needsInit = rawStart <= 0L
        val elapsedDays = if (needsInit) 0L else (effectiveToday - rawStart).coerceAtLeast(0L)
        // Safe 9→7 migration: elapsedDays >= 7 rolls cleanly to next cycle without OOB or streak wipe.
        val cycleRolled = !needsInit && elapsedDays >= TOTAL_DAYS

        val cycle = when {
            needsInit -> profile.dailyCycle.coerceAtLeast(1)
            cycleRolled -> profile.dailyCycle.coerceAtLeast(1) + 1
            else -> profile.dailyCycle.coerceAtLeast(1)
        }
        val startDay = if (needsInit || cycleRolled) effectiveToday else rawStart
        val todayIndex = if (needsInit || cycleRolled) 0 else elapsedDays.toInt().coerceIn(0, TOTAL_DAYS - 1)
        // Clamp legacy 9-day bitmask to 7 bits (0x7F) so already-claimed days 1..7 remain claimed.
        val mask = if (needsInit || cycleRolled) 0 else (profile.dailyClaimedMask and FULL_MASK)
        val recoveriesUsed = if (needsInit || cycleRolled) 0 else profile.dailyRecoveriesUsed.coerceIn(0, MAX_RECOVERIES_PER_CYCLE)

        val allPriorDaysClaimed = (mask and PRIOR_DAYS_MASK) == PRIOR_DAYS_MASK
        val entries = rewards.mapIndexed { idx, reward ->
            val claimed = (mask and (1 shl idx)) != 0
            val state = when {
                claimed -> DailyDayState.CLAIMED
                idx == todayIndex -> {
                    if (idx == TOTAL_DAYS - 1 && !allPriorDaysClaimed) DailyDayState.MISSED_LOCKED
                    else DailyDayState.TODAY
                }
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
            millisUntilNextUnlock = millisUntilNext,
            clockTamperDetected = tampered
        )
    }

    fun applyClaim(
        profile: UserProfileEntity,
        dayIndex: Int,
        multiplier: Int,
        isRecovery: Boolean,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        clockGuard: DailyClockGuard = DailyClockGuard(),
        expectedCycle: Int? = null
    ): UserProfileEntity? {
        if (dayIndex !in 0 until TOTAL_DAYS) return null
        if (multiplier !in 1..2) return null
        if (isRecovery && multiplier != 1) return null

        val status = evaluate(profile, nowMillis, timeZone, clockGuard)
        if (expectedCycle != null && status.cycle != expectedCycle) return null
        if (status.clockTamperDetected) return null

        // Block claiming a brand-new calendar day if the same-boot clock jumped forward vs last claim.
        if (!isRecovery && clockGuard.lastClaimEpochDay > 0L) {
            val rawToday = localEpochDay(nowMillis, timeZone).coerceAtLeast(1L)
            if (rawToday < clockGuard.lastClaimEpochDay) return null
        }

        val entry = status.entries[dayIndex]
        if (isRecovery) {
            if (entry.state != DailyDayState.MISSED_RECOVERABLE) return null
        } else {
            if (entry.state != DailyDayState.TODAY) return null
        }

        val reward = entry.reward
        val totalPrimary = (reward.amount.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        var updated = EconomyPolicy.add(profile, reward.item, totalPrimary)
        val bonusItem = reward.bonusItem
        if (bonusItem != null && reward.bonusAmount > 0) {
            val bonusTotal = (reward.bonusAmount.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            updated = EconomyPolicy.add(updated, bonusItem, bonusTotal)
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
        val label = itemDisplayLabel(reward.item, qty)
        val bonusItem = reward.bonusItem
        return if (bonusItem != null && reward.bonusAmount > 0) {
            val bonusQty = (reward.bonusAmount.toLong() * multiplier).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            "+$qty $label + $bonusQty ${itemDisplayLabel(bonusItem, bonusQty)}"
        } else {
            "+$qty $label"
        }
    }

    private fun itemDisplayLabel(item: String, qty: Int): String = when (item) {
        Item.COIN -> "Bananas"
        Item.COLOR_BALL -> if (qty == 1) "Color Ball" else "Color Balls"
        Item.FIREBALL -> if (qty == 1) "Fireball" else "Fireballs"
        Item.BOMB -> if (qty == 1) "Bomb" else "Bombs"
        else -> "Reward"
    }

    fun formatCountdown(millis: Long): String {
        val totalSec = (millis / 1000L).coerceAtLeast(0L)
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        val s = totalSec % 60L
        return "%02dh %02dm %02ds".format(h, m, s)
    }
}
