package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.WheelDailyPolicy
import com.ravlal.monkeypop.shop.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class WheelDailyPolicyTest {

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val ist: TimeZone = TimeZone.getTimeZone("Asia/Kolkata")

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0, tz: TimeZone = utc): Long =
        Calendar.getInstance(tz).apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun freshProfileHasFreeSpinAndRequiresFreeBeforeAd() {
        val now = at(2026, 6, 15, 12, 0)
        val profile = UserProfileEntity(wheelLastSpinTime = 0L, wheelAdSpinsUsed = 0, wheelAdSpinsDay = 0L)
        val status = WheelDailyPolicy.evaluate(profile, now, utc)

        assertTrue(status.freeSpinAvailable)
        assertEquals(0, status.adSpinsUsedToday)
        assertEquals(5, status.adSpinsRemaining)
        assertFalse(status.canWatchAd)
        assertFalse(status.isDailyLimitReached)
        assertNull(WheelDailyPolicy.applyAdSpin(profile, Item.COIN, 50, now, utc))
    }

    @Test
    fun freeSpinAtNightUnlocksFiveAdSpinsAndRejectsSecondFreeSpin() {
        val spinAt = at(2026, 6, 15, 22, 0)
        val afterFree = WheelDailyPolicy.applyFreeSpin(UserProfileEntity(), Item.COIN, 50, spinAt, utc)
        assertNotNull(afterFree)
        afterFree!!

        val status = WheelDailyPolicy.evaluate(afterFree, spinAt + 60_000L, utc)
        assertFalse(status.freeSpinAvailable)
        assertEquals(0, status.adSpinsUsedToday)
        assertEquals(5, status.adSpinsRemaining)
        assertTrue(status.canWatchAd)
        assertFalse(status.isDailyLimitReached)
        assertNull(WheelDailyPolicy.applyFreeSpin(afterFree, Item.COIN, 50, spinAt + 60_000L, utc))
        assertEquals(UserProfileEntity.INITIAL_COINS + 50, afterFree.coins)
    }

    @Test
    fun resetsAtLocalMidnightEvenLessThan24HoursLater() {
        val nightSpin = at(2026, 6, 15, 22, 0, ist)
        val nextMorning = at(2026, 6, 16, 9, 0, ist) // only 11 hours later, past IST midnight

        var profile = WheelDailyPolicy.applyFreeSpin(UserProfileEntity(), Item.COIN, 50, nightSpin, ist)!!
        repeat(5) {
            profile = WheelDailyPolicy.applyAdSpin(profile, Item.COIN, 50, nightSpin + (it + 1) * 10_000L, ist)!!
        }

        val locked = WheelDailyPolicy.evaluate(profile, nightSpin + 300_000L, ist)
        assertTrue(locked.isDailyLimitReached)
        assertEquals(0, locked.adSpinsRemaining)

        val morning = WheelDailyPolicy.evaluate(profile, nextMorning, ist)
        assertTrue(morning.freeSpinAvailable)
        assertEquals(0, morning.adSpinsUsedToday)
        assertEquals(5, morning.adSpinsRemaining)
        assertFalse(morning.canWatchAd)
        assertFalse(morning.isDailyLimitReached)
    }

    @Test
    fun allowsExactlyFiveAdSpinsAndRejectsSixth() {
        val base = at(2026, 6, 15, 10, 0)
        var profile = WheelDailyPolicy.applyFreeSpin(UserProfileEntity(), Item.FIREBALL, 1, base, utc)!!
        assertEquals(1, profile.fireballs)

        for (i in 1..5) {
            val next = WheelDailyPolicy.applyAdSpin(profile, Item.COIN, 50, base + i * 1_000L, utc)
            assertNotNull("Ad spin #$i should succeed", next)
            profile = next!!
            val st = WheelDailyPolicy.evaluate(profile, base + i * 1_000L, utc)
            assertEquals(i, st.adSpinsUsedToday)
            assertEquals(5 - i, st.adSpinsRemaining)
        }

        val exhausted = WheelDailyPolicy.evaluate(profile, base + 6_000L, utc)
        assertFalse(exhausted.freeSpinAvailable)
        assertFalse(exhausted.canWatchAd)
        assertTrue(exhausted.isDailyLimitReached)
        assertEquals(0, exhausted.adSpinsRemaining)
        assertEquals(UserProfileEntity.INITIAL_COINS + 250, profile.coins)

        // 6th ad spin MUST be rejected atomically.
        assertNull(WheelDailyPolicy.applyAdSpin(profile, Item.COIN, 50, base + 6_000L, utc))
    }

    @Test
    fun clockRollbackDoesNotGrantExtraSpinsAndClampsCountdown() {
        val day15 = at(2026, 6, 15, 14, 0)
        var profile = WheelDailyPolicy.applyFreeSpin(UserProfileEntity(), Item.COIN, 50, day15, utc)!!
        profile = WheelDailyPolicy.applyAdSpin(profile, Item.BOMB, 1, day15 + 1_000L, utc)!!
        profile = WheelDailyPolicy.applyAdSpin(profile, Item.COLOR_BALL, 1, day15 + 2_000L, utc)!!

        // Player rolls clock back 3 days to June 12.
        val rolledBack = at(2026, 6, 12, 9, 0)
        val status = WheelDailyPolicy.evaluate(profile, rolledBack, utc)
        assertFalse(status.freeSpinAvailable)
        assertEquals(2, status.adSpinsUsedToday)
        assertEquals(3, status.adSpinsRemaining)
        assertTrue(status.canWatchAd)
        assertTrue("Countdown must be clamped <= 25h", status.millisUntilReset <= 25L * 3_600_000L)
        assertNull(WheelDailyPolicy.applyFreeSpin(profile, Item.COIN, 50, rolledBack, utc))

        // Using a 3rd ad spin while rolled back keeps high-water mark day15 and increments to 3.
        val thirdAd = WheelDailyPolicy.applyAdSpin(profile, Item.COIN, 50, rolledBack, utc)!!
        assertEquals(3, thirdAd.wheelAdSpinsUsed)
        assertEquals(profile.wheelAdSpinsDay, thirdAd.wheelAdSpinsDay)
    }

    @Test
    fun rejectsInvalidItemsAndNonPositiveDeltas() {
        val now = at(2026, 6, 15, 12, 0)
        val fresh = UserProfileEntity()
        assertNull(WheelDailyPolicy.applyFreeSpin(fresh, "unknown", 50, now, utc))
        assertNull(WheelDailyPolicy.applyFreeSpin(fresh, Item.COIN, 0, now, utc))
        assertNull(WheelDailyPolicy.applyFreeSpin(fresh, Item.COIN, -10, now, utc))

        val afterFree = WheelDailyPolicy.applyFreeSpin(fresh, Item.COIN, 50, now, utc)!!
        assertNull(WheelDailyPolicy.applyAdSpin(afterFree, "unknown", 50, now, utc))
        assertNull(WheelDailyPolicy.applyAdSpin(afterFree, Item.COIN, 0, now, utc))
        assertNull(WheelDailyPolicy.applyAdSpin(afterFree, Item.COIN, -10, now, utc))
    }

    @Test
    fun weightedWheelOddsFavorCoinsAndKeepBoostersRare() {
        val segments = com.ravlal.monkeypop.shop.PrizeManager.WHEEL_SEGMENTS
        assertEquals(100, segments.sumOf { it.weight })

        val rng = kotlin.random.Random(12345)
        val counts = mutableMapOf<String, Int>()
        val trials = 10_000
        repeat(trials) {
            val degree = com.ravlal.monkeypop.shop.PrizeManager.pickWeightedTargetDegree(rng)
            assertTrue(
                "Expected at least ${com.ravlal.monkeypop.shop.PrizeManager.WHEEL_MIN_SPIN_ROUNDS} full rounds, got $degree°",
                degree >= com.ravlal.monkeypop.shop.PrizeManager.WHEEL_MIN_SPIN_ROUNDS * 360
            )
            val offsetInSlice = (degree % 360) % 72
            assertTrue("Offset $offsetInSlice too close to divider", offsetInSlice in 8..63)
            val key = com.ravlal.monkeypop.shop.PrizeManager.segmentForDegree(degree).prizeKey
            counts[key] = (counts[key] ?: 0) + 1
        }
        val c15 = counts[com.ravlal.monkeypop.shop.PrizeManager.PRIZE_COIN_15] ?: 0
        val c25 = counts[com.ravlal.monkeypop.shop.PrizeManager.PRIZE_COIN_25] ?: 0
        val c40 = counts[com.ravlal.monkeypop.shop.PrizeManager.PRIZE_COIN_40] ?: 0
        val cColor = counts[com.ravlal.monkeypop.shop.PrizeManager.PRIZE_COLOR_BALL] ?: 0
        val cBomb = counts[com.ravlal.monkeypop.shop.PrizeManager.PRIZE_BOMB] ?: 0
        assertTrue("Expected 15 > 25 > 40 > ColorBall > Bomb, got $counts",
            c15 > c25 && c25 > c40 && c40 > cColor && cColor > cBomb)
        assertTrue("Expected 15+25 >= 80% of spins, got $c15 + $c25", c15 + c25 >= 8_000)
        assertTrue("Expected boosters <= 4% of spins, got $cColor + $cBomb", cColor + cBomb <= 400)
    }
}
