package com.ravlal.monkeypop.services.update

import android.content.Context
import androidx.core.content.edit
import com.ravlal.monkeypop.BuildConfig
import com.ravlal.monkeypop.data.local.UserProfileEntity

/** Accent badge icon displayed beside each changelog item in the What's New dialog. */
enum class ReleaseNoteIcon {
    TROPHY,
    MEDAL,
    STAR,
    UPDATE,
    SPARKLE
}

/** Single user-facing changelog item rendered inside the What's New dialog. */
data class ReleaseNoteItem(
    val icon: ReleaseNoteIcon,
    val title: String,
    val description: String
)

/** Version-scoped release notes bundle. */
data class ReleaseNotes(
    val versionCode: Int,
    val versionName: String,
    val items: List<ReleaseNoteItem>
)

/**
 * Pure policy deciding whether to display the "What's New" dialog on startup.
 *
 * - Fresh installs (`lastSeenVersionCode == 0` with no prior progress) save the current
 *   version silently and never interrupt brand-new players.
 * - Existing players upgrading from v12 (before `last_seen_version_code` existed) see
 *   v13's changelog once.
 * - All future upgrades (`currentVersionCode > lastSeenVersionCode`) see the dialog once.
 */
internal object WhatsNewPolicy {
    fun shouldShow(
        lastSeenVersionCode: Int,
        currentVersionCode: Int,
        hasExistingPlayerData: Boolean
    ): Boolean {
        if (currentVersionCode <= 0) return false
        if (lastSeenVersionCode == currentVersionCode) return false
        if (lastSeenVersionCode == 0) return hasExistingPlayerData
        return currentVersionCode > lastSeenVersionCode
    }

    fun hasExistingPlayerData(profile: UserProfileEntity): Boolean =
        profile.completedLevels > 0 ||
            profile.totalStars > 0 ||
            profile.totalScore > 0L ||
            profile.profileNameSet
}

/**
 * Curated player-facing release notes indexed by `versionCode`.
 * Add a new entry here whenever bumping `versionCode` in `app/build.gradle`.
 */
