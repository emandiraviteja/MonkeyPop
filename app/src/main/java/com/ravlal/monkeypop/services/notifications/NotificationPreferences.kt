package com.ravlal.monkeypop.services.notifications

import android.content.Context
import android.content.SharedPreferences

/**
 * Lightweight SharedPreferences store for Smart Local Push Notifications.
 * Avoids Room schema migrations and lets [SmartNotificationWorker] run safely
 * in the background without opening the encrypted SQLCipher profile database.
 */
object NotificationPreferences {
    private const val PREFS_NAME = "smart_notifications_prefs"

    private const val KEY_ENABLED = "enabled"
    private const val KEY_PROMPTED = "prompted"
    private const val KEY_LAST_OPENED_MS = "last_opened_ms"
    private const val KEY_LAST_SENT_EPOCH_DAY = "last_sent_epoch_day"
    private const val KEY_SENT_SINCE_LAST_OPEN = "sent_since_last_open"
    private const val KEY_LAST_SENT_KIND = "last_sent_kind"
    private const val KEY_WHEEL_AVAILABLE_ON_CLOSE = "wheel_available_on_close"
    private const val KEY_LOGIN_AVAILABLE_ON_CLOSE = "login_available_on_close"
    private const val KEY_STREAK_COUNT = "streak_count"
    private const val KEY_NEXT_WHEEL_RESET_MS = "next_wheel_reset_ms"
    private const val KEY_NEXT_LOGIN_RESET_MS = "next_login_reset_ms"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun hasPrompted(context: Context): Boolean = prefs(context).getBoolean(KEY_PROMPTED, false)

    fun markPrompted(context: Context) {
        prefs(context).edit().putBoolean(KEY_PROMPTED, true).apply()
    }

    fun recordAppOpened(context: Context, nowMillis: Long) {
        prefs(context).edit()
            .putLong(KEY_LAST_OPENED_MS, nowMillis)
            .putBoolean(KEY_SENT_SINCE_LAST_OPEN, false)
            .apply()
    }

    fun saveSnapshot(
        context: Context,
        nowMillis: Long,
        wheelAvailable: Boolean,
        loginAvailable: Boolean,
        streakCount: Int,
        nextWheelResetMillis: Long,
        nextLoginResetMillis: Long
    ) {
        prefs(context).edit()
            .putLong(KEY_LAST_OPENED_MS, nowMillis)
            .putBoolean(KEY_WHEEL_AVAILABLE_ON_CLOSE, wheelAvailable)
            .putBoolean(KEY_LOGIN_AVAILABLE_ON_CLOSE, loginAvailable)
            .putInt(KEY_STREAK_COUNT, streakCount.coerceAtLeast(0))
            .putLong(KEY_NEXT_WHEEL_RESET_MS, nextWheelResetMillis)
            .putLong(KEY_NEXT_LOGIN_RESET_MS, nextLoginResetMillis)
            .putBoolean(KEY_SENT_SINCE_LAST_OPEN, false)
            .apply()
    }

    fun recordNotificationSent(
        context: Context,
        epochDay: Long,
        kind: NotificationKind
    ) {
        prefs(context).edit()
            .putLong(KEY_LAST_SENT_EPOCH_DAY, epochDay)
            .putBoolean(KEY_SENT_SINCE_LAST_OPEN, true)
            .putString(KEY_LAST_SENT_KIND, kind.name)
            .apply()
    }

    fun readSnapshot(context: Context): NotificationSnapshot {
        val p = prefs(context)
        val kindName = p.getString(KEY_LAST_SENT_KIND, null)
        val lastKind = kindName?.let { runCatching { NotificationKind.valueOf(it) }.getOrNull() }
        return NotificationSnapshot(
            lastOpenedMillis = p.getLong(KEY_LAST_OPENED_MS, 0L),
            lastSentEpochDay = p.getLong(KEY_LAST_SENT_EPOCH_DAY, 0L),
            sentSinceLastOpen = p.getBoolean(KEY_SENT_SINCE_LAST_OPEN, false),
            lastSentKind = lastKind,
            wheelAvailableOnClose = p.getBoolean(KEY_WHEEL_AVAILABLE_ON_CLOSE, true),
            loginAvailableOnClose = p.getBoolean(KEY_LOGIN_AVAILABLE_ON_CLOSE, true),
            streakCount = p.getInt(KEY_STREAK_COUNT, 0),
            nextWheelResetMillis = p.getLong(KEY_NEXT_WHEEL_RESET_MS, 0L),
            nextLoginResetMillis = p.getLong(KEY_NEXT_LOGIN_RESET_MS, 0L)
        )
    }
}
