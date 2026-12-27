package com.ravlal.monkeypop.services.notifications

import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import java.util.Calendar
import java.util.TimeZone

enum class NotificationKind {
    DAILY_LOGIN,
    DAILY_WHEEL,
    COMEBACK
}

data class ScheduledNotification(
    val kind: NotificationKind,
    val triggerAtMillis: Long
)

data class NotificationSnapshot(
    val lastOpenedMillis: Long,
    val lastSentEpochDay: Long,
    val sentSinceLastOpen: Boolean,
    val lastSentKind: NotificationKind?,
    val wheelAvailableOnClose: Boolean,
    val loginAvailableOnClose: Boolean,
    val streakCount: Int,
    val nextWheelResetMillis: Long,
    val nextLoginResetMillis: Long
)

/**
 * Pure, testable scheduling policy for Smart Local Push Notifications.
 *
 * Guarantees:
 * - Quiet hours guard: never fires between 22:00 and 07:59 local time; shifts to 09:00 AM.
 * - Frequency cap: at most 1 notification per local calendar day.
 * - Anti-spam: while the user stays away, fires at most 1 daily reward reminder
 *   (Daily Login/Streak or Daily Wheel) followed by 1 48h Comeback Nudge.
 */
object NotificationPolicy {
    const val QUIET_START_HOUR = 22
    const val QUIET_END_HOUR = 8
    const val SHIFT_TARGET_HOUR = 9
    const val COMEBACK_DELAY_MILLIS = 48L * 60L * 60L * 1000L
    const val MIN_SCHEDULE_DELAY_MILLIS = 60_000L

    fun isInQuietHours(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val hour = Calendar.getInstance(timeZone).apply {
            timeInMillis = epochMillis
        }.get(Calendar.HOUR_OF_DAY)
        return hour >= QUIET_START_HOUR || hour < QUIET_END_HOUR
    }

    /**
     * Shifts any timestamp falling inside [22:00, 08:00) local time to 09:00 AM local time
     * (next morning if >= 22:00, same morning if < 08:00). Daytime timestamps pass unchanged.
     */
    fun adjustForQuietHours(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val epochDay = DailyLoginPolicy.localEpochDay(epochMillis, timeZone)
        return when {
            hour >= QUIET_START_HOUR -> localTimeMillis(epochDay + 1L, SHIFT_TARGET_HOUR, 0, timeZone)
            hour < QUIET_END_HOUR -> localTimeMillis(epochDay, SHIFT_TARGET_HOUR, 0, timeZone)
            else -> epochMillis
        }
    }

    fun canSendNow(
        nowMillis: Long,
        lastSentEpochDay: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Boolean {
        val today = DailyLoginPolicy.localEpochDay(nowMillis, timeZone)
        return lastSentEpochDay != today && !isInQuietHours(nowMillis, timeZone)
    }

    /**
     * Returns the next allowed timestamp respecting both the max-1-per-day cap
     * and the 22:00–08:00 quiet-hours guard.
     */
    fun enforceDailyCapAndQuietHours(
        candidateMillis: Long,
        lastSentEpochDay: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        var adjusted = adjustForQuietHours(candidateMillis, timeZone)
        val candidateDay = DailyLoginPolicy.localEpochDay(adjusted, timeZone)
        if (lastSentEpochDay > 0L && candidateDay <= lastSentEpochDay) {
            adjusted = localTimeMillis(lastSentEpochDay + 1L, SHIFT_TARGET_HOUR, 0, timeZone)
        }
        return adjusted
    }

    fun pickNextNotification(
        nowMillis: Long,
        snapshot: NotificationSnapshot,
        timeZone: TimeZone = TimeZone.getDefault()
    ): ScheduledNotification? {
        val baseOpen = if (snapshot.lastOpenedMillis > 0L) snapshot.lastOpenedMillis else nowMillis
        val today = DailyLoginPolicy.localEpochDay(nowMillis, timeZone)
        val tomorrowMorning = localTimeMillis(today + 1L, SHIFT_TARGET_HOUR, 0, timeZone)

        // Stage 2: Already sent one reminder since the user last left → schedule a single 48h comeback nudge.
        if (snapshot.sentSinceLastOpen) {
            if (snapshot.lastSentKind == NotificationKind.COMEBACK) {
                return null
            }
            val rawComeback = maxOf(baseOpen + COMEBACK_DELAY_MILLIS, nowMillis + MIN_SCHEDULE_DELAY_MILLIS)
            val triggerAt = enforceDailyCapAndQuietHours(rawComeback, snapshot.lastSentEpochDay, timeZone)
            return ScheduledNotification(NotificationKind.COMEBACK, triggerAt)
        }

        // Stage 1: First reminder after leaving → pick Daily Login / Streak or Daily Wheel.
        val wheelCandidateRaw = if (snapshot.wheelAvailableOnClose) {
            tomorrowMorning
        } else if (snapshot.nextWheelResetMillis > nowMillis) {
            snapshot.nextWheelResetMillis
        } else {
            tomorrowMorning
        }

        val loginCandidateRaw = if (snapshot.loginAvailableOnClose) {
            tomorrowMorning
        } else if (snapshot.nextLoginResetMillis > nowMillis) {
            snapshot.nextLoginResetMillis
        } else {
            tomorrowMorning
        }

        val wheelAt = enforceDailyCapAndQuietHours(
            maxOf(wheelCandidateRaw, nowMillis + MIN_SCHEDULE_DELAY_MILLIS),
            snapshot.lastSentEpochDay,
            timeZone
        )
        val loginAt = enforceDailyCapAndQuietHours(
            maxOf(loginCandidateRaw, nowMillis + MIN_SCHEDULE_DELAY_MILLIS),
            snapshot.lastSentEpochDay,
            timeZone
        )

        // Prefer Daily Login when it fires at the same or earlier time (especially to protect streaks).
        return when {
            loginAt <= wheelAt && (snapshot.loginAvailableOnClose || snapshot.streakCount > 0 || loginAt < wheelAt) ->
                ScheduledNotification(NotificationKind.DAILY_LOGIN, loginAt)
            else ->
                ScheduledNotification(NotificationKind.DAILY_WHEEL, wheelAt)
        }
    }

    internal fun localTimeMillis(
        localEpochDay: Long,
        hourOfDay: Int,
        minute: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val midnight = DailyLoginPolicy.localMidnightMillis(localEpochDay, timeZone)
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = midnight
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
