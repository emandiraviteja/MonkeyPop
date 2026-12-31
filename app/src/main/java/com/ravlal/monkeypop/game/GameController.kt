package com.ravlal.monkeypop.game

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import com.ravlal.monkeypop.services.ads.AdManager
import com.ravlal.monkeypop.services.ads.ConsentManager
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.monkeypop.MainActivity
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.data.repository.RecoveryPurchaseOutcome
import com.ravlal.monkeypop.data.repository.LevelResultReceipt
import com.ravlal.monkeypop.game.bonus.BonusSystem
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.bubble.BubbleColor
import com.ravlal.monkeypop.game.effect.WinTextEffect
import com.ravlal.monkeypop.game.player.BasicBubble
import com.ravlal.monkeypop.game.player.booster.BoosterManager
import com.ravlal.monkeypop.shop.Item
import com.ravlal.monkeypop.game.level.BalanceRules
import com.ravlal.monkeypop.game.level.LevelTutorial
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.game.level.ColorChallenge
import com.ravlal.monkeypop.game.level.LevelPersonality
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.GameObject
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import com.ravlal.ravlal_gameengine.event.GameEvent
import com.ravlal.ravlal_gameengine.ui.GameActivity
import com.ravlal.monkeypop.ui.state.ActiveBooster
import com.ravlal.monkeypop.ui.state.ExtraOfferDialogData
import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.ui.state.StartDialogData
import com.ravlal.monkeypop.ui.state.TutorialDialogData
import com.ravlal.monkeypop.ui.state.WinDialogData

