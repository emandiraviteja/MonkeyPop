package com.ravlal.monkeypop.services.share

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import java.text.NumberFormat
import java.util.Locale

/** Builds friendly challenge messages and opens Android's native share sheet. */
object ShareChallenge {
    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=com.ravlal.monkeypop"

    fun levelWinMessage(level: Int, score: Int, stars: Int): String {
        val safeLevel = level.coerceAtLeast(1)
        val safeScore = NumberFormat.getIntegerInstance(Locale.US).format(score.coerceAtLeast(0))
        val clampedStars = stars.coerceIn(0, 3)
        val headline = if (clampedStars == 3) {
            "I beat Level $safeLevel in MonkeyPop with 3 stars!"
        } else {
            "I beat Level $safeLevel in MonkeyPop!"
        }
        return "$headline Score: $safeScore. Can you beat me?\n$PLAY_STORE_URL"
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
        return "I've cleared $levels $levelLabel in MonkeyPop with $stars $starLabel$mastery. Think you can catch up?\n$PLAY_STORE_URL"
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
        shareText(context, levelWinMessage(level, score, stars), "Challenge Friends")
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
        shareText(
            context,
            profileMessage(completedLevels, totalStars, threeStarLevels),
            "Share Progress"
        )
    }

    private fun shareText(context: Context, message: String, chooserTitle: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Sharing unavailable", Toast.LENGTH_SHORT).show()
        } catch (_: SecurityException) {
            Toast.makeText(context, "Sharing unavailable", Toast.LENGTH_SHORT).show()
        }
    }
}
