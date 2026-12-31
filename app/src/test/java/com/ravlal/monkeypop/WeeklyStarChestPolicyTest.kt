package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.data.repository.MissionLevelDelta
import com.ravlal.monkeypop.data.repository.WeeklyStarChestPolicy
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.mission.WeeklyMissionGenerator
import com.ravlal.monkeypop.game.mission.WeeklyMissionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class WeeklyStarChestPolicyTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    @Test
    fun progressDeltaClampsToTargetAndIgnoresZeroOrNegative() {
        assertEquals(3, WeeklyStarChestPolicy.applyProgressDelta(0, 3, 45))
        assertEquals(3, WeeklyStarChestPolicy.applyProgressDelta(3, 0, 45))
        assertEquals(3, WeeklyStarChestPolicy.applyProgressDelta(3, -2, 45))
        assertEquals(45, WeeklyStarChestPolicy.applyProgressDelta(43, 5, 45))
    }

    @Test
    fun rollsOverCleanlyOnNewWeek() {
        val mondayWeek1 = 20_000L * DailyLoginPolicy.MILLIS_PER_DAY
        val week1 = WeeklyStarChestPolicy.weekKeyForEpochDay(20_000L)
        val statusSameWeek = WeeklyStarChestPolicy.evaluate(
            storedWeekKey = week1,
            storedStars = 20,
            storedClaimed = true,
            lastSeenWeekKey = week1,
            nowMillis = mondayWeek1,
            timeZone = utc
        )
        assertEquals(20, statusSameWeek.starsEarned)
        assertTrue(statusSameWeek.claimed)
        assertFalse(statusSameWeek.isReady)

        val nextWeekMillis = (20_000L + 7L) * DailyLoginPolicy.MILLIS_PER_DAY
        val statusNextWeek = WeeklyStarChestPolicy.evaluate(
            storedWeekKey = week1,
            storedStars = 20,
            storedClaimed = true,
            lastSeenWeekKey = week1,
            nowMillis = nextWeekMillis,
            timeZone = utc
        )
        assertEquals(0, statusNextWeek.starsEarned)
        assertFalse(statusNextWeek.claimed)
        assertFalse(statusNextWeek.clockTamperDetected)
    }

    @Test
    fun detectsClockRollbackWithoutResettingWeek() {
        val week2 = WeeklyStarChestPolicy.weekKeyForEpochDay(20_010L)
        val earlierWeekMillis = 20_000L * DailyLoginPolicy.MILLIS_PER_DAY
        val status = WeeklyStarChestPolicy.evaluate(
            storedWeekKey = week2,
            storedStars = 20,
            storedClaimed = false,
            lastSeenWeekKey = week2,
            nowMillis = earlierWeekMillis,
            timeZone = utc
        )
        assertTrue(status.clockTamperDetected)
        assertFalse(status.isReady)
    }

    @Test
    fun generatorCyclesAllEightKindsAndColorsDeterministically() {
        val kinds = (0L until 8L).map { WeeklyMissionGenerator.forWeek(it).kind }
        assertEquals(WeeklyMissionKind.entries.toSet(), kinds.toSet())

        val colorWeekA = WeeklyMissionGenerator.forWeek(7L)
        val colorWeekB = WeeklyMissionGenerator.forWeek(15L)
        assertEquals(WeeklyMissionKind.POP_COLOR_BUBBLES, colorWeekA.kind)
        assertNotNull(colorWeekA.color)
        assertNotEquals(colorWeekA.color, colorWeekB.color)
    }

    @Test
    fun reachNextLevelsKeepsTargetLevelLockedAcrossProgress() {
        val start = WeeklyMissionGenerator.forWeek(weekKey = 5L, currentLevel = 40, progressAlreadyMade = 0)
        val mid = WeeklyMissionGenerator.forWeek(weekKey = 5L, currentLevel = 45, progressAlreadyMade = 5)
        val done = WeeklyMissionGenerator.forWeek(weekKey = 5L, currentLevel = 52, progressAlreadyMade = 12)
        assertEquals(WeeklyMissionKind.REACH_NEXT_LEVELS, start.kind)
        assertEquals("Reach Level 52", start.title)
        assertEquals("Reach Level 52", mid.title)
        assertEquals("Reach Level 52", done.title)

        val exactCap = WeeklyMissionGenerator.forWeek(weekKey = 5L, currentLevel = 688, progressAlreadyMade = 0)
        assertEquals(WeeklyMissionKind.REACH_NEXT_LEVELS, exactCap.kind)
        assertEquals("Reach Level 700", exactCap.title)

        val pastCap = WeeklyMissionGenerator.forWeek(weekKey = 5L, currentLevel = 695, progressAlreadyMade = 0)
        assertEquals(WeeklyMissionKind.WIN_LEVELS, pastCap.kind)
        assertEquals("Win 12 Levels", pastCap.title)
        assertEquals(12, pastCap.target)
    }

    @Test
    fun computeDeltaCoversAllEightKindsAndPreventsReplayFarming() {
        val replayWin = MissionLevelDelta(
            bubblesPopped = 25,
            colorPops = mapOf(BubbleColor.RED to 12, BubbleColor.BLUE to 5),
            combos = 4,
            boostersUsed = 2,
            won = true,
            starsEarned = 3,
            firstClear = false,
            newStarsEarned = 0
        )
        val firstClearWin = replayWin.copy(firstClear = true, newStarsEarned = 2)
        val loss = replayWin.copy(won = false, firstClear = false, newStarsEarned = 0)

        val missions = (0L until 8L).associate {
            val m = WeeklyMissionGenerator.forWeek(it)
            m.kind to m
        }

        // Replay-proof kinds return 0 on non-improving replays
        assertEquals(0, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.EARN_STARS), replayWin))
        assertEquals(2, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.EARN_STARS), firstClearWin))
        assertEquals(0, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.REACH_NEXT_LEVELS), replayWin))
        assertEquals(1, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.REACH_NEXT_LEVELS), firstClearWin))

        // Remaining kinds
        assertEquals(25, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.POP_BUBBLES), loss))
        assertEquals(1, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.WIN_LEVELS), replayWin))
        assertEquals(0, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.WIN_LEVELS), loss))
        assertEquals(4, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.TRIGGER_COMBOS), loss))
        assertEquals(1, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.THREE_STAR_WINS), replayWin))
        assertEquals(0, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.THREE_STAR_WINS), loss))
        assertEquals(2, WeeklyStarChestPolicy.computeDelta(missions.getValue(WeeklyMissionKind.USE_BOOSTERS), loss))

        val colorMission = missions.getValue(WeeklyMissionKind.POP_COLOR_BUBBLES)
        val matchingColor = colorMission.color!!
        val colorDelta = replayWin.copy(colorPops = mapOf(matchingColor to 17))
        assertEquals(17, WeeklyStarChestPolicy.computeDelta(colorMission, colorDelta))
    }
}