class GameController(
    game: Game,
    private val mHudState: GameHudState,
    private val mOnExitToMap: Runnable,
    private val preloadedCheckpoint: GameAttemptCheckpoint? = null
) : GameObject(game), AdManager.AdRewardListener {

    private val mParent: GameActivity = game.gameActivity
    private val mBubbleSystem: BubbleSystem = BubbleSystem(game)
    private val mBonusSystem: BonusSystem = BonusSystem(game)
    private val mBasicBubble: BasicBubble = BasicBubble(mBubbleSystem, game)
    val boosterManager: BoosterManager = BoosterManager(mBubbleSystem, game) {
        mBasicBubble.enable && !mBasicBubble.isShotPendingOrInFlight
    }
    private val mWinText: WinTextEffect = WinTextEffect(game)
    private val mLeftConfetti: ParticleSystem
    private val mRightConfetti: ParticleSystem

    @Volatile private var mState: GameControllerState = GameControllerState.SHIFT_BUBBLE
    private var mTotalMillis: Long = 0L
    private var coinOfferAvailable = true
    @Volatile private var adOfferAvailable = true
    @Volatile private var purchaseRequested = false
    @Volatile private var recoveryPurchasePending = false
    @Volatile private var recoveryPurchaseResult: RecoveryPurchaseOutcome? = null
    @Volatile private var recoveryTransactionId: String? = null
    @Volatile private var recoveryTransactionAwaitingUse: String? = null
    @Volatile private var recoveryTransactionIsTime = false
    @Volatile private var recoverySettlementPending = false
    @Volatile private var winStarted: Boolean = false
    @Volatile private var winDialogShown: Boolean = false
    @Volatile private var winBonusAdClaimed: Boolean = false
    @Volatile private var winBonusAdInFlight: Boolean = false
    @Volatile private var lossLifeCharged: Boolean = false
    @Volatile private var startDialogPending: Boolean = false
    @Volatile private var exitRequested: Boolean = false
    private var earlyWinSave: Deferred<LevelResultReceipt>? = null
    private val offlineMetrics = OfflineAttemptMetrics()
    @Volatile private var checkpointLoadComplete = false
    @Volatile private var pendingCheckpointRestore: GameAttemptCheckpoint? = null
    @Volatile private var checkpointSaveRequested = false
    private val checkpointGeneration = AtomicInteger(0)
    @Volatile private var checkpointWriteToken = 0L
    // In-memory daily mission counters flushed once per level outcome (zero per-pop disk I/O).
    private val missionBubblesPopped = AtomicInteger(0)
    private val missionColorPops = IntArray(com.ravlal.monkeypop.game.bubble.BubbleColor.entries.size)
    private val missionCombos = AtomicInteger(0)
    private val missionBoostersUsed = AtomicInteger(0)
    private val missionBananasCollected = AtomicInteger(0)
    private val missionShotsUsed = AtomicInteger(0)
    @Volatile private var missionDeltaFlushed = false
    @Volatile private var levelStarsBeforeWin = 0

    fun recordMissionColorPop(color: com.ravlal.monkeypop.game.bubble.BubbleColor) {
        if (mState == GameControllerState.BONUS_TIME || winStarted || lossLifeCharged) return
        val idx = color.ordinal
        if (idx in missionColorPops.indices) {
            synchronized(missionColorPops) { missionColorPops[idx]++ }
        }
    }

    fun recordMissionCombo() {
        if (mState == GameControllerState.BONUS_TIME || winStarted || lossLifeCharged) return
        missionCombos.incrementAndGet()
    }

    private fun flushMissionDelta(
        won: Boolean,
        starsEarned: Int = 0,
        bonusCoinsEarned: Int = 0,
        firstClear: Boolean = false,
        newStarsEarned: Int = 0
    ) {
        if (missionDeltaFlushed) return
        missionDeltaFlushed = true
        val colorMap = synchronized(missionColorPops) {
            buildMap<com.ravlal.monkeypop.game.bubble.BubbleColor, Int> {
                val values = com.ravlal.monkeypop.game.bubble.BubbleColor.entries
                for (i in missionColorPops.indices) {
                    val count = missionColorPops[i]
                    if (count > 0 && i < values.size) put(values[i], count)
                }
            }
        }
        val delta = com.ravlal.monkeypop.data.repository.MissionLevelDelta(
            bubblesPopped = missionBubblesPopped.get(),
            colorPops = colorMap,
            combos = missionCombos.get(),
            boostersUsed = missionBoostersUsed.get(),
            bananasCollected = missionBananasCollected.get() + bonusCoinsEarned.coerceAtLeast(0),
            levelFinished = true,
            won = won,
            starsEarned = if (won) starsEarned.coerceAtLeast(0) else 0,
            shotsUsed = missionShotsUsed.get(),
            firstClear = won && firstClear,
            newStarsEarned = if (won) newStarsEarned.coerceAtLeast(0) else 0
        )
        val appContext = (mParent as? MainActivity)?.applicationContext ?: return
        (mParent as MainActivity).lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            com.ravlal.monkeypop.data.repository.DailyMissionStore.getInstance(appContext).recordLevelDelta(delta)
            com.ravlal.monkeypop.data.repository.WeeklyStarChestStore.getInstance(appContext).recordMissionDelta(delta)
        }
    }

    init {
        val confettiId = intArrayOf(
            R.drawable.confetti_blue,
            R.drawable.confetti_green,
            R.drawable.confetti_pink,
            R.drawable.confetti_yellow
        )
        val confettiCount =
            com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(50, game)
        val confettiRate =
            com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.scaleParticles(30, game)
        mLeftConfetti = ParticleSystem(game, confettiId, confettiCount)
            .setDurationPerParticle(1500)
            .setEmissionRate(confettiRate)
            .setEmissionPositionX(0f)
            .setEmissionRangeY(game.screenHeight / 3f, game.screenHeight * 3f / 4f)
            .setSpeedX(1000f, 1500f)
            .setSpeedY(-4000f, -3000f)
            .setAccelerationX(-2f, 0f)
            .setAccelerationY(5f, 10f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f, 500)
            .setScale(0.75f, 0f, 1000)
            .setLayer(Layer.EFFECT_LAYER)
        mRightConfetti = ParticleSystem(game, confettiId, confettiCount)
            .setDurationPerParticle(1500)
            .setEmissionRate(confettiRate)
            .setEmissionPositionX(game.screenWidth.toFloat())
            .setEmissionRangeY(game.screenHeight / 3f, game.screenHeight * 3f / 4f)
            .setSpeedX(-1500f, -1000f)
            .setSpeedY(-4000f, -3000f)
            .setAccelerationX(0f, 2f)
            .setAccelerationY(5f, 10f)
            .setInitialRotation(0, 360)
            .setRotationSpeed(-720f, 720f)
            .setAlpha(255f, 0f, 500)
            .setScale(0.75f, 0f, 1000)
            .setLayer(Layer.EFFECT_LAYER)
    }

    override fun onStart() {
        val level = mGame.level as MyLevel
        challenge = LevelPersonality.challenge(level, mBubbleSystem.strategySnapshot())
        challengeInitialMoves = level.mMove
        mHudState.postOnMain { mHudState.challengeText = challenge?.let { "${it.color.name.lowercase()} • ${it.shotLimit}" } }
        mBubbleSystem.onNearMiss = { color ->
            mBasicBubble.noteNearMiss(color)
        }
        mBubbleSystem.onMovePenaltyApplied = { remainingMoves ->
            mBasicBubble.trimQueueToMoves(remainingMoves)
        }
        (mGame as MyGame).comboJuice.onBigComboCheer = {
            mBasicBubble.triggerMonkeyCheer()
        }
        val activity = mParent as MainActivity
        activity.lifecycleScope.launch {
            try {
                val best = activity.userProfileRepository.getLevelHighScore(level.mLevel)
                mHudState.postOnMain { mHudState.personalBest = best }
            } catch (error: Exception) {
                com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                    "high_score_read_failed",
                    error,
                    mapOf("level" to level.mLevel.toString())
                )
            }
        }
        val balanceLimit = (mGame.level as MyLevel).mLevelType?.balanceLimit ?: 0
        if (balanceLimit > 0) {
            fun publish(left: Int, right: Int) {
                mHudState.postOnMain {
                    mHudState.balanceLimit = balanceLimit
                    mHudState.balanceLeft = left
                    mHudState.balanceRight = right
                }
            }
            val (left, right) = mBubbleSystem.currentBalance()
            publish(left, right)
            mBubbleSystem.onBalanceResolved = { l, r ->
                publish(l, r)
                if (!mBubbleSystem.isCleared && !winStarted && !exitRequested && !lossLifeCharged &&
                    BalanceRules.isLost(l, r, balanceLimit)
                ) {
                    balanceFailed = true
                }
            }
        }
        mState = GameControllerState.SHIFT_BUBBLE
        mTotalMillis = 0L
        mLeftConfetti.addToGame()
        mRightConfetti.addToGame()
        val repository = activity.userProfileRepository
        checkpointWriteToken = repository.invalidateActiveGameCheckpoint()
        val preloaded = preloadedCheckpoint
        if (preloaded != null) {
            // Apply preloaded checkpoint synchronously before the first rendered frame to avoid flashing the initial board.
            restoreCheckpoint(preloaded)
            if (balanceLimit > 0) {
                val (left, right) = mBubbleSystem.currentBalance()
                mHudState.postOnMain {
                    mHudState.balanceLimit = balanceLimit
                    mHudState.balanceLeft = left
                    mHudState.balanceRight = right
                }
            }
            pendingCheckpointRestore = null
            checkpointLoadComplete = true
        } else {
            pendingCheckpointRestore = null
            checkpointLoadComplete = true
        }
    }

    val isFinishing: Boolean
        get() = winStarted || lossLifeCharged || exitRequested

    val shouldBlockFollowUp: Boolean
        get() = isFinishing || awaitingMoves || mBubbleSystem.bombFailed || timerExpiryPending

    fun remainingBubbleCount(): Int = mBubbleSystem.remainingBubbleCount()

    val playing: Boolean
        get() = mState == GameControllerState.WAITING && !startDialogPending &&
            !winStarted && !exitRequested && !lossLifeCharged && !balanceFailed && !mBubbleSystem.bombFailed && !mBubbleSystem.isCleared &&
            !mBubbleSystem.isLauncherMoving &&
            mHudState.showMoves && mHudState.tutorialDialog == null && !mHudState.showLoss &&
            mHudState.extraOfferDialog == null && !mHudState.showError &&
            !awaitingMoves && !timerExpiryPending

    private var balanceFailed = false
    @Volatile private var awaitingMoves = false
    private val outOfMovesWatchdog = OutOfMovesWatchdog()
    private var lossShiftWaitMillis = 0L
    private var recoveryPurchaseWaitMillis = 0L
    private var launcherTurnPending = false
    private var blockedCheckFrames = 0
    private var timedRemainingMillis = 0L
    @Volatile private var timedRunning = false
    @Volatile private var timedExtraOffer = false
    @Volatile private var timedMoveOffer = false
    @Volatile private var timerExpiryPending = false
    private var expirySettleFrames = 0
    private var publishedTime = -1
    private var activePlayMillis = 0L
    private var nearMissMillis = 0L
    private var challenge: ColorChallenge? = null
    private var challengeResolved = false
    private var challengeInitialMoves = 0

    @Synchronized private fun publishTime(seconds: Int) {
        if (publishedTime != seconds) {
            publishedTime = seconds
            mHudState.updateTime(seconds)
        }
    }

    override fun onUpdate(elapsedMillis: Long) {
        if (!checkpointLoadComplete) return
        pendingCheckpointRestore?.let { saved ->
            pendingCheckpointRestore = null
            restoreCheckpoint(saved)
            return
        }
        if (nearMissMillis > 0L) {
            nearMissMillis = (nearMissMillis - elapsedMillis).coerceAtLeast(0L)
            if (nearMissMillis == 0L) mHudState.postOnMain { mHudState.nearMissText = null }
        }
        if (playing) activePlayMillis += elapsedMillis
        if (checkpointSaveRequested && !mBasicBubble.isShotPendingOrInFlight &&
            !boosterManager.isShotPendingOrInFlight &&
            !mBubbleSystem.isShifting && !mBubbleSystem.isLauncherMoving && !winStarted &&
            !lossLifeCharged && !awaitingMoves && !startDialogPending) {
            checkpointSaveRequested = false
            persistCheckpoint()
        }
        if (mState == GameControllerState.WAITING && !mHudState.showPause && !exitRequested &&
            !winStarted && !lossLifeCharged && !mBubbleSystem.isShifting) {
            if (mBubbleSystem.animateLauncher(elapsedMillis)) blockedCheckFrames = 2
        }
        if ((balanceFailed || mBubbleSystem.bombFailed) && !winStarted && !exitRequested && !lossLifeCharged &&
            mState == GameControllerState.WAITING && !mBasicBubble.isShotPendingOrInFlight &&
            !boosterManager.isShotPendingOrInFlight && !mBubbleSystem.isShifting) {
            gameEvent(MyGameEvent.GAME_OVER)
        }
        if (timedRunning && mState == GameControllerState.WAITING && !mHudState.showPause) {
            timedRemainingMillis = (timedRemainingMillis - elapsedMillis).coerceAtLeast(0L)
            val seconds = ((timedRemainingMillis + 999L) / 1000L).toInt()
            publishTime(seconds)
            if (timedRemainingMillis == 0L) {
                timedRunning = false
                timerExpiryPending = true
                expirySettleFrames = 2
                if (recoveryTransactionAwaitingUse != null && recoveryTransactionIsTime) {
                    settleRecoveryPurchaseAfterUse()
                }
            }
        }
        // Resolve an already fired shot (including boosters) before deciding whether time ran out.
        if (timerExpiryPending && mState == GameControllerState.WAITING &&
            !mBasicBubble.isShotPendingOrInFlight && !boosterManager.isShotPendingOrInFlight &&
            !mBubbleSystem.isShifting) {
            if (--expirySettleFrames <= 0) {
                timerExpiryPending = false
                timedExtraOffer = true
                gameEvent(MyGameEvent.GAME_OVER)
            }
        }
        if (blockedCheckFrames > 0 && !mBubbleSystem.isLauncherMoving &&
            !mBasicBubble.isShotPendingOrInFlight && !boosterManager.isShotPendingOrInFlight &&
            !mBubbleSystem.isShifting && --blockedCheckFrames == 0) {
            if (!winStarted && !exitRequested && !mBubbleSystem.isCleared && mBasicBubble.isLauncherBlocked()) {
                awaitingMoves = false
                mState = GameControllerState.WAITING
                mBasicBubble.enable = false
                boosterManager.setEnable(false)
                (mGame as MyGame).dismissPauseForResult()
                showLossDialog(boardBlocked = true)
                return
            }
        }
        // Purchases must resolve on the engine thread even while shot input is blocked.
        if (purchaseRequested) {
            purchaseRequested = false
            if (!recoveryPurchasePending && awaitingMoves && !exitRequested && !winStarted && !mBubbleSystem.isCleared) {
                recoveryPurchasePending = true
                recoveryPurchaseWaitMillis = 0L
                val activity = mParent as MainActivity
                val transactionId = recoveryTransactionId ?: UUID.randomUUID().toString()
                recoveryTransactionId = transactionId
                recoveryTransactionIsTime = timedExtraOffer
                activity.lifecycleScope.launch {
                    recoveryPurchaseResult = activity.userProfileRepository.beginRecoveryPurchase(
                        UserProfileEntity.EXTRA_MOVES_PRICE, transactionId
                    )
                }
            } else if (!exitRequested && !winStarted && !mBubbleSystem.isCleared && !recoveryPurchasePending) {
                // Never swallow a user's recovery tap silently.
                mHudState.postOnMain { mHudState.showError = true }
            }
        }
        if (recoveryPurchasePending && recoveryPurchaseResult == null) {
            recoveryPurchaseWaitMillis += elapsedMillis
            if (recoveryPurchaseWaitMillis >= RECOVERY_PURCHASE_TIMEOUT_MS) {
                recoveryPurchasePending = false
                recoveryPurchaseWaitMillis = 0L
                mHudState.postOnMain { mHudState.showError = true }
            }
        }
        recoveryPurchaseResult?.let { purchased ->
            recoveryPurchaseResult = null
            recoveryPurchasePending = false
            recoveryPurchaseWaitMillis = 0L
            if (!exitRequested && !winStarted && !mBubbleSystem.isCleared && !lossLifeCharged) {
                if (awaitingMoves && purchased == RecoveryPurchaseOutcome.PURCHASED) {
                    coinOfferAvailable = false
                    recoveryTransactionAwaitingUse = recoveryTransactionId
                    recoveryTransactionId = null
                    val levelNum = (mGame.level as? MyLevel)?.mLevel ?: 0
                    val isTimeOffer = (mGame.level as? MyLevel)?.isTimed == true && timedExtraOffer
                    AnalyticsTracker.log(
                        Event.COINS_SPENT,
                        mapOf(
                            Parameter.SOURCE to if (isTimeOffer) "extra_time" else "extra_moves",
                            Parameter.AMOUNT to UserProfileEntity.EXTRA_MOVES_PRICE,
                            Parameter.LEVEL to levelNum,
                        )
                    )
                    AnalyticsTracker.log(
                        if (isTimeOffer) Event.EXTRA_TIME_ACCEPTED else Event.EXTRA_MOVE_ACCEPTED,
                        mapOf(Parameter.LEVEL to levelNum, Parameter.PAYMENT_METHOD to "coins")
                    )
                    if ((mGame.level as? MyLevel)?.isTimed == true) {
                        val wasTimeOffer = timedExtraOffer
                        if (wasTimeOffer) {
                            grantExtraTimeRecovery()
                        } else {
                            timedExtraOffer = false
                            timedMoveOffer = false
                            // Move offers must go through the counter so the player receives all 5 moves.
                            timedRunning = true
                            mState = GameControllerState.WAITING
                            gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
                        }
                    } else {
                        gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
                    }
                } else if (awaitingMoves && purchased == RecoveryPurchaseOutcome.INSUFFICIENT_COINS) {
                    val wasTimeOffer = recoveryTransactionIsTime
                    coinOfferAvailable = false
                    recoveryTransactionId = null
                    recoveryTransactionIsTime = false
                    if (adOfferAvailable) {
                        offerAdMoves(extraTime = wasTimeOffer)
                    } else {
                        timedExtraOffer = false
                        showLossDialog()
                    }
                } else {
                    mHudState.postOnMain { mHudState.showError = true }
                }
            }
        }
        val anyDialogVisible = mHudState.extraOfferDialog != null ||
            mHudState.showError || mHudState.showLoss ||
            mHudState.winDialog != null || mHudState.showPause ||
            mHudState.showQuitConfirm || mHudState.startDialog != null ||
            mHudState.tutorialDialog != null
        val currentLevel = mGame.level as? MyLevel
        val outOfShots = currentLevel != null &&
            (currentLevel.mMove <= 0 || !mBasicBubble.bubbleQueue.hasBubble())
        val shouldMonitorStuckLoss = mState == GameControllerState.WAITING &&
            !startDialogPending && !winStarted && !exitRequested && !lossLifeCharged &&
            !mBubbleSystem.isCleared && !mBasicBubble.isShotPendingOrInFlight &&
            !boosterManager.isShotPendingOrInFlight &&
            !mBubbleSystem.isShifting && !mBubbleSystem.isLauncherMoving &&
            !timerExpiryPending && !recoveryPurchasePending &&
            !purchaseRequested && recoveryPurchaseResult == null &&
            !anyDialogVisible && outOfShots
        when (
            outOfMovesWatchdog.step(
                elapsedMillis = elapsedMillis,
                shouldMonitor = shouldMonitorStuckLoss,
                awaitingMoves = awaitingMoves,
                adOfferAvailable = adOfferAvailable,
                immediateLoss = balanceFailed || mBubbleSystem.bombFailed
            )
        ) {
            WatchdogAction.NONE -> Unit
            WatchdogAction.TRIGGER_GAME_OVER -> gameEvent(MyGameEvent.GAME_OVER)
            WatchdogAction.OFFER_AD_RECOVERY -> offerAdMoves(extraTime = timedExtraOffer)
            WatchdogAction.FORCE_LOSS_DIALOG -> {
                timedExtraOffer = false
                showLossDialog(balanceLost = balanceFailed, bombBlasted = mBubbleSystem.bombFailed)
            }
        }
        (mGame as? MyGame)?.inputController?.drainPendingInput(playing && !mHudState.showPause && !mBubbleSystem.isShifting)
        when (mState) {
            GameControllerState.WAITING -> {}
            GameControllerState.SHIFT_BUBBLE -> {
                mTotalMillis += elapsedMillis
                if (mTotalMillis >= 1000L) {
                    mBubbleSystem.shiftBubble()
                    mState = GameControllerState.START_INTRO
                    mTotalMillis = 0L
                }
            }
            GameControllerState.START_INTRO -> {
                if (mBubbleSystem.isShifting) {
                    return
                }
                mBasicBubble.addToGame()
                showStartDialog()
                mState = GameControllerState.WAITING
            }
            GameControllerState.PLAYER_WIN -> {
                if (mBubbleSystem.isShifting) {
                    return
                }
                mTotalMillis += elapsedMillis
                if (mTotalMillis >= 1000L) {
                    mBasicBubble.hideForBonus()
                    mBubbleSystem.clearBubble()
                    mHudState.postOnMain { mHudState.showBoosterBar = false }
                    mWinText.activate()
                    createConfetti(2000L)
                    mGame.soundManager.playSound(MySoundEvent.PLAYER_WIN)
                    AnalyticsTracker.log(
                        Event.BONUS_TIME_STARTED,
                        mapOf(Parameter.LEVEL to (mGame.level as MyLevel).mLevel)
                    )
                    mState = GameControllerState.BONUS_TIME
                    mTotalMillis = 0L
                }
            }
            GameControllerState.PLAYER_LOSS -> {
                if (mBubbleSystem.isShifting) {
                    lossShiftWaitMillis += elapsedMillis
                    if (lossShiftWaitMillis < LOSS_SHIFT_TIMEOUT_MS) {
                        return
                    }
                    mBubbleSystem.finishPendingShifts()
                }
                lossShiftWaitMillis = 0L
                mTotalMillis += elapsedMillis
                if (mTotalMillis >= 500L) {
                    mState = GameControllerState.WAITING
                    mTotalMillis = 0L
                    if (balanceFailed || mBubbleSystem.bombFailed) {
                        showLossDialog(balanceLost = balanceFailed, bombBlasted = mBubbleSystem.bombFailed)
                        return
                    }
                    val balance = (mParent as MainActivity).userProfileRepository.getItemNum(Item.COIN)
                    val options = RecoveryOfferPolicy.available(
                        timerExpired = timedExtraOffer,
                        coinOfferAvailable = coinOfferAvailable,
                        adOfferAvailable = adOfferAvailable,
                        coinBalance = balance,
                        coinPrice = UserProfileEntity.EXTRA_MOVES_PRICE
                    )
                    val offerLevel = (mGame.level as MyLevel).mLevel
                    val levelType = (mGame.level as MyLevel).mLevelType
                    if (!options.hasAnyOption) {
                        mBubbleSystem.clearTargetHighlights()
                        timedExtraOffer = false
                        showLossDialog()
                        return
                    }
                    val remaining = mBubbleSystem.highlightRemainingTargets()
                    val isCollect = levelType?.isCollect == true
                    val isKey = levelType == LevelType.KEY_COLLECTION
                    val isNearMiss = NearMissPolicy.isNearMiss(remaining, isCollect || isKey)
                    val badgeText = NearMissPolicy.badgeText(remaining, isCollect, isKey)
                    AnalyticsTracker.log(
                        if (options.timerExpired) Event.EXTRA_TIME_OFFERED else Event.EXTRA_MOVE_OFFERED,
                        mapOf(Parameter.LEVEL to offerLevel, Parameter.PAYMENT_METHOD to options.analyticsPaymentMethod)
                    )
                    mHudState.postOnMain {
                        mHudState.extraOfferDialog = ExtraOfferDialogData(
                            extraTime = options.timerExpired,
                            coinBalance = options.coinBalance.takeIf { options.canBuyWithCoins },
                            canWatchAd = options.canWatchAd,
                            isNearMiss = isNearMiss,
                            targetBadgeText = badgeText
                        )
                    }
                }
            }
            GameControllerState.BONUS_TIME -> {
                mTotalMillis += elapsedMillis
                if (mTotalMillis >= 1200L) {
                    val bubbleQueue = mBasicBubble.bubbleQueue
                    while (bubbleQueue.hasBubble()) {
                        bubbleQueue.popBubble()?.let { mBonusSystem.addBonusBubble(it) }
                    }
                    mBonusSystem.addToGame()
                    mState = GameControllerState.WAITING
                    mTotalMillis = 0L
                }
            }
        }
    }

    override fun onGameEvent(gameEvent: GameEvent) {
        when (gameEvent as MyGameEvent) {
            MyGameEvent.BOARD_CLEARED -> (mGame as MyGame).dismissPauseForResult()
            // Give the target counter an update to award a simultaneous win first.
            MyGameEvent.BOARD_BLOCKED -> blockedCheckFrames = 2
            MyGameEvent.BUBBLE_SHOT, MyGameEvent.BOOSTER_SHOT -> {
                // Bonus fireworks fire after mState flips back to WAITING; guard with !winStarted/!lossLifeCharged.
                if (mState != GameControllerState.BONUS_TIME && !winStarted && !lossLifeCharged) {
                    offlineMetrics.shotStarted()
                    missionShotsUsed.incrementAndGet()
                }
                launcherTurnPending = true
                (mGame as MyGame).inputController.shotInFlight = true
                (mGame as MyGame).comboJuice.onNewShot()
            }
            MyGameEvent.BUBBLE_POP -> {
                if (mState != GameControllerState.BONUS_TIME && !winStarted && !lossLifeCharged) {
                    offlineMetrics.bubblePopped()
                    missionBubblesPopped.incrementAndGet()
                }
            }
            MyGameEvent.COLLECT_ITEM -> {
                if (mState != GameControllerState.BONUS_TIME && !winStarted && !lossLifeCharged) {
                    missionBananasCollected.incrementAndGet()
                }
            }
            MyGameEvent.BUBBLE_RETURNED -> {
                offlineMetrics.shotSettled()
                launcherTurnPending = false
                (mGame as MyGame).inputController.shotInFlight = false
            }
            MyGameEvent.BUBBLE_CONSUMED, MyGameEvent.BOOSTER_CONSUMED -> {
                offlineMetrics.shotSettled()
                if (gameEvent == MyGameEvent.BUBBLE_CONSUMED) checkChallenge()
                if (launcherTurnPending && !winStarted && !lossLifeCharged) mBubbleSystem.advanceLauncherTurn()
                launcherTurnPending = false
                mBubbleSystem.finishBalanceTurn()
                (mGame as MyGame).inputController.shotInFlight = false
                if (gameEvent == MyGameEvent.BOOSTER_CONSUMED) {
                    boosterManager.consumeBooster()
                    missionBoostersUsed.incrementAndGet()
                }
                if (gameEvent == MyGameEvent.BUBBLE_CONSUMED ||
                    (gameEvent == MyGameEvent.BOOSTER_CONSUMED && recoveryTransactionIsTime)) {
                    settleRecoveryPurchaseAfterUse()
                }
                checkpointSaveRequested = true
            }
            MyGameEvent.EMIT_CONFETTI -> createConfetti(800L)
            MyGameEvent.GAME_WIN -> {
                if (winStarted || exitRequested || lossLifeCharged) return
                winStarted = true
                clearCheckpoint()
                finishOfflineAttempt(won = true)
                // Commit the unlock before bonus animation. A crash during the animation
                // must not erase a completed level; the final save updates score/stars.
                val level = mGame.level as MyLevel
                val activity = mParent as MainActivity
                earlyWinSave = activity.lifecycleScope.async {
                    levelStarsBeforeWin = activity.userProfileRepository.getLevelStar(level.mLevel)
                    activity.userProfileRepository.recordLevelResult(level.mLevel, level.mStar, level.mScore)
                }
                timerExpiryPending = false
                timedRunning = false
                mTotalMillis = 0L
                (mGame as MyGame).dismissPauseForResult()
                mBasicBubble.enable = false
                boosterManager.setEnable(false)
                mState = GameControllerState.PLAYER_WIN
            }
            MyGameEvent.GAME_OVER -> {
                if (GameOverPolicy.shouldIgnoreLoss(
                        winStarted = winStarted,
                        exitRequested = exitRequested,
                        lossAlreadyCommitted = lossLifeCharged,
                        lossAnimationPending = mState == GameControllerState.PLAYER_LOSS,
                        boardCleared = mBubbleSystem.isCleared,
                        isCollectLevel = (mGame.level as MyLevel).mLevelType?.isCollect == true
                    )) return
                if (timerExpiryPending) {
                    timerExpiryPending = false
                    timedExtraOffer = true
                }
                if ((mGame.level as? MyLevel)?.isTimed == true &&
                    timedRemainingMillis > 0L && !timedExtraOffer
                ) {
                    timedMoveOffer = true
                }
                timedRunning = false
                awaitingMoves = true
                lossShiftWaitMillis = 0L
                outOfMovesWatchdog.reset()
                mTotalMillis = 0L
                (mGame as MyGame).dismissPauseForResult()
                mBasicBubble.enable = false
                boosterManager.setEnable(false)
                mState = GameControllerState.PLAYER_LOSS
            }
            MyGameEvent.SHOW_WIN_DIALOG -> {
                if (winDialogShown) return
                winDialogShown = true
                mBasicBubble.completeLevel(true, activePlayMillis)
                mBasicBubble.removeFromGame()
                mHudState.postOnMain {
                    mHudState.showStateBar = false
                    mHudState.showMoves = false
                }
                showWinDialog()
            }
            MyGameEvent.ADD_EXTRA_MOVE -> {
                awaitingMoves = false
                lossShiftWaitMillis = 0L
                recoveryPurchaseWaitMillis = 0L
                outOfMovesWatchdog.reset()
                mBubbleSystem.clearTargetHighlights()
                mHudState.postOnMain {
                    mHudState.extraOfferDialog = null
                }
                if (timedMoveOffer) {
                    timedMoveOffer = false
                    timedRunning = true
                }
                mState = GameControllerState.WAITING
                mBasicBubble.enable = true
                boosterManager.setEnable(true)
                checkpointSaveRequested = true
            }
            else -> {}
        }
    }

    private fun createConfetti(duration: Long) {
        if (com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor.shouldReduceMotion(mGame)) return
        mLeftConfetti.setDuration(duration).emit()
        mRightConfetti.setDuration(duration).emit()
    }

    private fun checkChallenge() {
        val objective = challenge ?: return
        if (challengeResolved || winStarted || lossLifeCharged) return
        val used = challengeInitialMoves - (mGame.level as MyLevel).mMove
        val cleared = mBubbleSystem.strategySnapshot().counts[objective.color.ordinal] == 0
        if (cleared && used <= objective.shotLimit) {
            challengeResolved = true
            gameEvent(MyGameEvent.CHALLENGE_COMPLETED)
            AnalyticsTracker.log(
                Event.CHALLENGE_COMPLETED,
                mapOf(
                    Parameter.LEVEL to (mGame.level as MyLevel).mLevel,
                    Parameter.BUBBLE_COLOR to objective.color.name.lowercase(),
                    Parameter.MOVES_USED to used,
                )
            )
            nearMissMillis = 1800L
            mHudState.postOnMain {
                mHudState.challengeText = null
                mHudState.nearMissText = "+100"
            }
        } else if (used >= objective.shotLimit) {
            challengeResolved = true
            mHudState.postOnMain { mHudState.challengeText = null }
        } else {
            mHudState.postOnMain {
                mHudState.challengeText = "${objective.color.name.lowercase()} • ${objective.shotLimit - used}"
            }
        }
    }

    private fun showStartDialog() {
        val level = mGame.level as MyLevel
        val levelType = level.mLevelType ?: return
        val data = StartDialogData(
            level = level.mLevel,
            titleRes = if (levelType == LevelType.TICKING_BOMB && level.mLevel >= 401) {
                R.string.txt_level_type_ticking_bomb_penalty
            } else {
                levelType.targetStringId
            },
            targetDrawableRes = levelType.targetDrawableId,
            targetCount = if (levelType == LevelType.KEY_COLLECTION) level.mBubble.count { it == 'z' } else level.mTarget,
            monkeyDrawableRes = levelType.animalDrawableId,
            isTimed = level.isTimed,
            timeSeconds = level.mTimeLimitSeconds,
            mechanicDescriptionRes = when (levelType) {
                LevelType.TRIPLE_BALANCE -> R.string.txt_triple_balance_description
                LevelType.DOUBLE_BALANCE -> R.string.txt_double_balance_description
                LevelType.MOVING_BALANCE -> R.string.txt_moving_balance_description
                LevelType.MOVING_LAUNCHER -> R.string.txt_moving_launcher_description
                LevelType.DOUBLE_SHOOTER -> R.string.txt_tutorial_double_shooter
                LevelType.BALANCE_SCALES, LevelType.BALANCE_SCALES_TIGHT -> R.string.txt_balance_description
                else -> null
            },
            showTimedObjective = level.isTimed && levelType != LevelType.TIMED,
            personality = LevelPersonality.name(level),
            challenge = challenge?.description
        )
        startDialogPending = true
        mHudState.postOnMain {
            mHudState.showMoves = true
            mHudState.startDialog = data
        }
    }

    fun onStartDialogShown() {
        mParent.soundManager.playSound(MySoundEvent.START_GAME)
    }

    fun onStartDialogDismissed() {
        if (!startDialogPending) return
        startDialogPending = false
        if (offlineMetrics.start()) {
            (mParent as MainActivity).userProfileRepository.recordOfflineAttemptStarted()
        }
        mParent.soundManager.playSound(MySoundEvent.SWEEP_OUT)
        mHudState.startDialog = null
        val timedLevel = mGame.level as MyLevel
        if (timedLevel.isTimed) {
            timedRemainingMillis = timedLevel.mTimeLimitSeconds * 1000L
            timedRunning = true
            publishTime(timedLevel.mTimeLimitSeconds)
        }
        mBasicBubble.enable = true
        boosterManager.setEnable(true)
        checkpointSaveRequested = true
        AnalyticsTracker.log(
            Event.LEVEL_STARTED,
            mapOf(
                Parameter.LEVEL to timedLevel.mLevel,
                Parameter.LEVEL_TYPE to timedLevel.mLevelType?.name?.lowercase(),
                Parameter.IS_TIMED to timedLevel.isTimed,
                Parameter.HAS_DOUBLE_SHOOTER to (timedLevel.mLevelType == LevelType.DOUBLE_SHOOTER),
                Parameter.HAS_MOVING_LAUNCHER to (timedLevel.mLevelType == LevelType.MOVING_LAUNCHER),
            )
        )
        if ((mGame.level as MyLevel).mLevelTutorial != null) {
            showTutorialDialog()
        }
    }

    private fun restoreCheckpoint(saved: GameAttemptCheckpoint) {
        val level = mGame.level as MyLevel
        if (saved.level != level.mLevel || saved.moves <= 0) {
            clearCheckpoint()
            return
        }
        runCatching {
            mBubbleSystem.restoreCheckpoint(saved.board)
            check(mBasicBubble.bubbleQueue.tryRestore(saved.queue)) { "Invalid bubble queue checkpoint" }
            level.mMove = saved.moves
            level.mScore = saved.score
            level.mCollected = saved.collected
            offlineMetrics.start()
            activePlayMillis = saved.activePlayMillis
            timedRemainingMillis = saved.remainingMillis
            timedRunning = saved.timedRunning && level.isTimed
            challengeResolved = saved.challengeResolved
            challengeInitialMoves = saved.challengeInitialMoves
            challenge = saved.challengeColor.takeIf { it in 0 until BubbleColor.entries.size }?.let {
                ColorChallenge(BubbleColor.entries[it], saved.challengeShotLimit)
            }
            coinOfferAvailable = saved.coinOfferAvailable
            adOfferAvailable = saved.adOfferAvailable
            if (!mBasicBubble.isActive) mBasicBubble.addToGame()
            mBasicBubble.restoreQueueVisuals()
            (mGame as MyGame).inputController.shotInFlight = false
            boosterManager.setEnable(true)
            mHudState.postOnMain { mHudState.showBoosterBar = true }
            mState = GameControllerState.WAITING
            startDialogPending = false
            mHudState.showMoves = true
            mHudState.updateMoves(level.mMove)
            mHudState.updateScore(level.mScore)
            if (level.mLevelType?.isCollect == true) {
                mHudState.updateTarget("${level.mCollected.coerceIn(0, level.mTarget)}/${level.mTarget}")
            } else {
                mHudState.updateTarget(mBubbleSystem.remainingBubbleCount().toString())
            }
            mHudState.updateTime(if (level.isTimed) ((timedRemainingMillis + 999L) / 1000L).toInt() else 0)
            val restoredKeys = if (level.mLevelType == LevelType.KEY_COLLECTION) saved.board.keysRemaining else -1
            mHudState.postOnMain {
                mHudState.keysRemaining = restoredKeys
                mHudState.challengeText = challenge?.takeUnless { challengeResolved }?.description
            }
            if (level.isTimed && timedRunning && activePlayMillis > 0L) {
                (mGame as MyGame).pauseForInterruption()
            }
            AnalyticsTracker.log(
                Event.LEVEL_CHECKPOINT_RESTORED,
                mapOf(
                    Parameter.LEVEL to level.mLevel,
                    Parameter.MOVES_REMAINING to saved.moves,
                )
            )
        }.onFailure { error ->
            com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                "checkpoint_restore_failed",
                error,
                mapOf("level" to level.mLevel.toString())
            )
            clearCheckpoint()
            mState = GameControllerState.SHIFT_BUBBLE
        }
    }

    private fun persistCheckpoint() {
        val level = mGame.level as MyLevel
        val challengeState = challenge
        val snapshot = runCatching {
            GameAttemptCheckpoint(
                level = level.mLevel,
                board = mBubbleSystem.checkpoint(),
                queue = mBasicBubble.bubbleQueue.checkpoint(),
                moves = level.mMove,
                score = level.mScore,
                collected = level.mCollected,
                remainingMillis = timedRemainingMillis,
                timedRunning = timedRunning,
                activePlayMillis = activePlayMillis,
                challengeResolved = challengeResolved,
                challengeInitialMoves = challengeInitialMoves,
                challengeColor = challengeState?.color?.ordinal ?: -1,
                challengeShotLimit = challengeState?.shotLimit ?: 0,
                coinOfferAvailable = coinOfferAvailable,
                adOfferAvailable = adOfferAvailable
            )
        }.onFailure { error ->
            com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                "checkpoint_snapshot_failed",
                error,
                mapOf("level" to level.mLevel.toString())
            )
        }.getOrNull() ?: return
        val generation = checkpointGeneration.get()
        val writeToken = checkpointWriteToken
        (mParent as MainActivity).lifecycleScope.launch(kotlinx.coroutines.Dispatchers.Default) {
            val payload = runCatching { GameAttemptCheckpointCodec.encode(snapshot) }
                .onFailure { error ->
                    com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                        "checkpoint_encode_failed",
                        error,
                        mapOf("level" to level.mLevel.toString())
                    )
                }.getOrNull() ?: return@launch
            if (checkpointGeneration.get() != generation || checkpointWriteToken != writeToken) return@launch
            (mParent as MainActivity).userProfileRepository.saveActiveGameCheckpoint(level.mLevel, payload, writeToken)
        }
    }

    private fun clearCheckpoint() {
        checkpointGeneration.incrementAndGet()
        val repository = (mParent as MainActivity).userProfileRepository
        checkpointWriteToken = repository.invalidateAndQueueCheckpointClear()
    }

    fun discardCheckpoint() = clearCheckpoint()

    private fun showTutorialDialog() {
        val repo: UserProfileRepository = (mParent as MainActivity).userProfileRepository
        val levelNum = when ((mGame.level as MyLevel).mLevelType) {
            LevelType.KEY_COLLECTION -> -1
            LevelType.DOUBLE_SHOOTER -> -2
            else -> mGame.level.mLevel
        }
        if (repo.isTutorialSeen(levelNum)) {
            return
        }

        val tutorial = (mGame.level as MyLevel).mLevelTutorial ?: return
        val data = TutorialDialogData(
            tutorial,
            tutorial.stringId,
            tutorial.drawableId
        )
        mParent.soundManager.playSound(MySoundEvent.SWEEP_IN)
        AnalyticsTracker.log(
            Event.TUTORIAL_SHOWN,
            mapOf(
                Parameter.LEVEL to mGame.level.mLevel,
                Parameter.TUTORIAL_TYPE to tutorial.name.lowercase(),
            )
        )
        mHudState.postOnMain { mHudState.tutorialDialog = data }
    }

    fun onTutorialPlayClick() {
        val current = mHudState.tutorialDialog ?: return
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mParent.soundManager.playSound(MySoundEvent.SWEEP_OUT)
        AnalyticsTracker.log(
            Event.TUTORIAL_COMPLETED,
            mapOf(
                Parameter.LEVEL to mGame.level.mLevel,
                Parameter.TUTORIAL_TYPE to current.tutorial.name.lowercase(),
            )
        )
        mHudState.tutorialDialog = null
        val repo = (mParent as MainActivity).userProfileRepository

        when (current.tutorial) {
            LevelTutorial.COLOR_BUBBLE -> grantAndActivateBoosterIfFirstSeen(
                repo,
                mGame.level.mLevel,
                Item.COLOR_BALL,
                ActiveBooster.COLOR_BUBBLE
            )
            LevelTutorial.FIRE_BUBBLE -> grantAndActivateBoosterIfFirstSeen(
                repo,
                mGame.level.mLevel,
                Item.FIREBALL,
                ActiveBooster.FIRE_BUBBLE
            )
            LevelTutorial.BOMB_BUBBLE -> grantAndActivateBoosterIfFirstSeen(
                repo,
                mGame.level.mLevel,
                Item.BOMB,
                ActiveBooster.BOMB_BUBBLE
            )
            LevelTutorial.KEY_COLLECTION -> repo.markTutorialSeen(-1)
            LevelTutorial.DOUBLE_SHOOTER -> repo.markTutorialSeen(-2)
            else -> repo.markTutorialSeen(mGame.level.mLevel)
        }
    }

    private fun grantAndActivateBoosterIfFirstSeen(
        repo: UserProfileRepository,
        level: Int,
        itemName: String,
        booster: ActiveBooster
    ) {
        if (!repo.claimTutorialReward(level, itemName)) return
        (mGame as? MyGame)?.inputController?.postToGameThread {
            boosterManager.initBoosterText()
            boosterManager.toggleBooster(booster)
        }
    }

    private fun showWinDialog() {
        val level = mGame.level as MyLevel
        val activity = mParent as MainActivity
        val number = level.mLevel
        val score = level.mScore
        val stars = level.mStar
        mHudState.postOnMain { mHudState.showWinSaveFailed = false }
        activity.lifecycleScope.launch {
            val earlyReceipt = try { earlyWinSave?.await() ?: LevelResultReceipt(saved = true) }
                catch (error: Exception) {
                    com.ravlal.monkeypop.services.diagnostics.CrashReporter.recordNonFatal(
                        "early_win_save_failed",
                        error,
                        mapOf("level" to number.toString())
                    )
                    LevelResultReceipt(saved = false)
                }
            val finalReceipt = activity.userProfileRepository.recordLevelResult(
                number, stars, score
            )
            if (!finalReceipt.saved) {
                if (!exitRequested) mHudState.postOnMain { mHudState.showWinSaveFailed = true }
                return@launch
            }
            val reward = maxOf(earlyReceipt.coinReward, finalReceipt.coinReward)
            val firstClear = earlyReceipt.firstClear || finalReceipt.firstClear
            val newStarsEarned = (stars - levelStarsBeforeWin).coerceAtLeast(0)
            flushMissionDelta(
                won = true,
                starsEarned = stars,
                bonusCoinsEarned = reward,
                firstClear = firstClear,
                newStarsEarned = newStarsEarned
            )
            val milestoneReached = earlyReceipt.milestoneReached || finalReceipt.milestoneReached
            if (milestoneReached) {
                activity.pendingMilestoneLevel = number
            }
            val winDisplayReward = if (milestoneReached) {
                (reward - UserProfileEntity.LEVEL_MILESTONE_BONUS).coerceAtLeast(0)
            } else {
                reward
            }
            val bonusAdAmount = WinBonusAdPolicy.bonusAmount(reward)
            if (reward > 0 && AdManager.ADS_ENABLED && !activity.adManager.hasRewardAd(AdManager.Reward.BANANAS)) {
                activity.adManager.requestAd(AdManager.Reward.BANANAS)
            }
            AnalyticsTracker.log(
                Event.LEVEL_WON,
                mapOf(
                    Parameter.LEVEL to number,
                    Parameter.LEVEL_TYPE to level.mLevelType?.name?.lowercase(),
                    Parameter.SCORE to score,
                    Parameter.STARS to stars,
                    Parameter.REWARD_AMOUNT to reward,
                    Parameter.DURATION_MS to activePlayMillis,
                )
            )
            val baseData = WinDialogData(
                level = number,
                score = score,
                stars = stars,
                coinReward = winDisplayReward,
                milestoneReached = milestoneReached,
                bonusAdAmount = bonusAdAmount,
                bonusAdAvailable = WinBonusAdPolicy.canShowOffer(
                    adsEnabled = AdManager.ADS_ENABLED,
                    adLoaded = activity.adManager.hasRewardAd(AdManager.Reward.BANANAS),
                    alreadyClaimed = winBonusAdClaimed,
                    baseCoinReward = reward
                ),
                bonusAdClaimed = winBonusAdClaimed
            )
            mParent.soundManager.playSound(MySoundEvent.GAME_COMPLETE)
            val showResult = {
                if (!exitRequested) {
                    val freshAvailable = WinBonusAdPolicy.canShowOffer(
                        adsEnabled = AdManager.ADS_ENABLED,
                        adLoaded = activity.adManager.hasRewardAd(AdManager.Reward.BANANAS),
                        alreadyClaimed = winBonusAdClaimed,
                        baseCoinReward = reward
                    )
                    mHudState.winDialog = baseData.copy(bonusAdAvailable = freshAvailable)
                    com.ravlal.monkeypop.services.review.InAppReviewManager.maybeRequestReview(
                        activity = activity,
                        level = number,
                        stars = stars
                    )
                }
            }
            val isLastLevel = number >= UserProfileEntity.TOTAL_LEVELS
            if ((milestoneReached || isLastLevel) && reward > 0) {
                activity.adManager.showLevelInterstitial(showResult)
            } else showResult()
        }
    }

    fun onWinBonusAdClick() {
        val current = mHudState.winDialog ?: return
        if (!WinBonusAdPolicy.canTriggerClaim(
                adsEnabled = AdManager.ADS_ENABLED,
                alreadyClaimed = winBonusAdClaimed,
                inFlight = winBonusAdInFlight,
                leaving = exitRequested
            )
        ) return
        val activity = mParent as MainActivity
        val bonusAmount = current.bonusAdAmount.takeIf { it > 0 } ?: return
        val levelNum = current.level
        winBonusAdInFlight = true
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.postOnMain {
            mHudState.winDialog?.let { mHudState.winDialog = it.copy(bonusAdLoading = true) }
        }
        val shown = activity.adManager.showRewardAd(
            AdManager.Reward.BANANAS,
            object : AdManager.AdRewardListener {
                override fun onEarnReward(transactionId: String) {
                    winBonusAdClaimed = true
                    // Persist on repository scope so exiting immediately after the ad never drops the reward.
                    activity.userProfileRepository.enqueueDurableItemTransaction(
                        Item.COIN,
                        bonusAmount,
                        "$transactionId:win-bonus-ad",
                        "win-bonus-ad"
                    ) { committed ->
                        winBonusAdInFlight = false
                        if (committed) {
                            AnalyticsTracker.log(
                                Event.COINS_EARNED,
                                mapOf(
                                    Parameter.SOURCE to "win_bonus_ad",
                                    Parameter.AMOUNT to bonusAmount,
                                    Parameter.LEVEL to levelNum,
                                )
                            )
                            mParent.soundManager.playSound(MySoundEvent.PLAYER_WIN)
                            if (!exitRequested) {
                                mHudState.postOnMain {
                                    mHudState.winDialog?.let { dialog ->
                                        mHudState.winDialog = dialog.copy(
                                            coinReward = dialog.coinReward + bonusAmount,
                                            bonusAdAvailable = false,
                                            bonusAdClaimed = true,
                                            bonusAdLoading = false
                                        )
                                    }
                                }
                            }
                        } else {
                            winBonusAdClaimed = false
                            if (!exitRequested) {
                                mHudState.postOnMain {
                                    mHudState.winDialog?.let { dialog ->
                                        mHudState.winDialog = dialog.copy(
                                            bonusAdAvailable = activity.adManager.hasRewardAd(AdManager.Reward.BANANAS),
                                            bonusAdLoading = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                override fun onLossReward() {
                    winBonusAdInFlight = false
                    if (!exitRequested) {
                        mHudState.postOnMain {
                            mHudState.winDialog?.let { dialog ->
                                mHudState.winDialog = dialog.copy(
                                    bonusAdAvailable = WinBonusAdPolicy.canShowOffer(
                                        adsEnabled = AdManager.ADS_ENABLED,
                                        adLoaded = activity.adManager.hasRewardAd(AdManager.Reward.BANANAS),
                                        alreadyClaimed = winBonusAdClaimed,
                                        baseCoinReward = dialog.coinReward
                                    ),
                                    bonusAdLoading = false
                                )
                            }
                        }
                    }
                }
            }
        )
        if (!shown) {
            winBonusAdInFlight = false
            activity.adManager.requestAd(AdManager.Reward.BANANAS)
            mHudState.postOnMain {
                mHudState.winDialog?.let { dialog ->
                    mHudState.winDialog = dialog.copy(
                        bonusAdAvailable = false,
                        bonusAdLoading = false
                    )
                }
            }
        }
    }

    fun onWinSaveRetry() {
        if (exitRequested || !winStarted) return
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        showWinDialog()
    }

    fun onWinSaveExit() {
        if (exitRequested || !winStarted) return
        exitRequested = true
        val level = mGame.level as MyLevel
        // Queue the win for background retry so leaving to the map never discards earned progress.
        (mParent as MainActivity).userProfileRepository.enqueuePendingLevelResult(
            level.mLevel,
            level.mStar,
            level.mScore
        )
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.showWinSaveFailed = false
        (mGame as? MyGame)?.stopOnce() ?: mGame.stop()
        mOnExitToMap.run()
    }

    fun onWinNext() {
        if (exitRequested || !winDialogShown) return
        exitRequested = true
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.winDialog = null
        (mGame as? MyGame)?.stopOnce() ?: mGame.stop()
        mOnExitToMap.run()
    }

    /** Cancel an unused paid recovery when the player deliberately leaves the attempt. */
    fun cancelUnconsumedRecoveryPurchase() {
        if (recoveryTransactionId == null && recoveryTransactionAwaitingUse == null && !recoveryPurchasePending) return
        val activity = mParent as MainActivity
        activity.lifecycleScope.launch {
            activity.userProfileRepository.recoverInterruptedRecoveryPurchases()
            recoveryTransactionId = null
            recoveryTransactionAwaitingUse = null
            recoveryTransactionIsTime = false
            recoveryPurchaseResult = null
            recoveryPurchasePending = false
        }
    }

    private fun settleRecoveryPurchaseAfterUse() {
        val transactionId = recoveryTransactionAwaitingUse ?: return
        if (recoverySettlementPending) return
        recoverySettlementPending = true
        val activity = mParent as MainActivity
        activity.lifecycleScope.launch {
            val settled = activity.userProfileRepository.settleRecoveryPurchase(transactionId)
            if (settled && recoveryTransactionAwaitingUse == transactionId) {
                recoveryTransactionAwaitingUse = null
                recoveryTransactionIsTime = false
            }
            recoverySettlementPending = false
        }
    }

    private fun showLossDialog(
        boardBlocked: Boolean = false,
        balanceLost: Boolean = false,
        bombBlasted: Boolean = false
    ) {
        if (lossLifeCharged) return
        lossLifeCharged = true
        lossShiftWaitMillis = 0L
        recoveryPurchaseWaitMillis = 0L
        outOfMovesWatchdog.reset()
        clearCheckpoint()
        finishOfflineAttempt(won = false)
        flushMissionDelta(won = false)
        mBasicBubble.completeLevel(false, activePlayMillis)
        val failReason = when {
            bombBlasted -> "bomb_blasted"
            balanceLost -> "balance_lost"
            boardBlocked -> "board_blocked"
            (mGame.level as? MyLevel)?.isTimed == true && timedRemainingMillis <= 0L -> "out_of_time"
            else -> "out_of_moves"
        }
        AnalyticsTracker.log(
            Event.LEVEL_LOST,
            mapOf(
                Parameter.LEVEL to (mGame.level as MyLevel).mLevel,
                Parameter.LEVEL_TYPE to (mGame.level as MyLevel).mLevelType?.name?.lowercase(),
                Parameter.FAIL_REASON to failReason,
                Parameter.SCORE to (mGame.level as MyLevel).mScore,
                Parameter.DURATION_MS to activePlayMillis,
            )
        )
        mBubbleSystem.clearTargetHighlights()
        mHudState.postOnMain {
            mHudState.extraOfferDialog = null
            mHudState.lossBoardBlocked = boardBlocked
            mHudState.lossBalance = balanceLost
            mHudState.lossBombBlasted = bombBlasted
            mHudState.showLoss = true
        }
    }

    private fun finishOfflineAttempt(won: Boolean) {
        val result = offlineMetrics.finish(won) ?: return
        (mParent as MainActivity).userProfileRepository.recordOfflineAttemptFinished(
            won = result.won,
            shots = result.shots,
            successfulShots = result.successfulShots,
            bubblesPopped = result.bubblesPopped
        )
    }

    fun onLossDialogShown() {
        mParent.soundManager.playSound(MySoundEvent.PLAYER_LOSS)
    }

    fun onLossDialogDismissed() {
        if (exitRequested || !lossLifeCharged) return
        exitRequested = true
        mParent.soundManager.playSound(MySoundEvent.SWEEP_OUT)
        mHudState.showLoss = false
        (mGame as? MyGame)?.stopOnce() ?: mGame.stop()
        mOnExitToMap.run()
    }

    private fun offerAdMoves(extraTime: Boolean = false) {
        if (!adOfferAvailable) {
            timedExtraOffer = false
            showLossDialog()
            return
        }
        val levelType = (mGame.level as MyLevel).mLevelType
        val remaining = mBubbleSystem.highlightRemainingTargets()
        val isCollect = levelType?.isCollect == true
        val isKey = levelType == LevelType.KEY_COLLECTION
        val isNearMiss = NearMissPolicy.isNearMiss(remaining, isCollect || isKey)
        val badgeText = NearMissPolicy.badgeText(remaining, isCollect, isKey)
        mHudState.postOnMain {
            mHudState.extraOfferDialog = ExtraOfferDialogData(
                extraTime = extraTime,
                coinBalance = null,
                canWatchAd = true,
                isNearMiss = isNearMiss,
                targetBadgeText = badgeText
            )
        }
    }

    fun onExtraMoveBuyWithCoins() {
        val offer = mHudState.extraOfferDialog ?: return
        if (offer.coinBalance == null || !awaitingMoves || exitRequested || winStarted) return
        mHudState.extraOfferDialog = null
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mBubbleSystem.clearTargetHighlights()
        if (offer.extraTime) timedExtraOffer = true
        purchaseRequested = true
    }

    fun onExtraMoveWatchAd() {
        val offer = mHudState.extraOfferDialog ?: return
        if (!offer.canWatchAd || !awaitingMoves || exitRequested || winStarted) return
        mHudState.extraOfferDialog = null
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mBubbleSystem.clearTargetHighlights()
        if (offer.extraTime) timedExtraOffer = true
        showRewardedAd()
    }

    fun onExtraMoveQuit() {
        val offer = mHudState.extraOfferDialog ?: return
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.extraOfferDialog = null
        AnalyticsTracker.log(
            if (offer.extraTime) Event.EXTRA_TIME_DECLINED else Event.EXTRA_MOVE_DECLINED,
            mapOf(Parameter.LEVEL to (mGame.level as MyLevel).mLevel, Parameter.PAYMENT_METHOD to offer.paymentMethod)
        )
        timedExtraOffer = false
        timedMoveOffer = false
        showLossDialog()
    }

    fun onRetryAd() {
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.showError = false
        if (recoveryTransactionId != null) {
            if (awaitingMoves && !exitRequested && !winStarted && !lossLifeCharged && !mBubbleSystem.isCleared) {
                purchaseRequested = true
            } else {
                onErrorQuit()
            }
            return
        }
        if (exitRequested || winStarted || lossLifeCharged) return
        val activity = mParent as MainActivity
        if (!AdManager.ADS_ENABLED) {
            onErrorQuit()
            return
        }
        val adManager = activity.adManager
        val loadAndShow = {
            if (!exitRequested && !winStarted && !lossLifeCharged && !activity.isFinishing && !activity.isDestroyed) {
                activity.initializeAdsAfterConsent()
                adManager.requestAd(AdManager.Reward.MOVES)
                mParent.lifecycleScope.launch {
                    kotlinx.coroutines.delay(1_000)
                    if (exitRequested || winStarted || lossLifeCharged) return@launch
                    if (adManager.hasRewardAd(AdManager.Reward.MOVES)) {
                        showRewardedAd()
                    } else {
                        onErrorQuit()
                    }
                }
            }
        }
        if (ConsentManager.adsConsentGranted.value) {
            loadAndShow()
        } else {
            ConsentManager.gatherConsent(activity) { canRequestAds ->
                if (canRequestAds) {
                    loadAndShow()
                } else if (!exitRequested && !winStarted && !lossLifeCharged) {
                    onErrorQuit()
                }
            }
        }
    }

    fun onErrorQuit() {
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.showError = false
        val wasPurchaseError = recoveryTransactionId != null
        cancelUnconsumedRecoveryPurchase()
        timedMoveOffer = false
        if (wasPurchaseError) {
            timedExtraOffer = false
            showLossDialog()
        } else {
            gameEvent(MyGameEvent.GAME_OVER)
        }
    }

    private fun showRewardedAd(): Boolean {
        val adManager = (mParent as MainActivity).adManager
        mGame.gameEngine.pauseGame()
        val isConnected = adManager.showRewardAd(AdManager.Reward.MOVES, this)
        if (isConnected) {
            // Only consume the one-per-attempt ad offer once an ad actually launched.
            adOfferAvailable = false
        } else {
            mGame.gameEngine.resumeGame()
            mParent.soundManager.playSound(MySoundEvent.SWEEP_IN)
            mHudState.postOnMain { mHudState.showError = true }
        }
        return isConnected
    }

    private fun grantExtraTimeRecovery() {
        timedExtraOffer = false
        timedMoveOffer = false
        awaitingMoves = false
        lossShiftWaitMillis = 0L
        recoveryPurchaseWaitMillis = 0L
        outOfMovesWatchdog.reset()
        mBubbleSystem.clearTargetHighlights()
        mHudState.postOnMain {
            mHudState.extraOfferDialog = null
        }
        timedRemainingMillis = EXTRA_TIME_SECONDS * 1000L
        timedRunning = true
        publishTime(EXTRA_TIME_SECONDS)
        val currentLevel = mGame.level as? MyLevel
        if (currentLevel != null &&
            ExtraTimeRecoveryPolicy.shouldAlsoGrantMoves(
                remainingMoves = currentLevel.mMove,
                hasQueuedBubble = mBasicBubble.bubbleQueue.hasBubble()
            )
        ) {
            gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
        } else {
            mState = GameControllerState.WAITING
            mBasicBubble.enable = true
            boosterManager.setEnable(true)
            checkpointSaveRequested = true
        }
    }

    override fun onEarnReward(transactionId: String) {
        mGame.gameEngine.resumeGame()
        if (exitRequested || winStarted || lossLifeCharged) return
        val levelNum = (mGame.level as MyLevel).mLevel
        if (timedExtraOffer) {
            AnalyticsTracker.log(
                Event.EXTRA_TIME_ACCEPTED,
                mapOf(Parameter.LEVEL to levelNum, Parameter.PAYMENT_METHOD to "ad")
            )
            grantExtraTimeRecovery()
            return
        }
        AnalyticsTracker.log(
            Event.EXTRA_MOVE_ACCEPTED,
            mapOf(Parameter.LEVEL to levelNum, Parameter.PAYMENT_METHOD to "ad")
        )
        gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
    }

    override fun onLossReward() {
        mGame.gameEngine.resumeGame()
        if (exitRequested || winStarted || lossLifeCharged) return
        gameEvent(MyGameEvent.GAME_OVER)
    }

    private companion object {
        const val EXTRA_TIME_SECONDS = 5
        const val LOSS_SHIFT_TIMEOUT_MS = 2_500L
        const val RECOVERY_PURCHASE_TIMEOUT_MS = 8_000L
    }
}
