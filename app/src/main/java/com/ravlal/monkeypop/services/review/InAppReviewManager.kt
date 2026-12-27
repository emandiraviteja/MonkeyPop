package com.ravlal.monkeypop.services.review

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * End-to-end Google Play In-App Review helper + manual Play Store listing fallback.
 *
 * Always fails silently on automatic prompts (offline / sideloaded / quota / already rated),
 * and never gates or incentivizes ratings per Google Play policy.
 */
object InAppReviewManager {
    private const val TAG = "InAppReviewManager"
    private const val PREFS_NAME = "prefs_in_app_review"
    private const val KEY_ATTEMPTS = "review_attempts"
    private const val KEY_LAST_LEVEL = "review_last_level"
    private const val KEY_LAST_AT_MS = "review_last_at_ms"

    /**
     * Checks local cooldown/milestone rules and, if eligible, quietly requests and launches
     * Google Play's in-app review sheet. Safe to call after a 3-star win dialog displays.
     */
    fun maybeRequestReview(activity: Activity, level: Int, stars: Int) {
        if (activity.isFinishing || activity.isDestroyed) return
        val prefs = activity.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val attempts = prefs.getInt(KEY_ATTEMPTS, 0)
        val lastLevel = prefs.getInt(KEY_LAST_LEVEL, 0)
        val lastAtMs = prefs.getLong(KEY_LAST_AT_MS, 0L)
        val nowMs = System.currentTimeMillis()

        if (!ReviewPolicy.shouldPrompt(level, stars, attempts, lastLevel, lastAtMs, nowMs)) {
            return
        }

        // Persist before calling Play so unexpected failures/exits cannot re-spam on next win.
        prefs.edit()
            .putInt(KEY_ATTEMPTS, attempts + 1)
            .putInt(KEY_LAST_LEVEL, level)
            .putLong(KEY_LAST_AT_MS, nowMs)
            .apply()

        try {
            val manager = ReviewManagerFactory.create(activity.applicationContext)
            manager.requestReviewFlow().addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Log.d(TAG, "requestReviewFlow skipped: ${task.exception?.javaClass?.simpleName}")
                    return@addOnCompleteListener
                }
                if (activity.isFinishing || activity.isDestroyed) return@addOnCompleteListener
                val reviewInfo = task.result ?: return@addOnCompleteListener
                try {
                    manager.launchReviewFlow(activity, reviewInfo).addOnCompleteListener {
                        Log.d(TAG, "launchReviewFlow completed (outcome intentionally opaque)")
                    }
                } catch (e: Exception) {
                    Log.d(TAG, "launchReviewFlow failed: ${e.message}")
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "ReviewManager unavailable: ${e.message}")
        }
    }

    /** Manual fallback for Settings → Rate Us (works even if user already rated or hit quota). */
    fun openPlayStoreListing(context: Context) {
        val pkg = context.packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse(ReviewPolicy.marketUri(pkg))).apply {
            setPackage("com.android.vending")
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
            return
        } catch (_: ActivityNotFoundException) {
            // Fall through to HTTPS Play Store link
        } catch (_: Exception) {
            // Fall through to HTTPS Play Store link
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(ReviewPolicy.webStoreUri(pkg))).apply {
            if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(webIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "Could not open Play Store", Toast.LENGTH_SHORT).show()
        }
    }
}