object ReleaseNotesCatalog {
    private val notesByVersion: Map<Int, List<ReleaseNoteItem>> = mapOf(
        20 to listOf(
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.SPARKLE,
                title = "Paint Splash Levels (152-200)",
                description = "25 new Paint Splash levels! Pop paint bubbles to splash their color onto all 6 neighbors, plus smoother pacing across L186-L300."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.STAR,
                title = "Timed HUD & Bulk Shop Cart",
                description = "Timed levels now keep Score, Best & stars with a stopwatch pill. Buy multiple boosters at once with the new −/+/MAX cart stepper and clean art."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.UPDATE,
                title = "UI, Audio & Stability Polish",
                description = "Upgraded Extra Time/Moves popups, clearer Daily/Weekly Watch Ad icons, crisp win score sound, K/M score fix, and purchase/audio hardening."
            )
        ),
        19 to listOf(
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.STAR,
                title = "Weekly Star Chest & Missions",
                description = "New Weekly ★ tab with 8-week rotating missions! Earn 30 bananas free or watch an ad for 30 bananas + 1 Color Ball."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.TROPHY,
                title = "Merged Continue & Daily Streak",
                description = "Out of Moves & Time now offer one popup with 60 bananas or Watch Ad. Day 7 Grand Reward now requires Days 1-6 (1 missed day recoverable via ad)."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.UPDATE,
                title = "Dialog Polish & Level 175 Balance",
                description = "Smoother popups without overlapping dialogs, stronger ad retry & shortcut handling, all-bananas wording, and +6 extra balls on Level 175."
            )
        ),
        18 to listOf(
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.SPARKLE,
                title = "Refreshed Spin Wheel & Rewards",
                description = "Original glossy wheel updated with new banana & bomb wedges, centered monkey hub, smoother 10+ round spins, and fairer odds."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.STAR,
                title = "7-Day Daily Login & Missions",
                description = "Streamlined 7-day login calendar with Day 7 jackpot, tighter Daily Missions chest choices, and Milestone Bonus popups."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.UPDATE,
                title = "Profile UI & Gameplay Polish",
                description = "Redesigned Player profile, Daily Login & Missions dialogs, livelier bonus bubble bursts, daily share reward, and 700 diversified levels."
            )
        ),
        17 to listOf(
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.SPARKLE,
                title = "Refreshed Art & Boosters",
                description = "Updated booster buttons, color/fire/bomb balls, wheel parts, tutorials, and extra-move visuals."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.STAR,
                title = "New Music & Sound Effects",
                description = "Refreshed gameplay music loop and crisp standardized sound effects across menus and gameplay."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.UPDATE,
                title = "Credits & Stability Polish",
                description = "Updated Credits & Licenses dialog, smaller app size, smoother background sync, and compileSdk 36."
            )
        ),
        16 to listOf(
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.SPARKLE,
                title = "100 New Levels (700 Total)",
                description = "Added levels L601-L700 across 5 mechanics plus smoother pacing on L571-L600 and L182."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.STAR,
                title = "Smoother Gameplay & Fixes",
                description = "Fixed Shifting Hex alignment, Gravity Flip ceiling sync, boosters, and checkpoint restores."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.UPDATE,
                title = "Performance & Audio Polish",
                description = "Adaptive performance scaling, lower high-DPI memory usage, cleaner audio focus, and sync fixes."
            )
        ),
        15 to listOf(
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.SPARKLE,
                title = "Smoother Animations & Game Feel",
                description = "Aim-dot shimmer, curved swap arcs, bounce squash, neighbor snap ripple, and row drop-in."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.STAR,
                title = "Challenge Friends & HUD Polish",
                description = "New Share buttons on Win & Profile, armed-booster hint pill, low-move warning, and empty-booster shake."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.UPDATE,
                title = "600 Verified Levels & Stability",
                description = "Streamlined JSON-only level catalog, cleaner Daily Missions cards, and edge-case hardening."
            )
        ),
        14 to listOf(
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.SPARKLE,
                title = "Daily Missions & Bonus Chest",
                description = "Complete 5 daily goals to unlock a bonus reward chest, synced safely with cloud save."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.STAR,
                title = "Refreshed Jungle Map",
                description = "New Day & Night wide-road maps, wooden HUD booths, and a cleaner banana coin pill."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.UPDATE,
                title = "Level 67 & Rising Tide Fix",
                description = "Fixed bubbles drifting off-screen on Rising Tide levels (38, 40, 67, 80, 86, 92, 99)."
            )
        ),
        13 to listOf(
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.TROPHY,
                title = "3 Global Leaderboards",
                description = "Compete in Highest Level, Total Stars, and 3-Star Mastery."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.MEDAL,
                title = "42 Play Games Medals",
                description = "Earn custom Level, Star, and 3-Star badges as you climb."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.STAR,
                title = "Refreshed Profile & Map",
                description = "New Map Trophy button, avatar, Next Badge goal, and quick links."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.UPDATE,
                title = "Smart In-App Updates",
                description = "Smooth background updates and What's New notes inside the game."
            ),
            ReleaseNoteItem(
                icon = ReleaseNoteIcon.SPARKLE,
                title = "Level 601 & Polish",
                description = "Balanced Level 601 plus smoother shifting-ring and floater pops."
            )
        )
    )

    private val defaultNotes: List<ReleaseNoteItem> = listOf(
        ReleaseNoteItem(
            icon = ReleaseNoteIcon.SPARKLE,
            title = "Bug Fixes & Polish",
            description = "Stability improvements and smoother gameplay across devices."
        ),
        ReleaseNoteItem(
            icon = ReleaseNoteIcon.STAR,
            title = "Updated Experience",
            description = "Fresh refinements to make every bubble pop feel even better."
        )
    )

    fun forVersion(
        versionCode: Int = BuildConfig.VERSION_CODE,
        versionName: String = BuildConfig.VERSION_NAME
    ): ReleaseNotes = ReleaseNotes(
        versionCode = versionCode,
        versionName = versionName,
        items = notesByVersion[versionCode] ?: defaultNotes
    )
}

/** Local SharedPreferences helper persisting `last_seen_version_code` (zero network). */
class WhatsNewManager(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Evaluates whether the What's New dialog should appear for this launch.
     * On a brand-new fresh install, silently records [currentVersionCode] and returns `null`.
     */
    fun resolvePendingNotes(
        profile: UserProfileEntity,
        currentVersionCode: Int = BuildConfig.VERSION_CODE,
        currentVersionName: String = BuildConfig.VERSION_NAME
    ): ReleaseNotes? {
        val lastSeen = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)
        val hasExisting = WhatsNewPolicy.hasExistingPlayerData(profile)
        return if (WhatsNewPolicy.shouldShow(lastSeen, currentVersionCode, hasExisting)) {
            ReleaseNotesCatalog.forVersion(currentVersionCode, currentVersionName)
        } else {
            if (lastSeen == 0 && currentVersionCode > 0) {
                prefs.edit { putInt(KEY_LAST_SEEN_VERSION_CODE, currentVersionCode) }
            }
            null
        }
    }

    /** Persists that the player tapped OK on the changelog for [versionCode]. */
    fun markSeen(versionCode: Int = BuildConfig.VERSION_CODE) {
        if (versionCode <= 0) return
        val currentStored = prefs.getInt(KEY_LAST_SEEN_VERSION_CODE, 0)
        if (versionCode > currentStored) {
            prefs.edit { putInt(KEY_LAST_SEEN_VERSION_CODE, versionCode) }
        }
    }

    companion object {
        private const val PREFS_NAME = "monkeypop_app_update_prefs"
        private const val KEY_LAST_SEEN_VERSION_CODE = "last_seen_version_code"
    }
}
