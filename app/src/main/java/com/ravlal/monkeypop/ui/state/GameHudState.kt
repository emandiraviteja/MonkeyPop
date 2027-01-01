package com.ravlal.monkeypop.ui.state

import android.os.Handler
import android.os.Looper
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.game.level.LevelTutorial
import com.ravlal.monkeypop.services.performance.PerformanceTier
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference

enum class ActiveBooster {
    NONE,
    COLOR_BUBBLE,
    FIRE_BUBBLE,
    BOMB_BUBBLE
}

data class StartDialogData(
    val level: Int,
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val targetDrawableRes: Int,
    val targetCount: Int,
    @param:DrawableRes val monkeyDrawableRes: Int,
    val isTimed: Boolean = false,
    val timeSeconds: Int = 0,
    val showTimedObjective: Boolean = false,
    @param:StringRes val mechanicDescriptionRes: Int? = null,
    val personality: String = "",
    val challenge: String? = null
)

data class TutorialDialogData(
    val tutorial: LevelTutorial,
    @param:StringRes val textRes: Int,
    @param:DrawableRes val imageRes: Int
)

data class WinDialogData(
    val level: Int,
    val score: Int,
    val stars: Int,
    val coinReward: Int = UserProfileEntity.LEVEL_WIN_REWARD,
    val milestoneReached: Boolean = false,
    val bonusAdAmount: Int = UserProfileEntity.WIN_BONUS_AD_REWARD,
    val bonusAdAvailable: Boolean = false,
    val bonusAdClaimed: Boolean = false,
    val bonusAdLoading: Boolean = false
)

data class ExtraOfferDialogData(
    val extraTime: Boolean = false,
    val coinBalance: Int? = null,
    val canWatchAd: Boolean = false,
    val isNearMiss: Boolean = false,
    val targetBadgeText: String? = null
) {
    val paymentMethod: String
        get() = when {
            coinBalance != null && canWatchAd -> "coins_or_ad"
            coinBalance != null -> "coins"
            canWatchAd -> "ad"
            else -> "none"
        }
}

/**
 * Thread-safe Compose state bridge between RavLal-GameEngine background loops and GameScreen.
 * All mutations are marshaled onto the main Looper when called off the UI thread.
 */
