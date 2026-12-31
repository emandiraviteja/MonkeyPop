package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.repository.DailyMissionPolicy
import com.ravlal.monkeypop.data.repository.DailyMissionState
import com.ravlal.monkeypop.game.mission.DailyMissionGenerator
import com.ravlal.monkeypop.shop.Item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class DailyMissionPolicyTest {

    @Test
    fun rewardsStayStrictlyBetweenTwoAndFourBananas() {
        for (day in 20_000L..20_060L) {
            val missions = DailyMissionGenerator.generate(day)
            assertEquals(5, missions.size)
            missions.forEach { mission ->
                val coins = DailyMissionPolicy.rewardCoinsFor(mission)
                assertTrue("Expected 2..4 for $mission, got $coins", coins in 2..4)
            }
        }
    }

    @Test
    fun bonusChestOffersFifteenCoinsOrTenCoinsWithRandomBooster() {
        val boosters = (20_000L..20_002L).map { day ->
            val reward = DailyMissionPolicy.chestRewardForDay(day)
            assertEquals(15, reward.coins)
            assertEquals(10, reward.adCoins)
            assertEquals(1, reward.boosterAmount)
            reward.boosterItem
        }.toSet()
        assertEquals(setOf(Item.COLOR_BALL, Item.FIREBALL, Item.BOMB), boosters)

        val picked = DailyMissionPolicy.pickRandomBooster(kotlin.random.Random(42))
        assertTrue(picked in setOf(Item.COLOR_BALL, Item.FIREBALL, Item.BOMB))
    }

    @Test
    fun evaluateDistinguishesInProgressReadyAndClaimedStates() {
        val day = 20_100L
        val missions = DailyMissionGenerator.generate(day)
        val nowMs = day * 86_400_000L
        val m0 = missions[0]
        val m1 = missions[1]
        val status = DailyMissionPolicy.evaluate(
            effectiveDay = day,
            progressById = mapOf(
                m0.id to DailyMissionPolicy.displayGoal(m0),
                m1.id to DailyMissionPolicy.displayGoal(m1)
            ),
            claimedIds = setOf(m0.id),
            chestClaimed = false,
            nowMillis = nowMs,
            timeZone = TimeZone.getTimeZone("UTC")
        )
        assertEquals(DailyMissionState.CLAIMED, status.entries[0].state)
        assertEquals(DailyMissionState.READY_TO_CLAIM, status.entries[1].state)
        assertEquals(DailyMissionState.IN_PROGRESS, status.entries[2].state)
        assertEquals(2, status.completedCount)
        assertEquals(1, status.claimedCount)
        assertEquals(1, status.claimableMissionCount)
        assertFalse(status.chestReady)
        assertTrue(status.hasClaimableReward)
    }

    @Test
    fun chestUnlocksAfterAllFiveMissionsAndClaimingClosesBothOptions() {
        val day = 20_101L
        val missions = DailyMissionGenerator.generate(day)
        val progress = missions.associate { it.id to DailyMissionPolicy.displayGoal(it) }
        val allMissionIds = missions.map { it.id }.toSet()
        val completedOnly = DailyMissionPolicy.evaluate(
            effectiveDay = day,
            progressById = progress,
            claimedIds = emptySet(),
            chestClaimed = false,
            nowMillis = day * 86_400_000L,
            timeZone = TimeZone.getTimeZone("UTC")
        )
        assertEquals(5, completedOnly.completedCount)
        assertEquals(0, completedOnly.claimedCount)
        assertFalse(completedOnly.chestReady)
        assertEquals(5, completedOnly.totalClaimableCount)
        assertTrue(completedOnly.entries.all { it.fraction == 1f })

        val allClaimed = DailyMissionPolicy.evaluate(
            effectiveDay = day,
            progressById = progress,
            claimedIds = allMissionIds,
            chestClaimed = false,
            nowMillis = day * 86_400_000L,
            timeZone = TimeZone.getTimeZone("UTC")
        )
        assertEquals(5, allClaimed.claimedCount)
        assertTrue(allClaimed.chestReady)
        assertFalse(allClaimed.allDoneAndClaimed)
        assertEquals(1, allClaimed.totalClaimableCount)

        val chestDone = DailyMissionPolicy.evaluate(
            effectiveDay = day,
            progressById = progress,
            claimedIds = allMissionIds,
            chestClaimed = true,
            nowMillis = day * 86_400_000L,
            timeZone = TimeZone.getTimeZone("UTC")
        )
        assertFalse(chestDone.chestReady)
        assertFalse(chestDone.hasClaimableReward)
        assertTrue(chestDone.allDoneAndClaimed)
    }

    @Test
    fun effectiveDayGuardsAgainstClockRollback() {
        val utc = TimeZone.getTimeZone("UTC")
        val day100 = DailyMissionPolicy.effectiveDay(
            nowMillis = 100L * 86_400_000L,
            lastSeenDay = 105L,
            timeZone = utc
        )
        assertEquals(105L, day100)
    }
}
