package com.ravlal.monkeypop.services.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.ravlal.monkeypop.data.repository.DailyLoginPolicy
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.monkeypop.shop.Item
import java.text.NumberFormat
import java.util.Locale

/** Pure, testable once-per-day share reward policy with clock-rollback protection. */
object ShareRewardPolicy {
    fun canClaimToday(
        rawTodayEpochDay: Long,
        lastRewardEpochDay: Long,
        lastSeenEpochDay: Long
    ): Boolean {
        if (rawTodayEpochDay <= 0L) return false
        // Reject clock rollback against either the last seen day or last reward day.
        if (lastSeenEpochDay > 0L && rawTodayEpochDay < lastSeenEpochDay) return false
        if (lastRewardEpochDay > 0L && rawTodayEpochDay <= lastRewardEpochDay) return false
        return true
    }
}

/** Builds friendly challenge messages with Play Store referrer deep links and opens Android's share sheet. */
object ShareChallenge {
    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.ravlal.monkeypop"
    const val DAILY_SHARE_REWARD_COINS = 10

    private const val PREFS_NAME = "monkeypop_share_prefs"
    private const val KEY_LAST_REWARD_DAY = "last_reward_day"
    private const val KEY_LAST_SEEN_DAY = "last_seen_day"

    fun levelChallengeUrl(level: Int): String =
        "$PLAY_STORE_URL&referrer=level%3D${level.coerceAtLeast(1)}"

    fun profileShareUrl(): String =
        "$PLAY_STORE_URL&referrer=source%3Dprofile"

    fun levelWinMessage(level: Int, score: Int, stars: Int): String {
        val safeLevel = level.coerceAtLeast(1)
        val safeScore = NumberFormat.getIntegerInstance(Locale.US).format(score.coerceAtLeast(0))
        val clampedStars = stars.coerceIn(0, 3)
        val headline = if (clampedStars == 3) {
            "I beat Level $safeLevel in MonkeyPop with 3 stars!"
        } else {
            "I beat Level $safeLevel in MonkeyPop!"
        }
        return "$headline Score: $safeScore. Can you beat me?\n${levelChallengeUrl(safeLevel)}"
    }

    fun profileMessage(
        completedLevels: Int,
        totalStars: Int,
        threeStarLevels: Int
    ): String {
        val levels = completedLevels.coerceAtLeast(0)
        val stars = totalStars.coerceAtLeast(0)
        val levelLabel = if (levels == 1) "level" else "levels"
        val starLabel = if (stars == 1) "star" else "stars"
        val mastery = if (threeStarLevels > 0) " ($threeStarLevels 3-star)" else ""
        return "I've cleared $levels $levelLabel in MonkeyPop with $stars $starLabel$mastery. Think you can catch up?\n${profileShareUrl()}"
    }

    fun isDailyRewardAvailable(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawToday = DailyLoginPolicy.localEpochDay(nowMillis).coerceAtLeast(1L)
        val lastReward = prefs.getLong(KEY_LAST_REWARD_DAY, 0L)
        val lastSeen = prefs.getLong(KEY_LAST_SEEN_DAY, 0L)
        return ShareRewardPolicy.canClaimToday(rawToday, lastReward, lastSeen)
    }

    fun shareLevelWin(context: Context, level: Int, score: Int, stars: Int) {
        AnalyticsTracker.log(
            Event.SHARE_CLICKED,
            mapOf(
                Parameter.SOURCE to "win_dialog",
                Parameter.LEVEL to level.coerceAtLeast(1),
                Parameter.STARS to stars.coerceIn(0, 3),
            )
        )
        if (shareText(context, levelWinMessage(level, score, stars), "Challenge Friends")) {
            grantDailyRewardIfEligible(context)
        }
    }

    fun shareProfile(
        context: Context,
        completedLevels: Int,
        totalStars: Int,
        threeStarLevels: Int
    ) {
        AnalyticsTracker.log(
            Event.SHARE_CLICKED,
            mapOf(Parameter.SOURCE to "profile_dialog")
        )
        if (shareText(
                context,
                profileMessage(completedLevels, totalStars, threeStarLevels),
                "Share Progress"
            )
        ) {
            grantDailyRewardIfEligible(context)
        }
    }

    private fun grantDailyRewardIfEligible(context: Context) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawToday = DailyLoginPolicy.localEpochDay(System.currentTimeMillis()).coerceAtLeast(1L)
        val lastReward = prefs.getLong(KEY_LAST_REWARD_DAY, 0L)
        val lastSeen = prefs.getLong(KEY_LAST_SEEN_DAY, 0L)
        val nextSeen = maxOf(lastSeen, rawToday)

        if (!ShareRewardPolicy.canClaimToday(rawToday, lastReward, lastSeen)) {
            if (nextSeen != lastSeen) {
                prefs.edit().putLong(KEY_LAST_SEEN_DAY, nextSeen).apply()
            }
            return
        }

        // Optimistically lock today's claim before launching the durable transaction to block rapid double-taps.
        prefs.edit()
            .putLong(KEY_LAST_REWARD_DAY, rawToday)
            .putLong(KEY_LAST_SEEN_DAY, nextSeen)
            .apply()

        val repo = runCatching { UserProfileRepository.getInstance(appContext) }.getOrNull() ?: run {
            prefs.edit().putLong(KEY_LAST_REWARD_DAY, lastReward).apply()
            return
        }

        repo.enqueueDurableItemTransaction(
            name = Item.COIN,
            delta = DAILY_SHARE_REWARD_COINS,
            transactionId = "daily-share-$rawToday",
            operation = "share_reward"
        ) { committed ->
            if (committed) {
                Toast.makeText(
                    appContext,
                    "+$DAILY_SHARE_REWARD_COINS Bananas for sharing!",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                // Roll back so the player can try again later if storage failed.
                prefs.edit().putLong(KEY_LAST_REWARD_DAY, lastReward).apply()
            }
        }
    }

    private fun shareText(context: Context, message: String, chooserTitle: String): Boolean {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(chooser)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Sharing unavailable", Toast.LENGTH_SHORT).show()
            false
        } catch (_: SecurityException) {
            Toast.makeText(context, "Sharing unavailable", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
