package com.ravlal.monkeypop.services.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.data.repository.WheelDailyPolicy
import java.util.concurrent.TimeUnit

object SmartNotificationScheduler {
    const val CHANNEL_ID = "monkeypop_reminders"
    const val UNIQUE_WORK_NAME = "monkeypop_smart_reminder"
    const val KEY_KIND = "notification_kind"
    const val NOTIFICATION_ID = 7001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Game Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle reminders for Daily Login, Daily Wheel, and comeback rewards."
        }
        manager.createNotificationChannel(channel)
    }

    fun hasOsPermission(context: Context): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun isEffectivelyEnabled(context: Context): Boolean =
        NotificationPreferences.isEnabled(context) && hasOsPermission(context)

    fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        NotificationPreferences.setEnabled(appContext, enabled)
        if (!enabled) {
            cancelAll(appContext)
        } else {
            ensureChannel(appContext)
        }
    }

    fun onAppOpened(context: Context, nowMillis: Long = System.currentTimeMillis()) {
        val appContext = context.applicationContext
        NotificationPreferences.recordAppOpened(appContext, nowMillis)
        runCatching {
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
        }
    }

    fun syncAndSchedule(
        context: Context,
        repository: UserProfileRepository,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val profile = repository.snapshot
        val wheelStatus = WheelDailyPolicy.evaluate(profile, nowMillis)
        val loginStatus = DailyLoginPolicy.evaluate(profile, nowMillis)

        NotificationPreferences.saveSnapshot(
            context = appContext,
            nowMillis = nowMillis,
            wheelAvailable = wheelStatus.freeSpinAvailable,
            loginAvailable = loginStatus.canClaimToday,
            streakCount = loginStatus.claimedCount,
            nextWheelResetMillis = nowMillis + wheelStatus.millisUntilReset,
            nextLoginResetMillis = nowMillis + loginStatus.millisUntilUnlockIfClaimed(nowMillis)
        )

        scheduleFromSnapshot(appContext, nowMillis)
    }

    fun scheduleFromSnapshot(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        if (!isEffectivelyEnabled(appContext)) {
            cancelAll(appContext)
            return
        }

        ensureChannel(appContext)
        val snapshot = NotificationPreferences.readSnapshot(appContext)
        val next = NotificationPolicy.pickNextNotification(nowMillis, snapshot)
        if (next == null) {
            WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }

        val safeTriggerAt = NotificationPolicy.enforceDailyCapAndQuietHours(
            maxOf(next.triggerAtMillis, nowMillis + NotificationPolicy.MIN_SCHEDULE_DELAY_MILLIS),
            snapshot.lastSentEpochDay
        )
        val delayMillis = (safeTriggerAt - nowMillis)
            .coerceAtLeast(NotificationPolicy.MIN_SCHEDULE_DELAY_MILLIS)

        val request = OneTimeWorkRequestBuilder<SmartNotificationWorker>()
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(KEY_KIND, next.kind.name)
                    .build()
            )
            .build()

        WorkManager.getInstance(appContext).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        runCatching {
            WorkManager.getInstance(appContext).cancelUniqueWork(UNIQUE_WORK_NAME)
            NotificationManagerCompat.from(appContext).cancel(NOTIFICATION_ID)
        }
    }

    private fun com.ravlal.monkeypop.data.repository.DailyLoginStatus.millisUntilUnlockIfClaimed(
        nowMillis: Long
    ): Long = if (canClaimToday) {
        DailyLoginPolicy.millisUntilNextLocalMidnight(effectiveToday, nowMillis)
    } else {
        millisUntilNextUnlock
    }
}
