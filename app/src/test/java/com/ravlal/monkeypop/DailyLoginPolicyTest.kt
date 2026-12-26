package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.DailyDayState
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class DailyLoginPolicyTest {

    private val dayMs = DailyLoginPolicy.MILLIS_PER_DAY
    private val baseDay = 20_000L
    private val utc = TimeZone.getTimeZone("UTC")
    private val ist = TimeZone.getTimeZone("Asia/Kolkata")

    @Test
    fun firstOpenStartsOnDay1AndClaimsOnce() {
        val fresh = UserProfileEntity(coins = 50)
        val status = DailyLoginPolicy.evaluate(fresh, baseDay * dayMs, utc)
        assertEquals(0, status.todayIndex)
        assertTrue(status.canClaimToday)

        val claimed = DailyLoginPolicy.applyClaim(fresh, 0, multiplier = 1, isRecovery = false, nowMillis = baseDay * dayMs, timeZone = utc)
        assertNotNull(claimed)
        assertEquals(75, claimed!!.coins)
        assertNull(DailyLoginPolicy.applyClaim(claimed, 0, multiplier = 1, isRecovery = false, nowMillis = baseDay * dayMs, timeZone = utc))
    }

    @Test
    fun doubleClaimGrantsDoubleReward() {
        val fresh = UserProfileEntity(coins = 50)
        val claimed2x = DailyLoginPolicy.applyClaim(fresh, 0, multiplier = 2, isRecovery = false, nowMillis = baseDay * dayMs, timeZone = utc)
        assertNotNull(claimed2x)
        assertEquals(100, claimed2x!!.coins)
    }

    @Test
    fun recoveryAllowsMaxOneMissedDayPerCycle() {
        var profile = UserProfileEntity(
            coins = 0,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 1, // Day 1 claimed
            dailyRecoveriesUsed = 0,
            dailyLastSeenDay = baseDay
        )
        // Jump to Day 4 (missed Day 2 index=1 and Day 3 index=2)
        val day4Ms = (baseDay + 3) * dayMs
        val statusBefore = DailyLoginPolicy.evaluate(profile, day4Ms, utc)
        assertEquals(DailyDayState.MISSED_RECOVERABLE, statusBefore.entries[1].state)
        assertEquals(DailyDayState.MISSED_RECOVERABLE, statusBefore.entries[2].state)

        // Recover Day 2 (index 1) -> allowed
        profile = DailyLoginPolicy.applyClaim(profile, 1, multiplier = 1, isRecovery = true, nowMillis = day4Ms, timeZone = utc)!!
        assertEquals(40, profile.coins)
        assertEquals(1, profile.dailyRecoveriesUsed)

        // Attempt to recover Day 3 (index 2) -> locked/blocked
        val statusAfter = DailyLoginPolicy.evaluate(profile, day4Ms, utc)
        assertEquals(DailyDayState.MISSED_LOCKED, statusAfter.entries[2].state)
        assertNull(DailyLoginPolicy.applyClaim(profile, 2, multiplier = 1, isRecovery = true, nowMillis = day4Ms, timeZone = utc))

        // Today (Day 4, index 3) is still claimable
        assertEquals(DailyDayState.TODAY, statusAfter.entries[3].state)
    }

    @Test
    fun clockRollbackDoesNotAllowReclaimOrReset() {
        val profile = UserProfileEntity(
            coins = 50,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0b11,
            dailyRecoveriesUsed = 1,
            dailyLastSeenDay = baseDay + 5
        )
        val rolledBack = DailyLoginPolicy.evaluate(profile, (baseDay + 1) * dayMs, utc)
        assertEquals(5, rolledBack.todayIndex)
        assertEquals(1, rolledBack.recoveriesUsed)
    }

    @Test
    fun cycleRollsOverAfterDay9() {
        val profile = UserProfileEntity(
            coins = 0,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = DailyLoginPolicy.FULL_MASK,
            dailyRecoveriesUsed = 1,
            dailyLastSeenDay = baseDay + 8
        )
        val nextCycle = DailyLoginPolicy.evaluate(profile, (baseDay + 9) * dayMs, utc)
        assertEquals(2, nextCycle.cycle)
        assertEquals(0, nextCycle.todayIndex)
        assertEquals(0, nextCycle.recoveriesUsed)
        assertTrue(nextCycle.canClaimToday)
    }

    @Test
    fun resetsAtLocalMidnightInDeviceTimezone() {
        // 16:30 UTC == 22:00 IST -> exactly 2 hours until local midnight (18:30 UTC)
        val nowMs = baseDay * dayMs + (16 * 60 + 30) * 60_000L
        val status = DailyLoginPolicy.evaluate(UserProfileEntity(), nowMs, ist)
        assertEquals(2 * 3_600_000L, status.millisUntilNextUnlock)
        assertEquals("02h 00m 00s", DailyLoginPolicy.formatCountdown(status.millisUntilNextUnlock))
    }

    @Test
    fun day9GrandPrizeGrantsCoinsAndAllBoostersWith2xAndBlocksRecovery2x() {
        val day9Profile = UserProfileEntity(
            coins = 0,
            colorBalls = 0,
            fireballs = 0,
            bombs = 0,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0b011111111, // Days 1..8 claimed
            dailyRecoveriesUsed = 0,
            dailyLastSeenDay = baseDay + 7
        )
        val day9Ms = (baseDay + 8) * dayMs
        val claimed2x = DailyLoginPolicy.applyClaim(day9Profile, 8, multiplier = 2, isRecovery = false, nowMillis = day9Ms, timeZone = utc)
        assertNotNull(claimed2x)
        assertEquals(400, claimed2x!!.coins)
        assertEquals(2, claimed2x.colorBalls)
        assertEquals(2, claimed2x.fireballs)
        assertEquals(2, claimed2x.bombs)

        // Recovery must never allow 2× multiplier.
        val missedProfile = UserProfileEntity(
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 1,
            dailyRecoveriesUsed = 0,
            dailyLastSeenDay = baseDay + 2
        )
        assertNull(DailyLoginPolicy.applyClaim(missedProfile, 1, multiplier = 2, isRecovery = true, nowMillis = (baseDay + 2) * dayMs, timeZone = utc))
    }

    @Test
    fun backwardClockRollbackClampsCountdownToMax25Hours() {
        val futureProfile = UserProfileEntity(
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 1,
            dailyLastSeenDay = baseDay + 5
        )
        // Device clock rolled back 5 days behind dailyLastSeenDay.
        val status = DailyLoginPolicy.evaluate(futureProfile, baseDay * dayMs, utc)
        assertTrue(status.millisUntilNextUnlock <= 25L * 3_600_000L)
    }
}
