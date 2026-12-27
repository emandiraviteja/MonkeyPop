package com.ravlal.monkeypop.services.cloud

import android.app.Activity
import android.util.Log
import android.widget.Toast
import com.google.android.gms.games.PlayGames
import com.ravlal.monkeypop.R

/**
 * Helper for Google Play Games Leaderboards and Achievements UI/score submission.
 * Fails gracefully when the player is signed out or Play Games is unavailable.
 */
object PlayGamesStats {
    private const val TAG = "PlayGamesStats"
    private const val RC_LEADERBOARD = 9001
    private const val RC_ACHIEVEMENTS = 9002

    private val LEVEL_ACHIEVEMENTS: List<Pair<Int, Int>> = listOf(
        1 to R.string.achievement_first_pop,
        3 to R.string.achievement_triple_threat,
        5 to R.string.achievement_jungle_starter,
        10 to R.string.achievement_bubble_explorer,
        15 to R.string.achievement_vine_jumper,
        20 to R.string.achievement_branch_runner,
        25 to R.string.achievement_canopy_climber,
        30 to R.string.achievement_banana_seeker,
        40 to R.string.achievement_tropic_trailblazer,
        50 to R.string.achievement_treehouse_master,
        60 to R.string.achievement_rainforest_hero,
        75 to R.string.achievement_river_crosser,
        100 to R.string.achievement_jungle_legend,
        150 to R.string.achievement_canopy_champion,
        200 to R.string.achievement_banana_baron,
        300 to R.string.achievement_temple_guardian,
        500 to R.string.achievement_halfway_sovereign,
        750 to R.string.achievement_emerald_monarch,
        1000 to R.string.achievement_thousand_pop_king,
        2000 to R.string.achievement_eternal_jungle_master
    )

    @Volatile
    private var lastSubmittedLevel: Int = 0

    @Volatile
    private var unlockedThisSession: Set<Int> = emptySet()

    /** Submits highest completed level and unlocks all eligible milestone achievements if signed in. */
    fun submitHighestLevel(activity: Activity, completedLevels: Int) {
        if (completedLevels <= 0) return
        val leaderboardId = activity.getString(R.string.leaderboard_highest_level)
        val pendingAchievements = LEVEL_ACHIEVEMENTS
            .filter { (target, resId) -> completedLevels >= target && resId !in unlockedThisSession }
        if (completedLevels <= lastSubmittedLevel && pendingAchievements.isEmpty()) return

        runCatching {
            PlayGames.getGamesSignInClient(activity).isAuthenticated
                .addOnSuccessListener { result ->
                    if (!result.isAuthenticated) return@addOnSuccessListener
                    if (completedLevels > lastSubmittedLevel && leaderboardId.isNotBlank()) {
                        PlayGames.getLeaderboardsClient(activity)
                            .submitScore(leaderboardId, completedLevels.toLong())
                        lastSubmittedLevel = completedLevels
                    }
                    if (pendingAchievements.isNotEmpty()) {
                        val achievementsClient = PlayGames.getAchievementsClient(activity)
                        val newlySubmitted = mutableSetOf<Int>()
                        pendingAchievements.forEach { (_, resId) ->
                            val id = activity.getString(resId)
                            if (id.isNotBlank()) {
                                achievementsClient.unlock(id)
                                newlySubmitted += resId
                            }
                        }
                        if (newlySubmitted.isNotEmpty()) {
                            unlockedThisSession = unlockedThisSession + newlySubmitted
                        }
                    }
                }
                .addOnFailureListener { error ->
                    Log.w(TAG, "Auth check failed before leaderboard/achievement submit", error)
                }
        }.onFailure { error ->
            Log.w(TAG, "Could not submit leaderboard/achievements", error)
        }
    }

    /** Opens the official Google Play Games "Highest Level" leaderboard screen. */
    @Suppress("DEPRECATION")
    fun openLeaderboard(activity: Activity) {
        val leaderboardId = activity.getString(R.string.leaderboard_highest_level)
        if (leaderboardId.isBlank()) {
            Toast.makeText(activity, "High Scores coming soon", Toast.LENGTH_SHORT).show()
            return
        }
        runCatching {
            PlayGames.getGamesSignInClient(activity).isAuthenticated
                .addOnSuccessListener { result ->
                    if (!result.isAuthenticated) {
                        Toast.makeText(activity, "Sign in via Profile to view High Scores", Toast.LENGTH_SHORT).show()
                        return@addOnSuccessListener
                    }
                    PlayGames.getLeaderboardsClient(activity)
                        .getLeaderboardIntent(leaderboardId)
                        .addOnSuccessListener { intent ->
                            runCatching { activity.startActivityForResult(intent, RC_LEADERBOARD) }
                                .onFailure { Toast.makeText(activity, "Could not open High Scores", Toast.LENGTH_SHORT).show() }
                        }
                        .addOnFailureListener { error ->
                            Log.w(TAG, "Failed to open leaderboard intent", error)
                            Toast.makeText(activity, "Could not open High Scores", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    Toast.makeText(activity, "Sign in via Profile to view High Scores", Toast.LENGTH_SHORT).show()
                }
        }.onFailure {
            Toast.makeText(activity, "Could not open High Scores", Toast.LENGTH_SHORT).show()
        }
    }

    /** Opens the official Google Play Games Achievements ("Medals") screen. */
    @Suppress("DEPRECATION")
    fun openAchievements(activity: Activity) {
        runCatching {
            PlayGames.getGamesSignInClient(activity).isAuthenticated
                .addOnSuccessListener { result ->
                    if (!result.isAuthenticated) {
                        Toast.makeText(activity, "Sign in via Profile to view Medals", Toast.LENGTH_SHORT).show()
                        return@addOnSuccessListener
                    }
                    PlayGames.getAchievementsClient(activity)
                        .achievementsIntent
                        .addOnSuccessListener { intent ->
                            runCatching { activity.startActivityForResult(intent, RC_ACHIEVEMENTS) }
                                .onFailure { Toast.makeText(activity, "Could not open Medals", Toast.LENGTH_SHORT).show() }
                        }
                        .addOnFailureListener { error ->
                            Log.w(TAG, "Failed to open achievements intent", error)
                            Toast.makeText(activity, "Could not open Medals", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener {
                    Toast.makeText(activity, "Sign in via Profile to view Medals", Toast.LENGTH_SHORT).show()
                }
        }.onFailure {
            Toast.makeText(activity, "Could not open Medals", Toast.LENGTH_SHORT).show()
        }
    }
}
