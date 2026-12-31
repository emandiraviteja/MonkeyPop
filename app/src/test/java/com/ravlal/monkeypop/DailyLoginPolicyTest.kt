package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.DailyClockGuard
import com.ravlal.monkeypop.data.repository.DailyDayState
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.shop.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun allSevenDaysMatchLockedRewardTable() {
        assertEquals(7, DailyLoginPolicy.TOTAL_DAYS)
        assertEquals(0x7F, DailyLoginPolicy.FULL_MASK)
        assertEquals(7, DailyLoginPolicy.rewards.size)

        val expected = listOf(
            Triple(1, Item.COIN, 10),
            Triple(2, Item.COIN, 15),
            Triple(3, Item.COLOR_BALL, 1),
            Triple(4, Item.COIN, 20),
            Triple(5, Item.COIN, 30),
            Triple(6, Item.COIN, 40),
            Triple(7, Item.COIN, 75)
        )
        expected.forEachIndexed { idx, (day, item, amount) ->
            val reward = DailyLoginPolicy.rewards[idx]
            assertEquals(day, reward.day)
            assertEquals(item, reward.item)
            assertEquals(amount, reward.amount)
        }
        assertTrue(DailyLoginPolicy.rewards[2].isMilestone)
        assertTrue(DailyLoginPolicy.rewards[6].isMilestone)
        assertEquals(Item.BOMB, DailyLoginPolicy.rewards[6].bonusItem)
        assertEquals(1, DailyLoginPolicy.rewards[6].bonusAmount)
    }

    @Test
    fun firstOpenStartsOnDay1AndClaimsOnce() {
        val fresh = UserProfileEntity(coins = 30)
        val status = DailyLoginPolicy.evaluate(fresh, baseDay * dayMs, utc)
        assertEquals(0, status.todayIndex)
        assertTrue(status.canClaimToday)

        val claimed = DailyLoginPolicy.applyClaim(fresh, 0, multiplier = 1, isRecovery = false, nowMillis = baseDay * dayMs, timeZone = utc)
        assertNotNull(claimed)
        assertEquals(40, claimed!!.coins)
        // Double-claim idempotency: same (cycle, dayIndex) cannot be granted twice.
        assertNull(DailyLoginPolicy.applyClaim(claimed, 0, multiplier = 1, isRecovery = false, nowMillis = baseDay * dayMs, timeZone = utc))
        assertNull(DailyLoginPolicy.applyClaim(claimed, 0, multiplier = 2, isRecovery = false, nowMillis = baseDay * dayMs, timeZone = utc))
    }

    @Test
    fun doubleClaimGrantsDoubleReward() {
        val fresh = UserProfileEntity(coins = 30)
        val claimed2x = DailyLoginPolicy.applyClaim(fresh, 0, multiplier = 2, isRecovery = false, nowMillis = baseDay * dayMs, timeZone = utc)
        assertNotNull(claimed2x)
        assertEquals(50, claimed2x!!.coins)
    }

    @Test
    fun day7GrandPrizeGrants75BananasAndOneBombAndSupports2x() {
        val day7Profile = UserProfileEntity(
            coins = 0,
            bombs = 0,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0b0111111, // Days 1..6 claimed
            dailyRecoveriesUsed = 0,
            dailyLastSeenDay = baseDay + 5
        )
        val day7Ms = (baseDay + 6) * dayMs
        val claimed1x = DailyLoginPolicy.applyClaim(day7Profile, 6, multiplier = 1, isRecovery = false, nowMillis = day7Ms, timeZone = utc)
        assertNotNull(claimed1x)
        assertEquals(75, claimed1x!!.coins)
        assertEquals(1, claimed1x.bombs)

        val claimed2x = DailyLoginPolicy.applyClaim(day7Profile, 6, multiplier = 2, isRecovery = false, nowMillis = day7Ms, timeZone = utc)
        assertNotNull(claimed2x)
        assertEquals(150, claimed2x!!.coins)
        assertEquals(2, claimed2x.bombs)

        // Day 7 summary text reflects bananas + bomb.
        assertEquals("+75 Bananas + 1 Bomb", DailyLoginPolicy.formatRewardSummary(DailyLoginPolicy.rewards[6], 1))
        assertEquals("+150 Bananas + 2 Bombs", DailyLoginPolicy.formatRewardSummary(DailyLoginPolicy.rewards[6], 2))
    }

    @Test
    fun day7LocksWhenOneDayMissedUntilRecoveredThenUnlocks() {
        // Claimed Days 1, 3, 4, 5, 6 (missed Day 2 index=1); recovery unused (0/1).
        var profile = UserProfileEntity(
            coins = 0,
            bombs = 0,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0b0111101,
            dailyRecoveriesUsed = 0,
            dailyLastSeenDay = baseDay + 5
        )
        val day7Ms = (baseDay + 6) * dayMs
        val beforeRecovery = DailyLoginPolicy.evaluate(profile, day7Ms, utc)
        assertEquals(DailyDayState.MISSED_LOCKED, beforeRecovery.entries[6].state)
        assertFalse(beforeRecovery.canClaimToday)
        assertTrue(beforeRecovery.daySevenRequiresRecovery)
        assertFalse(beforeRecovery.daySevenStreakBroken)
        assertEquals(1, beforeRecovery.recoverableDayForDaySeven?.dayIndex)
        assertNull(DailyLoginPolicy.applyClaim(profile, 6, multiplier = 1, isRecovery = false, nowMillis = day7Ms, timeZone = utc))

        // Recover missed Day 2 with ad -> Day 7 unlocks immediately!
        profile = DailyLoginPolicy.applyClaim(profile, 1, multiplier = 1, isRecovery = true, nowMillis = day7Ms, timeZone = utc)!!
        assertEquals(15, profile.coins)
        val afterRecovery = DailyLoginPolicy.evaluate(profile, day7Ms, utc)
        assertEquals(DailyDayState.TODAY, afterRecovery.entries[6].state)
        assertTrue(afterRecovery.canClaimToday)
        assertFalse(afterRecovery.daySevenRequiresRecovery)
        assertFalse(afterRecovery.daySevenStreakBroken)

        val claimedDay7 = DailyLoginPolicy.applyClaim(profile, 6, multiplier = 1, isRecovery = false, nowMillis = day7Ms, timeZone = utc)
        assertNotNull(claimedDay7)
        assertEquals(90, claimedDay7!!.coins) // 15 + 75
        assertEquals(1, claimedDay7.bombs)
    }

    @Test
    fun day7LocksWhenTwoOrMoreDaysMissedAndResetsNextCycle() {
        // Missed Days 2 & 3 (indices 1 & 2); recovery unused on Day 7.
        var profile = UserProfileEntity(
            coins = 0,
            bombs = 0,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0b0111001,
            dailyRecoveriesUsed = 0,
            dailyLastSeenDay = baseDay + 5
        )
        val day7Ms = (baseDay + 6) * dayMs
        val statusTwoMissed = DailyLoginPolicy.evaluate(profile, day7Ms, utc)
        assertEquals(DailyDayState.MISSED_LOCKED, statusTwoMissed.entries[6].state)
        assertFalse(statusTwoMissed.canClaimToday)
        assertFalse(statusTwoMissed.daySevenRequiresRecovery)
        assertTrue(statusTwoMissed.daySevenStreakBroken)
        assertNull(DailyLoginPolicy.applyClaim(profile, 6, multiplier = 1, isRecovery = false, nowMillis = day7Ms, timeZone = utc))

        // Even after recovering Day 2, Day 3 is still missed -> Day 7 remains locked!
        profile = DailyLoginPolicy.applyClaim(profile, 1, multiplier = 1, isRecovery = true, nowMillis = day7Ms, timeZone = utc)!!
        val statusAfterOneRecovery = DailyLoginPolicy.evaluate(profile, day7Ms, utc)
        assertEquals(DailyDayState.MISSED_LOCKED, statusAfterOneRecovery.entries[2].state)
        assertEquals(DailyDayState.MISSED_LOCKED, statusAfterOneRecovery.entries[6].state)
        assertFalse(statusAfterOneRecovery.canClaimToday)
        assertTrue(statusAfterOneRecovery.daySevenStreakBroken)
        assertNull(DailyLoginPolicy.applyClaim(profile, 6, multiplier = 1, isRecovery = false, nowMillis = day7Ms, timeZone = utc))

        // All 6 prior days missed -> also locked.
        val allMissed = UserProfileEntity(
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0,
            dailyRecoveriesUsed = 0,
            dailyLastSeenDay = baseDay
        )
        val statusAllMissed = DailyLoginPolicy.evaluate(allMissed, day7Ms, utc)
        assertEquals(DailyDayState.MISSED_LOCKED, statusAllMissed.entries[6].state)
        assertTrue(statusAllMissed.daySevenStreakBroken)
        assertNull(DailyLoginPolicy.applyClaim(allMissed, 6, multiplier = 1, isRecovery = false, nowMillis = day7Ms, timeZone = utc))

        // Next day rolls cleanly to cycle 2 Day 1.
        val nextCycle = DailyLoginPolicy.evaluate(profile, (baseDay + 7) * dayMs, utc)
        assertEquals(2, nextCycle.cycle)
        assertEquals(0, nextCycle.todayIndex)
        assertTrue(nextCycle.canClaimToday)
    }

    @Test
    fun day7UnlocksWhenSingleEarlierMissedDayWasAlreadyRecovered() {
        val profile = UserProfileEntity(
            coins = 0,
            bombs = 0,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = DailyLoginPolicy.PRIOR_DAYS_MASK, // All Days 1–6 claimed (one via recovery)
            dailyRecoveriesUsed = 1,
            dailyLastSeenDay = baseDay + 5
        )
        val day7Ms = (baseDay + 6) * dayMs
        val status = DailyLoginPolicy.evaluate(profile, day7Ms, utc)
        assertEquals(DailyDayState.TODAY, status.entries[6].state)
        assertTrue(status.canClaimToday)
        assertFalse(status.daySevenStreakBroken)
        assertNotNull(DailyLoginPolicy.applyClaim(profile, 6, multiplier = 1, isRecovery = false, nowMillis = day7Ms, timeZone = utc))
    }

    @Test
    fun cycleRollsOverAfterDay7() {
        val profile = UserProfileEntity(
            coins = 0,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = DailyLoginPolicy.FULL_MASK,
            dailyRecoveriesUsed = 1,
            dailyLastSeenDay = baseDay + 6
        )
        val nextCycle = DailyLoginPolicy.evaluate(profile, (baseDay + 7) * dayMs, utc)
        assertEquals(2, nextCycle.cycle)
        assertEquals(0, nextCycle.todayIndex)
        assertEquals(0, nextCycle.recoveriesUsed)
        assertEquals(0, nextCycle.claimedMask)
        assertTrue(nextCycle.canClaimToday)
    }

    @Test
    fun legacy9DayMidCycleMigratesSafelyWithoutBreakingStreakOrReclaiming() {
        // Mid-cycle player on old Day 4 with legacy bits 7 and 8 also set.
        val legacyMid = UserProfileEntity(
            coins = 100,
            dailyCycle = 3,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0b110000111, // Days 1, 2, 3 + legacy bits 8 & 9
            dailyRecoveriesUsed = 0,
            dailyLastSeenDay = baseDay + 3
        )
        val migrated = DailyLoginPolicy.evaluate(legacyMid, (baseDay + 3) * dayMs, utc)
        assertEquals(3, migrated.cycle)
        assertEquals(3, migrated.todayIndex)
        assertEquals(0b0000111, migrated.claimedMask)
        assertEquals(DailyDayState.CLAIMED, migrated.entries[0].state)
        assertEquals(DailyDayState.CLAIMED, migrated.entries[1].state)
        assertEquals(DailyDayState.CLAIMED, migrated.entries[2].state)
        assertEquals(DailyDayState.TODAY, migrated.entries[3].state)
        // Cannot re-claim already-claimed Day 1..3.
        assertNull(DailyLoginPolicy.applyClaim(legacyMid, 0, multiplier = 1, isRecovery = false, nowMillis = (baseDay + 3) * dayMs, timeZone = utc))
        assertNull(DailyLoginPolicy.applyClaim(legacyMid, 2, multiplier = 1, isRecovery = false, nowMillis = (baseDay + 3) * dayMs, timeZone = utc))

        // Player on old Day 8 or Day 9 rolls cleanly to next cycle Day 1.
        val legacyDay8 = legacyMid.copy(dailyLastSeenDay = baseDay + 7)
        val rolled = DailyLoginPolicy.evaluate(legacyDay8, (baseDay + 7) * dayMs, utc)
        assertEquals(4, rolled.cycle)
        assertEquals(0, rolled.todayIndex)
        assertEquals(0, rolled.claimedMask)
        assertTrue(rolled.canClaimToday)
    }

    @Test
    fun recoveryAllowsMaxOneMissedDayPerCycleAndBlocks2x() {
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

        // Recovery must never allow 2× multiplier.
        assertNull(DailyLoginPolicy.applyClaim(profile, 1, multiplier = 2, isRecovery = true, nowMillis = day4Ms, timeZone = utc))

        // Recover Day 2 (index 1, 15 Bananas) -> allowed
        profile = DailyLoginPolicy.applyClaim(profile, 1, multiplier = 1, isRecovery = true, nowMillis = day4Ms, timeZone = utc)!!
        assertEquals(15, profile.coins)
        assertEquals(1, profile.dailyRecoveriesUsed)

        // Attempt to recover Day 3 (index 2) -> locked/blocked
        val statusAfter = DailyLoginPolicy.evaluate(profile, day4Ms, utc)
        assertEquals(DailyDayState.MISSED_LOCKED, statusAfter.entries[2].state)
        assertNull(DailyLoginPolicy.applyClaim(profile, 2, multiplier = 1, isRecovery = true, nowMillis = day4Ms, timeZone = utc))

        // Today (Day 4, index 3) is still claimable
        assertEquals(DailyDayState.TODAY, statusAfter.entries[3].state)
    }

    @Test
    fun clockRollbackBlocksClaimAndClampsCountdown() {
        val profile = UserProfileEntity(
            coins = 50,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0b11,
            dailyRecoveriesUsed = 1,
            dailyLastSeenDay = baseDay + 5
        )
        val rolledBack = DailyLoginPolicy.evaluate(profile, (baseDay + 1) * dayMs, utc)
        assertTrue(rolledBack.clockTamperDetected)
        assertFalse(rolledBack.canClaimToday)
        assertEquals(5, rolledBack.todayIndex)
        assertEquals(1, rolledBack.recoveriesUsed)
        assertTrue(rolledBack.millisUntilNextUnlock <= 25L * 3_600_000L)
        assertNull(DailyLoginPolicy.applyClaim(profile, 5, multiplier = 1, isRecovery = false, nowMillis = (baseDay + 1) * dayMs, timeZone = utc))

        // Wall-clock rollback behind lastClaimWallMillis also blocks claim.
        val guardRollback = DailyClockGuard(lastClaimWallMillis = baseDay * dayMs + 10_000L)
        assertNull(DailyLoginPolicy.applyClaim(UserProfileEntity(), 0, 1, false, baseDay * dayMs, utc, guardRollback))
    }

    @Test
    fun forwardClockJumpIsBlockedWhileLegitimateOvernightAndDstSucceed() {
        val day1ClaimTime = baseDay * dayMs + 22 * 3_600_000L // Day 1 22:00 UTC
        val day1Elapsed = 1_000_000L
        val profile = UserProfileEntity(
            coins = 10,
            dailyCycle = 1,
            dailyStartDay = baseDay,
            dailyClaimedMask = 0b1, // Day 1 claimed
            dailyLastSeenDay = baseDay
        )

        // Cheater jumps clock forward +24h while monotonic clock only advanced 15 seconds.
        val fakeDay2Time = day1ClaimTime + dayMs
        val fakeGuard = DailyClockGuard(
            lastClaimWallMillis = day1ClaimTime,
            lastClaimElapsedMillis = day1Elapsed,
            nowElapsedMillis = day1Elapsed + 15_000L,
            lastClaimEpochDay = baseDay
        )
        val tamperedStatus = DailyLoginPolicy.evaluate(profile, fakeDay2Time, utc, fakeGuard)
        assertTrue(tamperedStatus.clockTamperDetected)
        assertFalse(tamperedStatus.canClaimToday)
        assertEquals(0, tamperedStatus.todayIndex)
        assertNull(DailyLoginPolicy.applyClaim(profile, 1, 1, false, fakeDay2Time, utc, fakeGuard))

        // Legitimate overnight player (+10h wall, +9h real simulating DST spring-forward +1h) -> allowed!
        val realDay2Time = day1ClaimTime + 10 * 3_600_000L
        val realGuard = DailyClockGuard(
            lastClaimWallMillis = day1ClaimTime,
            lastClaimElapsedMillis = day1Elapsed,
            nowElapsedMillis = day1Elapsed + 9 * 3_600_000L,
            lastClaimEpochDay = baseDay
        )
        val validStatus = DailyLoginPolicy.evaluate(profile, realDay2Time, utc, realGuard)
        assertFalse(validStatus.clockTamperDetected)
        assertTrue(validStatus.canClaimToday)
        val claimedDay2 = DailyLoginPolicy.applyClaim(profile, 1, 1, false, realDay2Time, utc, realGuard)
        assertNotNull(claimedDay2)
        assertEquals(25, claimedDay2!!.coins)
    }

    @Test
    fun expectedCycleGuardBlocksCloudSyncOrRolloverRace() {
        val fresh = UserProfileEntity(dailyCycle = 2)
        assertNull(DailyLoginPolicy.applyClaim(fresh, 0, 1, false, baseDay * dayMs, utc, expectedCycle = 1))
        assertNotNull(DailyLoginPolicy.applyClaim(fresh, 0, 1, false, baseDay * dayMs, utc, expectedCycle = 2))
    }

    @Test
    fun resetsAtLocalMidnightInDeviceTimezone() {
        // 16:30 UTC == 22:00 IST -> exactly 2 hours until local midnight (18:30 UTC)
        val nowMs = baseDay * dayMs + (16 * 60 + 30) * 60_000L
        val status = DailyLoginPolicy.evaluate(UserProfileEntity(), nowMs, ist)
        assertEquals(2 * 3_600_000L, status.millisUntilNextUnlock)
        assertEquals("02h 00m 00s", DailyLoginPolicy.formatCountdown(status.millisUntilNextUnlock))
    }
}
