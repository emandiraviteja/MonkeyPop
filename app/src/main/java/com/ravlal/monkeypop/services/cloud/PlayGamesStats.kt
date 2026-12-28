package com.ravlal.monkeypop.services.cloud

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Log
import android.widget.Toast
import androidx.core.graphics.createBitmap
import com.google.android.gms.common.images.ImageManager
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

    /** Single source of truth shared between Google Play Games achievements and in-app player rank titles. */
    data class LevelMilestone(
        val level: Int,
        val title: String,
        val achievementResId: Int
    )

    const val DEFAULT_PLAYER_TITLE = "Jungle Explorer"

    val LEVEL_MILESTONES: List<LevelMilestone> = listOf(
        LevelMilestone(1, "First Pop", R.string.achievement_first_pop),
        LevelMilestone(3, "Triple Threat", R.string.achievement_triple_threat),
        LevelMilestone(5, "Jungle Starter", R.string.achievement_jungle_starter),
        LevelMilestone(10, "Bubble Explorer", R.string.achievement_bubble_explorer),
        LevelMilestone(15, "Vine Jumper", R.string.achievement_vine_jumper),
        LevelMilestone(20, "Branch Runner", R.string.achievement_branch_runner),
        LevelMilestone(25, "Canopy Climber", R.string.achievement_canopy_climber),
        LevelMilestone(30, "Banana Seeker", R.string.achievement_banana_seeker),
        LevelMilestone(40, "Tropic Trailblazer", R.string.achievement_tropic_trailblazer),
        LevelMilestone(50, "Treehouse Master", R.string.achievement_treehouse_master),
        LevelMilestone(60, "Rainforest Hero", R.string.achievement_rainforest_hero),
        LevelMilestone(75, "River Crosser", R.string.achievement_river_crosser),
        LevelMilestone(100, "Jungle Legend", R.string.achievement_jungle_legend),
        LevelMilestone(150, "Canopy Champion", R.string.achievement_canopy_champion),
        LevelMilestone(200, "Banana Baron", R.string.achievement_banana_baron),
        LevelMilestone(300, "Temple Guardian", R.string.achievement_temple_guardian),
        LevelMilestone(500, "Halfway Sovereign", R.string.achievement_halfway_sovereign),
        LevelMilestone(750, "Emerald Monarch", R.string.achievement_emerald_monarch),
        LevelMilestone(1000, "Thousand Pop King", R.string.achievement_thousand_pop_king),
        LevelMilestone(2000, "Eternal Jungle Master", R.string.achievement_eternal_jungle_master)
    )

    /** Total-stars milestone achievements (threshold -> string resource ID, 0 -> 6,000 stars). */
    val STAR_ACHIEVEMENTS: List<Pair<Int, Int>> = listOf(
        50 to R.string.achievement_star_spark,
        150 to R.string.achievement_star_collector,
        500 to R.string.achievement_star_hunter,
        1000 to R.string.achievement_star_voyager,
        1300 to R.string.achievement_star_seeker,
        1600 to R.string.achievement_star_keeper,
        2000 to R.string.achievement_star_champion,
        3000 to R.string.achievement_star_sovereign,
        4000 to R.string.achievement_star_legend,
        5000 to R.string.achievement_star_titan,
        5500 to R.string.achievement_celestial_monarch,
        6000 to R.string.achievement_galaxy_of_stars
    )

    /** 3-star mastered level count achievements (threshold -> string resource ID, 0 -> 2,000 levels). */
    val THREE_STAR_ACHIEVEMENTS: List<Pair<Int, Int>> = listOf(
        10 to R.string.achievement_perfectionist,
        50 to R.string.achievement_precision_pro,
        100 to R.string.achievement_golden_touch,
        250 to R.string.achievement_flawless_climber,
        500 to R.string.achievement_master_of_stars,
        750 to R.string.achievement_crown_collector,
        1000 to R.string.achievement_triple_star_hero,
        1500 to R.string.achievement_unstoppable_ace,
        1800 to R.string.achievement_flawless_legend,
        2000 to R.string.achievement_supreme_perfection
    )

    /** Friendly display names matching the Play Console Star & 3-Star achievements. */
    private val STAR_ACHIEVEMENT_TITLES: Map<Int, String> = mapOf(
        50 to "Star Spark",
        150 to "Star Collector",
        500 to "Star Hunter",
        1000 to "Star Voyager",
        1300 to "Star Seeker",
        1600 to "Star Keeper",
        2000 to "Star Champion",
        3000 to "Star Sovereign",
        4000 to "Star Legend",
        5000 to "Star Titan",
        5500 to "Celestial Monarch",
        6000 to "Galaxy of Stars"
    )

    private val THREE_STAR_ACHIEVEMENT_TITLES: Map<Int, String> = mapOf(
        10 to "Perfectionist",
        50 to "Precision Pro",
        100 to "Golden Touch",
        250 to "Flawless Climber",
        500 to "Master of Stars",
        750 to "Crown Collector",
        1000 to "Triple Star Hero",
        1500 to "Unstoppable Ace",
        1800 to "Flawless Legend",
        2000 to "Supreme Perfection"
    )

    /** Upcoming star or 3-star badge goal shown as a compact hint inside the Profile dialog. */
    data class NextStarGoal(
        val title: String,
        val current: Int,
        val target: Int,
        val isThreeStarGoal: Boolean
    ) {
        val remaining: Int get() = (target - current).coerceAtLeast(0)
        val progress: Float
            get() = if (target > 0) (current.toFloat() / target.toFloat()).coerceIn(0f, 1f) else 1f
    }

    /**
     * Picks the closest upcoming Star or 3-Star mastery achievement (by completion ratio)
     * so players always see an achievable next target inside the Profile dialog.
     * Returns `null` once all star and 3-star achievements are reached.
     */
    fun nextStarGoal(totalStars: Int, threeStarLevels: Int): NextStarGoal? {
        val safeStars = totalStars.coerceAtLeast(0)
        val safeThreeStar = threeStarLevels.coerceAtLeast(0)
        val nextStar = STAR_ACHIEVEMENTS.firstOrNull { (target, _) -> safeStars < target }
            ?.let { (target, _) ->
                NextStarGoal(
                    title = STAR_ACHIEVEMENT_TITLES[target] ?: "$target Stars",
                    current = safeStars,
                    target = target,
                    isThreeStarGoal = false
                )
            }
        val nextThreeStar = THREE_STAR_ACHIEVEMENTS.firstOrNull { (target, _) -> safeThreeStar < target }
            ?.let { (target, _) ->
                NextStarGoal(
                    title = THREE_STAR_ACHIEVEMENT_TITLES[target] ?: "$target 3-Star",
                    current = safeThreeStar,
                    target = target,
                    isThreeStarGoal = true
                )
            }
        return when {
            nextStar == null -> nextThreeStar
            nextThreeStar == null -> nextStar
            nextThreeStar.progress > nextStar.progress -> nextThreeStar
            else -> nextStar
        }
    }

    /** Returns all achievement resource IDs earned for the given progression totals. */
    fun eligibleAchievementResIds(
        completedLevels: Int,
        totalStars: Int = 0,
        threeStarLevels: Int = 0
    ): List<Int> = buildList {
        LEVEL_MILESTONES.forEach { if (completedLevels >= it.level) add(it.achievementResId) }
        STAR_ACHIEVEMENTS.forEach { (target, resId) -> if (totalStars >= target) add(resId) }
        THREE_STAR_ACHIEVEMENTS.forEach { (target, resId) -> if (threeStarLevels >= target) add(resId) }
    }

    /** Play Games identity loaded from [com.google.android.gms.games.PlayersClient.getCurrentPlayer]. */
    data class GamerProfile(
        val displayName: String? = null,
        val avatarBitmap: Bitmap? = null
    )

    /** Returns the highest unlocked Play Games achievement title for [completedLevels]. */
    fun titleForCompletedLevels(completedLevels: Int): String =
        LEVEL_MILESTONES.lastOrNull { completedLevels >= it.level }?.title ?: DEFAULT_PLAYER_TITLE

    /**
     * Resolves the name displayed in the Profile card:
     * - Custom player name takes precedence when [hasCustomName] is true.
     * - Otherwise falls back to the signed-in Play Games [gamerDisplayName].
     * - Finally falls back to [savedName] (e.g., `"Player"`).
     */
    fun resolveDisplayPlayerName(
        savedName: String,
        hasCustomName: Boolean,
        gamerDisplayName: String?
    ): String {
        val cleanSaved = savedName.trim()
        if (hasCustomName && cleanSaved.isNotEmpty()) return cleanSaved
        val cleanGamer = gamerDisplayName?.trim()
        if (!cleanGamer.isNullOrEmpty()) return cleanGamer
        return cleanSaved
    }

    @Volatile
    private var lastSubmittedLevel: Int = 0

    @Volatile
    private var lastSubmittedTotalStars: Int = 0

    @Volatile
    private var lastSubmittedThreeStarLevels: Int = 0

    @Volatile
    private var unlockedThisSession: Set<Int> = emptySet()

    @Volatile
    private var cachedGamerProfile: GamerProfile? = null

    private val activeAvatarListeners = mutableSetOf<ImageManager.OnImageLoadedListener>()

    /**
     * Loads the signed-in player's Play Games display name and avatar bitmap.
     * Invokes [onLoaded] once with the name (immediately if cached) and again once the avatar
     * drawable resolves. Safe offline / when signed out.
     */
    fun loadCurrentPlayerProfile(activity: Activity, onLoaded: (GamerProfile) -> Unit) {
        cachedGamerProfile?.let { cached ->
            onLoaded(cached)
            if (cached.avatarBitmap != null) return
        }
        runCatching {
            PlayGames.getGamesSignInClient(activity).isAuthenticated
                .addOnSuccessListener { auth ->
                    if (!auth.isAuthenticated || activity.isFinishing || activity.isDestroyed) {
                        return@addOnSuccessListener
                    }
                    PlayGames.getPlayersClient(activity).currentPlayer
                        .addOnSuccessListener { player ->
                            if (activity.isFinishing || activity.isDestroyed) return@addOnSuccessListener
                            val displayName = player.displayName.trim().takeIf { it.isNotEmpty() }
                            val currentCached = cachedGamerProfile
                            val initial = GamerProfile(
                                displayName = displayName ?: currentCached?.displayName,
                                avatarBitmap = currentCached?.avatarBitmap
                            )
                            cachedGamerProfile = initial
                            onLoaded(initial)

                            val iconUri = player.iconImageUri ?: return@addOnSuccessListener
                            if (initial.avatarBitmap != null) return@addOnSuccessListener

                            val imageManager = ImageManager.create(activity.applicationContext)
                            lateinit var listener: ImageManager.OnImageLoadedListener
                            listener = ImageManager.OnImageLoadedListener { _, drawable, _ ->
                                activeAvatarListeners.remove(listener)
                                val bitmap = drawable?.toSafeAvatarBitmap() ?: return@OnImageLoadedListener
                                val updated = GamerProfile(
                                    displayName = cachedGamerProfile?.displayName ?: displayName,
                                    avatarBitmap = bitmap
                                )
                                cachedGamerProfile = updated
                                if (!activity.isFinishing && !activity.isDestroyed) {
                                    activity.runOnUiThread { onLoaded(updated) }
                                }
                            }
                            activeAvatarListeners.add(listener)
                            imageManager.loadImage(listener, iconUri)
                        }
                        .addOnFailureListener { error ->
                            Log.w(TAG, "Failed to load current Play Games player", error)
                        }
                }
                .addOnFailureListener { error ->
                    Log.w(TAG, "Auth check failed while loading Play Games player", error)
                }
        }.onFailure { error ->
            Log.w(TAG, "Could not load Play Games player profile", error)
        }
    }

    private fun Drawable.toSafeAvatarBitmap(): Bitmap? = runCatching {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            return@runCatching bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val size = 256
        val width = intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(size) ?: size
        val height = intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(size) ?: size
        val out = createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        setBounds(0, 0, width, height)
        draw(canvas)
        out
    }.onFailure { error ->
        Log.w(TAG, "Failed to convert Play Games avatar drawable to Bitmap", error)
    }.getOrNull()

    /**
     * Submits highest completed level and unlocks all eligible milestone, star, and 3-star
     * mastery achievements if signed in. Blank IDs in `games-ids.xml` are skipped safely until
     * created in Play Console.
     */
    fun submitHighestLevel(
        activity: Activity,
        completedLevels: Int,
        totalStars: Int = 0,
        threeStarLevels: Int = 0
    ) {
        if (completedLevels <= 0 && totalStars <= 0 && threeStarLevels <= 0) return
        val levelBoardId = activity.getString(R.string.leaderboard_highest_level)
        val starsBoardId = activity.getString(R.string.leaderboard_total_stars)
        val threeStarBoardId = activity.getString(R.string.leaderboard_three_star_levels)

        val shouldSubmitLevel = completedLevels > lastSubmittedLevel && levelBoardId.isNotBlank()
        val shouldSubmitStars = totalStars > lastSubmittedTotalStars && starsBoardId.isNotBlank()
        val shouldSubmitThreeStar = threeStarLevels > lastSubmittedThreeStarLevels && threeStarBoardId.isNotBlank()

        val pendingAchievements = eligibleAchievementResIds(
            completedLevels = completedLevels,
            totalStars = totalStars,
            threeStarLevels = threeStarLevels
        ).filter { resId -> resId !in unlockedThisSession }
            .filter { resId -> activity.getString(resId).isNotBlank() }

        if (!shouldSubmitLevel && !shouldSubmitStars && !shouldSubmitThreeStar && pendingAchievements.isEmpty()) {
            return
        }

        runCatching {
            PlayGames.getGamesSignInClient(activity).isAuthenticated
                .addOnSuccessListener { result ->
                    if (!result.isAuthenticated) return@addOnSuccessListener
                    val leaderboardsClient = PlayGames.getLeaderboardsClient(activity)
                    if (shouldSubmitLevel) {
                        leaderboardsClient.submitScore(levelBoardId, completedLevels.toLong())
                        lastSubmittedLevel = completedLevels
                    }
                    if (shouldSubmitStars) {
                        leaderboardsClient.submitScore(starsBoardId, totalStars.toLong())
                        lastSubmittedTotalStars = totalStars
                    }
                    if (shouldSubmitThreeStar) {
                        leaderboardsClient.submitScore(threeStarBoardId, threeStarLevels.toLong())
                        lastSubmittedThreeStarLevels = threeStarLevels
                    }
                    if (pendingAchievements.isNotEmpty()) {
                        val achievementsClient = PlayGames.getAchievementsClient(activity)
                        val newlySubmitted = mutableSetOf<Int>()
                        pendingAchievements.forEach { resId ->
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

    /**
     * Opens Google Play Games Leaderboards:
     * - Opens the multi-leaderboard picker (`allLeaderboardsIntent`) once 2+ leaderboards
     *   (Highest Level, Total Stars, 3-Star Levels) have IDs configured in `games-ids.xml`.
     * - Otherwise opens the single configured leaderboard directly.
     */
    @Suppress("DEPRECATION")
    fun openLeaderboard(activity: Activity) {
        val configuredIds = listOf(
            activity.getString(R.string.leaderboard_highest_level),
            activity.getString(R.string.leaderboard_total_stars),
            activity.getString(R.string.leaderboard_three_star_levels)
        ).filter { it.isNotBlank() }

        if (configuredIds.isEmpty()) {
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
                    val client = PlayGames.getLeaderboardsClient(activity)
                    val intentTask = if (configuredIds.size > 1) {
                        client.allLeaderboardsIntent
                    } else {
                        client.getLeaderboardIntent(configuredIds.first())
                    }
                    intentTask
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
