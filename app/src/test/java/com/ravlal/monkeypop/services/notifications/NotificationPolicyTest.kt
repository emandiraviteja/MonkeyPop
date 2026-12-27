package com.ravlal.monkeypop.services.notifications

import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class NotificationPolicyTest {

    private val utc = TimeZone.getTimeZone("UTC")
    private val baseDay = 20_800L // arbitrary fixed epoch day

    private fun at(day: Long, hour: Int, minute: Int = 0): Long =
        NotificationPolicy.localTimeMillis(day, hour, minute, utc)

    private fun hourOf(millis: Long): Int =
        Calendar.getInstance(utc).apply { timeInMillis = millis }.get(Calendar.HOUR_OF_DAY)

    private fun dayOf(millis: Long): Long =
        DailyLoginPolicy.localEpochDay(millis, utc)

    @Test
    fun adjustForQuietHours_shiftsLateNightAndEarlyMorningToNineAm() {
        val lateNight = at(baseDay, 22, 15)
        val shiftedLate = NotificationPolicy.adjustForQuietHours(lateNight, utc)
        assertEquals(baseDay + 1L, dayOf(shiftedLate))
        assertEquals(9, hourOf(shiftedLate))

        val earlyMorning = at(baseDay, 3, 30)
        val shiftedEarly = NotificationPolicy.adjustForQuietHours(earlyMorning, utc)
        assertEquals(baseDay, dayOf(shiftedEarly))
        assertEquals(9, hourOf(shiftedEarly))

        val midday = at(baseDay, 14, 0)
        assertEquals(midday, NotificationPolicy.adjustForQuietHours(midday, utc))
    }

    @Test
    fun adjustForQuietHours_respectsBoundaries() {
        assertFalse(NotificationPolicy.isInQuietHours(at(baseDay, 8, 0), utc))
        assertFalse(NotificationPolicy.isInQuietHours(at(baseDay, 21, 59), utc))
        assertTrue(NotificationPolicy.isInQuietHours(at(baseDay, 22, 0), utc))
        assertTrue(NotificationPolicy.isInQuietHours(at(baseDay, 7, 59), utc))
    }

    @Test
    fun canSendNow_enforcesOnePerDayAndQuietHours() {
        assertTrue(NotificationPolicy.canSendNow(at(baseDay, 10, 0), baseDay - 1L, utc))
        assertFalse(NotificationPolicy.canSendNow(at(baseDay, 10, 0), baseDay, utc))
        assertFalse(NotificationPolicy.canSendNow(at(baseDay, 23, 0), baseDay - 1L, utc))
        assertFalse(NotificationPolicy.canSendNow(at(baseDay, 6, 30), baseDay - 1L, utc))
    }

    @Test
    fun pickNextNotification_stageOnePrefersDailyLoginOrWheel() {
        val now = at(baseDay, 16, 0)
        val loginSnap = NotificationSnapshot(
            lastOpenedMillis = now,
            lastSentEpochDay = baseDay - 1L,
            sentSinceLastOpen = false,
            lastSentKind = null,
            wheelAvailableOnClose = true,
            loginAvailableOnClose = true,
            streakCount = 3,
            nextWheelResetMillis = at(baseDay + 1L, 0, 0),
            nextLoginResetMillis = at(baseDay + 1L, 0, 0)
        )
        val loginNext = NotificationPolicy.pickNextNotification(now, loginSnap, utc)
        assertNotNull(loginNext)
        assertEquals(NotificationKind.DAILY_LOGIN, loginNext!!.kind)
        assertEquals(baseDay + 1L, dayOf(loginNext.triggerAtMillis))
        assertEquals(9, hourOf(loginNext.triggerAtMillis))

        val wheelSnap = loginSnap.copy(loginAvailableOnClose = false, streakCount = 0)
        val wheelNext = NotificationPolicy.pickNextNotification(now, wheelSnap, utc)
        assertNotNull(wheelNext)
        assertEquals(NotificationKind.DAILY_WHEEL, wheelNext!!.kind)
        assertEquals(baseDay + 1L, dayOf(wheelNext.triggerAtMillis))
        assertEquals(9, hourOf(wheelNext.triggerAtMillis))
    }

    @Test
    fun pickNextNotification_stageTwoSchedulesSingleComebackAfter48hThenStops() {
        val lastOpen = at(baseDay, 23, 0) // 11 PM on baseDay -> +48h is 11 PM on baseDay+2 -> shifts to 9 AM baseDay+3
        val afterStageOne = at(baseDay + 1L, 9, 0)
        val stageTwoSnap = NotificationSnapshot(
            lastOpenedMillis = lastOpen,
            lastSentEpochDay = baseDay + 1L,
            sentSinceLastOpen = true,
            lastSentKind = NotificationKind.DAILY_LOGIN,
            wheelAvailableOnClose = false,
            loginAvailableOnClose = false,
            streakCount = 2,
            nextWheelResetMillis = at(baseDay + 2L, 0, 0),
            nextLoginResetMillis = at(baseDay + 2L, 0, 0)
        )
        val comeback = NotificationPolicy.pickNextNotification(afterStageOne, stageTwoSnap, utc)
        assertNotNull(comeback)
        assertEquals(NotificationKind.COMEBACK, comeback!!.kind)
        assertEquals(baseDay + 3L, dayOf(comeback.triggerAtMillis))
        assertEquals(9, hourOf(comeback.triggerAtMillis))

        val doneSnap = stageTwoSnap.copy(
            lastSentEpochDay = baseDay + 3L,
            lastSentKind = NotificationKind.COMEBACK
        )
        assertNull(NotificationPolicy.pickNextNotification(at(baseDay + 3L, 9, 0), doneSnap, utc))
    }

    @Test
    fun enforceDailyCap_pushesSameDayCandidateToNextMorning() {
        val laterToday = at(baseDay, 18, 0)
        val enforced = NotificationPolicy.enforceDailyCapAndQuietHours(laterToday, baseDay, utc)
        assertEquals(baseDay + 1L, dayOf(enforced))
        assertEquals(9, hourOf(enforced))
    }

    @Test
    fun quietHours_neverReturnsTimestampIn2200To0759Window() {
        for (hour in 0..23) {
            for (minute in listOf(0, 30, 59)) {
                val candidate = at(baseDay, hour, minute)
                val adjusted = NotificationPolicy.adjustForQuietHours(candidate, utc)
                assertFalse(
                    "Adjusted time for %02d:%02d landed in quiet hours".format(hour, minute),
                    NotificationPolicy.isInQuietHours(adjusted, utc)
                )
                if (hour >= 22) {
                    assertEquals(baseDay + 1L, dayOf(adjusted))
                    assertEquals(9, hourOf(adjusted))
                } else if (hour < 8) {
                    assertEquals(baseDay, dayOf(adjusted))
                    assertEquals(9, hourOf(adjusted))
                } else {
                    assertEquals(candidate, adjusted)
                }
            }
        }
    }
}
