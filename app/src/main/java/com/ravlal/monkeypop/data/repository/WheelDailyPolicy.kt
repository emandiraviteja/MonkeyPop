package com.ravlal.monkeypop.data.repository

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.shop.Item
import java.util.TimeZone

data class WheelStatus(
    val effectiveToday: Long,
    val freeSpinAvailable: Boolean,
    val adSpinsUsedToday: Int,
    val maxAdSpinsPerDay: Int,
    val millisUntilReset: Long
) {
    val adSpinsRemaining: Int get() = (maxAdSpinsPerDay - adSpinsUsedToday).coerceAtLeast(0)
    val canWatchAd: Boolean get() = !freeSpinAvailable && adSpinsRemaining > 0
    val isDailyLimitReached: Boolean get() = !freeSpinAvailable && adSpinsRemaining == 0
}

enum class WheelSpinClaimResult {
    COMMITTED,
    INELIGIBLE,
    RETRYABLE_FAILURE
}

/**
 * Pure, testable Daily Bonus Wheel policy aligned with [DailyLoginPolicy].
 * - 1 free spin per local calendar day (resets at 00:00 local midnight, DST-safe).
 * - Up to [MAX_AD_SPINS_PER_DAY] extra rewarded-ad spins per local calendar day.
 * - Clock rollback guard: [WheelStatus.effectiveToday] never moves earlier than
 *   the last recorded free-spin day or ad-spin day.
 */
object WheelDailyPolicy {
    const val MAX_AD_SPINS_PER_DAY = UserProfileEntity.WHEEL_MAX_AD_SPINS_PER_DAY

    private val validItems = setOf(Item.COIN, Item.COLOR_BALL, Item.FIREBALL, Item.BOMB)

    fun evaluate(
        profile: UserProfileEntity,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): WheelStatus {
        val rawToday = DailyLoginPolicy.localEpochDay(nowMillis, timeZone).coerceAtLeast(1L)
        val lastFreeDay = if (profile.wheelLastSpinTime > 0L) {
            DailyLoginPolicy.localEpochDay(profile.wheelLastSpinTime, timeZone).coerceAtLeast(1L)
        } else {
            0L
        }
        val recordedAdDay = profile.wheelAdSpinsDay.coerceAtLeast(0L)
        val effectiveToday = maxOf(rawToday, lastFreeDay, recordedAdDay)

        val freeSpinAvailable = lastFreeDay == 0L || lastFreeDay < effectiveToday
        val adSpinsUsedToday = if (recordedAdDay == effectiveToday) {
            profile.wheelAdSpinsUsed.coerceIn(0, MAX_AD_SPINS_PER_DAY)
        } else {
            0
        }
        val millisUntilReset = DailyLoginPolicy.millisUntilNextLocalMidnight(
            effectiveToday = effectiveToday,
            nowMillis = nowMillis,
            timeZone = timeZone
        )

        return WheelStatus(
            effectiveToday = effectiveToday,
            freeSpinAvailable = freeSpinAvailable,
            adSpinsUsedToday = adSpinsUsedToday,
            maxAdSpinsPerDay = MAX_AD_SPINS_PER_DAY,
            millisUntilReset = millisUntilReset
        )
    }

    /**
     * Applies a free spin + prize grant atomically. Returns null if today's free spin
     * was already used (unless [bypassDailyLimit] is explicitly enabled for debug builds)
     * or the prize item/delta is invalid.
     */
    fun applyFreeSpin(
        profile: UserProfileEntity,
        item: String,
        delta: Int,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        bypassDailyLimit: Boolean = false
    ): UserProfileEntity? {
        if (item !in validItems || delta <= 0) return null
        val status = evaluate(profile, nowMillis, timeZone)
        if (!status.freeSpinAvailable && !bypassDailyLimit) return null

        val adSpinsUsed = if (profile.wheelAdSpinsDay == status.effectiveToday) {
            profile.wheelAdSpinsUsed.coerceIn(0, MAX_AD_SPINS_PER_DAY)
        } else {
            0
        }
        val updated = EconomyPolicy.add(profile, item, delta)
        return updated.copy(
            wheelLastSpinTime = nowMillis.coerceAtLeast(1L),
            wheelAdSpinsUsed = adSpinsUsed,
            wheelAdSpinsDay = status.effectiveToday
        )
    }

    /**
     * Applies a rewarded-ad extra spin + prize grant atomically. Returns null if the free
     * spin hasn't been used yet, the daily ad cap ([MAX_AD_SPINS_PER_DAY]) is already reached,
     * or the prize item/delta is invalid.
     */
    fun applyAdSpin(
        profile: UserProfileEntity,
        item: String,
        delta: Int,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): UserProfileEntity? {
        if (item !in validItems || delta <= 0) return null
        val status = evaluate(profile, nowMillis, timeZone)
        if (!status.canWatchAd) return null

        val updated = EconomyPolicy.add(profile, item, delta)
        return updated.copy(
            wheelAdSpinsUsed = (status.adSpinsUsedToday + 1).coerceIn(1, MAX_AD_SPINS_PER_DAY),
            wheelAdSpinsDay = status.effectiveToday
        )
    }
}
