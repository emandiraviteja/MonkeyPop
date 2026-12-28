package com.ravlal.monkeypop.services.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.ravlal.monkeypop.MainActivity
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy

class SmartNotificationWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {

    @SuppressLint("MissingPermission")
    override fun doWork(): Result {
        val context = applicationContext
        if (!SmartNotificationScheduler.isEffectivelyEnabled(context)) {
            SmartNotificationScheduler.cancelAll(context)
            return Result.success()
        }

        val nowMillis = System.currentTimeMillis()
        val snapshot = NotificationPreferences.readSnapshot(context)

        // Strict guard: never fire in quiet hours (22:00–08:00) or more than once per local day.
        if (!NotificationPolicy.canSendNow(nowMillis, snapshot.lastSentEpochDay)) {
            SmartNotificationScheduler.scheduleFromSnapshot(context, nowMillis)
            return Result.success()
        }

        val kind = inputData.getString(SmartNotificationScheduler.KEY_KIND)
            ?.let { runCatching { NotificationKind.valueOf(it) }.getOrNull() }
            ?: NotificationKind.DAILY_LOGIN

        postNotification(context, kind, snapshot.streakCount)

        val today = DailyLoginPolicy.localEpochDay(nowMillis)
        NotificationPreferences.recordNotificationSent(context, today, kind)
        SmartNotificationScheduler.scheduleFromSnapshot(context, nowMillis)
        return Result.success()
    }

    companion object {
        @SuppressLint("MissingPermission")
        private fun postNotification(
            context: Context,
            kind: NotificationKind,
            streakCount: Int
        ) {
            val (title, body) = buildCopy(kind, streakCount)

            SmartNotificationScheduler.ensureChannel(context)
            val targetAction = when (kind) {
                NotificationKind.DAILY_LOGIN -> MainActivity.ACTION_OPEN_DAILY_LOGIN
                NotificationKind.DAILY_WHEEL -> MainActivity.ACTION_OPEN_DAILY_WHEEL
                NotificationKind.COMEBACK -> MainActivity.ACTION_PLAY_LEVEL
            }
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                action = targetAction
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                kind.ordinal,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, SmartNotificationScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_monkeypop)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(context)
                    .notify(SmartNotificationScheduler.NOTIFICATION_ID, notification)
            }
        }

        private fun buildCopy(kind: NotificationKind, streakCount: Int): Pair<String, String> = when (kind) {
            NotificationKind.DAILY_LOGIN -> {
                if (streakCount > 0) {
                    "Keep Your $streakCount-Day Streak!" to "Claim today's Daily Login reward before it resets."
                } else {
                    "Daily Reward Waiting!" to "Open Monkey Pop to claim today's free Daily Login bonus."
                }
            }
            NotificationKind.DAILY_WHEEL ->
                "Free Spin Ready!" to "Your Daily Bonus Wheel is ready — spin for free rewards!"
            NotificationKind.COMEBACK ->
                "Miss Popping Bubbles?" to "The jungle misses you! Hop back into Monkey Pop for a quick level."
        }
    }
}