@Stable
class GameHudState(
    initialLevel: Int = 1
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val hudScheduled = AtomicBoolean(false)
    private val pendingScore = AtomicInteger(-1)
    private val pendingMoves = AtomicInteger(-1)
    private val pendingProgress = AtomicInteger(-1)
    private val pendingTime = AtomicInteger(-1)
    private val pendingTarget = AtomicReference<String?>(null)

    // Pop chains can emit hundreds of events in one frame. Publish only their latest values.
    private fun scheduleHudUpdate() {
        if (!hudScheduled.compareAndSet(false, true)) return
        mainHandler.postDelayed({
            hudScheduled.set(false)
            pendingScore.getAndSet(-1).takeIf { it >= 0 }?.let { score = it }
            pendingMoves.getAndSet(-1).takeIf { it >= 0 }?.let { moves = it }
            pendingTime.getAndSet(-1).takeIf { it >= 0 }?.let { timeSeconds = it }
            pendingProgress.getAndSet(-1).takeIf { it >= 0 }?.let {
                progress = (it / 10000f).coerceIn(0f, 1f)
            }
            pendingTarget.getAndSet(null)?.let { targetText = it }
        }, 16L)
    }

    fun updateScore(value: Int) { pendingScore.set(value.coerceAtLeast(0)); scheduleHudUpdate() }
    fun updateMoves(value: Int) { pendingMoves.set(value.coerceAtLeast(0)); scheduleHudUpdate() }
    fun updateTime(value: Int) { pendingTime.set(value.coerceAtLeast(0)); scheduleHudUpdate() }
    fun updateTarget(value: String) { pendingTarget.set(value); scheduleHudUpdate() }
    fun notifyMovePenalty(amount: Int) {
        if (amount <= 0) return
        postOnMain {
            movePenaltyAmount = amount
            movePenaltyEventId++
        }
    }

    var level by mutableIntStateOf(initialLevel)
    var colorAssistEnabled by mutableStateOf(false)
    var reducedMotionEnabled by mutableStateOf(false)
    var performanceTier by mutableStateOf(PerformanceTier.HIGH)
    val effectiveReducedMotion: Boolean
        get() = reducedMotionEnabled || performanceTier.disableDecorativeMotion
    var score by mutableIntStateOf(0)
    var personalBest by mutableIntStateOf(0)
    var challengeText by mutableStateOf<String?>(null)
    var nearMissText by mutableStateOf<String?>(null)
    var targetText by mutableStateOf("")
    @get:DrawableRes
    var targetDrawableRes by mutableIntStateOf(R.drawable.target_pop)

    var progress by mutableFloatStateOf(0f) // 0f..1f
    var star1Achieved by mutableStateOf(false)
    var star2Achieved by mutableStateOf(false)
    var star3Achieved by mutableStateOf(false)

    var moves by mutableIntStateOf(0)
    var showMoves by mutableStateOf(false)
    var movePenaltyAmount by mutableIntStateOf(0)
    var movePenaltyEventId by mutableIntStateOf(0)
    var isTimedLevel by mutableStateOf(false)
    var hasMagnetZone by mutableStateOf(false)
    var hasPortalPair by mutableStateOf(false)
    var keysRemaining by mutableIntStateOf(-1)
    var sapRemaining by mutableIntStateOf(-1)
    var sapCountdown by mutableIntStateOf(0)
    var sapInterval by mutableIntStateOf(0)
    var sapWarning by mutableStateOf(false)
    var sapClearedEventId by mutableIntStateOf(0)
    var sapSpreadEventId by mutableIntStateOf(0)
    var iceRemaining by mutableIntStateOf(-1)
    var iceClearedEventId by mutableIntStateOf(0)
    var paintRemaining by mutableIntStateOf(-1)
    var paintClearedEventId by mutableIntStateOf(0)
    var balanceLimit by mutableIntStateOf(4)
    var balanceLeft by mutableIntStateOf(-1)
    var balanceRight by mutableIntStateOf(-1)
    var timeSeconds by mutableIntStateOf(0)
    var showStateBar by mutableStateOf(true)
    var showBoosterBar by mutableStateOf(true)

    var colorBubbleCount by mutableIntStateOf(0)
    var fireBubbleCount by mutableIntStateOf(0)
    var bombBubbleCount by mutableIntStateOf(0)
    var activeBooster by mutableStateOf(ActiveBooster.NONE)
    var boostersEnabled by mutableStateOf(false)

    // Dialog states
    var startDialog by mutableStateOf<StartDialogData?>(null)
    var tutorialDialog by mutableStateOf<TutorialDialogData?>(null)
    var showPause by mutableStateOf(false)
    var requiresResumeTap by mutableStateOf(false)
    var showQuitConfirm by mutableStateOf(false)
    var extraOfferDialog by mutableStateOf<ExtraOfferDialogData?>(null)
    var showError by mutableStateOf(false)
    var showWinSaveFailed by mutableStateOf(false)
    var winDialog by mutableStateOf<WinDialogData?>(null)
    var showLoss by mutableStateOf(false)
    var lossBoardBlocked by mutableStateOf(false)
    var lossBalance by mutableStateOf(false)
    var lossBombBlasted by mutableStateOf(false)

    var musicEnabled by mutableStateOf(true)
    var soundEnabled by mutableStateOf(true)
    var hapticsEnabled by mutableStateOf(false)

    fun postOnMain(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    fun updateProgress(rawPoints: Int) {
        pendingProgress.set(rawPoints.coerceAtLeast(0))
        scheduleHudUpdate()
    }

    fun markStarAchieved(starIndex: Int) {
        postOnMain {
            when (starIndex) {
                1 -> star1Achieved = true
                2 -> star2Achieved = true
                3 -> star3Achieved = true
            }
        }
    }

    fun updateBoosterCounts(color: Int, fire: Int, bomb: Int) {
        postOnMain {
            colorBubbleCount = color
            fireBubbleCount = fire
            bombBubbleCount = bomb
        }
    }
}
