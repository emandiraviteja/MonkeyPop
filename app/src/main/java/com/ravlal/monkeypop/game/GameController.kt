package com.ravlal.monkeypop.game

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.ravlal.monkeypop.services.ads.AdManager
import com.ravlal.monkeypop.MainActivity
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.game.bonus.BonusSystem
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.game.effect.WinTextEffect
import com.ravlal.monkeypop.game.player.BasicBubble
import com.ravlal.monkeypop.game.player.booster.BoosterManager
import com.ravlal.monkeypop.shop.Item
import com.ravlal.monkeypop.game.level.BalanceRules
import com.ravlal.monkeypop.game.level.LevelTutorial
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.services.sound.MySoundEvent
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.entity.GameObject
import com.ravlal.ravlal_gameengine.entity.particles.ParticleSystem
import com.ravlal.ravlal_gameengine.event.GameEvent
import com.ravlal.ravlal_gameengine.ui.GameActivity
import com.ravlal.monkeypop.ui.state.ActiveBooster
import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.ui.state.StartDialogData
import com.ravlal.monkeypop.ui.state.TutorialDialogData
import com.ravlal.monkeypop.ui.state.WinDialogData

class GameController(
    game: Game,
    private val mHudState: GameHudState,
    private val mOnExitToMap: Runnable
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
    @Volatile private var winStarted: Boolean = false
    @Volatile private var winDialogShown: Boolean = false
    @Volatile private var lossLifeCharged: Boolean = false
    @Volatile private var startDialogPending: Boolean = false
    @Volatile private var exitRequested: Boolean = false

    init {
        val confettiId = intArrayOf(
            R.drawable.confetti_blue,
            R.drawable.confetti_green,
            R.drawable.confetti_pink,
            R.drawable.confetti_yellow
        )
        mLeftConfetti = ParticleSystem(game, confettiId, 50)
            .setDurationPerParticle(1500)
            .setEmissionRate(30)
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
        mRightConfetti = ParticleSystem(game, confettiId, 50)
            .setDurationPerParticle(1500)
            .setEmissionRate(30)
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
                if (!mBubbleSystem.isCleared && BalanceRules.isLost(l, r, balanceLimit)) balanceFailed = true
            }
        }
        mState = GameControllerState.SHIFT_BUBBLE
        mTotalMillis = 0L
        mLeftConfetti.addToGame()
        mRightConfetti.addToGame()
    }

    val isFinishing: Boolean
        get() = winStarted || lossLifeCharged || exitRequested

    val playing: Boolean
        get() = mState == GameControllerState.WAITING && !startDialogPending &&
            !winStarted && !exitRequested && !lossLifeCharged && !balanceFailed && !mBubbleSystem.isCleared &&
            !mBubbleSystem.isLauncherMoving &&
            mHudState.showMoves && mHudState.tutorialDialog == null && !mHudState.showLoss &&
            !mHudState.showAdExtraMove && !mHudState.showError && !awaitingMoves && !timerExpiryPending

    private var balanceFailed = false
    @Volatile private var awaitingMoves = false
    private var launcherTurnPending = false
    private var blockedCheckFrames = 0
    private var timedRemainingMillis = 0L
    @Volatile private var timedRunning = false
    @Volatile private var timedExtraOffer = false
    @Volatile private var timedMoveOffer = false
    @Volatile private var timerExpiryPending = false
    private var expirySettleFrames = 0
    private var publishedTime = -1

    @Synchronized private fun publishTime(seconds: Int) {
        if (publishedTime != seconds) {
            publishedTime = seconds
            mHudState.updateTime(seconds)
        }
    }

    override fun onUpdate(elapsedMillis: Long) {
        if (mState == GameControllerState.WAITING && !mHudState.showPause && !exitRequested &&
            !winStarted && !lossLifeCharged && !mBubbleSystem.isShifting) {
            if (mBubbleSystem.animateLauncher(elapsedMillis)) blockedCheckFrames = 2
        }
        if (balanceFailed && !winStarted && !exitRequested && !lossLifeCharged &&
            mState == GameControllerState.WAITING && !mBasicBubble.isShotPendingOrInFlight && !mBubbleSystem.isShifting) {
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
            }
        }
        // Resolve an already fired shot before deciding whether time ran out.
        if (timerExpiryPending && mState == GameControllerState.WAITING &&
            !mBasicBubble.isShotPendingOrInFlight && !mBubbleSystem.isShifting) {
            if (--expirySettleFrames <= 0) {
                timerExpiryPending = false
                timedExtraOffer = true
                gameEvent(MyGameEvent.GAME_OVER)
            }
        }
        if (blockedCheckFrames > 0 && !mBubbleSystem.isLauncherMoving && !mBasicBubble.isShotPendingOrInFlight && !mBubbleSystem.isShifting && --blockedCheckFrames == 0) {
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
            if (awaitingMoves && !exitRequested && !winStarted && !mBubbleSystem.isCleared) {
                val repo = (mParent as MainActivity).userProfileRepository
                if (repo.spendCoins(UserProfileEntity.EXTRA_MOVES_PRICE)) {
                    if ((mGame.level as? MyLevel)?.isTimed == true) {
                        val wasTimeOffer = timedExtraOffer
                        timedExtraOffer = false
                        timedMoveOffer = false
                        if (wasTimeOffer) {
                            awaitingMoves = false
                            timedRemainingMillis = EXTRA_TIME_SECONDS * 1000L
                            timedRunning = true
                            mBasicBubble.enable = true
                            boosterManager.setEnable(true)
                            publishTime(EXTRA_TIME_SECONDS)
                        } else {
                            // Move offers must go through the counter so the player receives all 5 moves.
                            timedRunning = true
                            mState = GameControllerState.WAITING
                            gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
                        }
                    } else {
                        gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
                    }
                } else {
                    offerAdMoves()
                }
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
                    mBasicBubble.removeFromGame()
                    mBubbleSystem.clearBubble()
                    mHudState.postOnMain { mHudState.showBoosterBar = false }
                    mWinText.activate()
                    createConfetti(2000L)
                    mGame.soundManager.playSound(MySoundEvent.PLAYER_WIN)
                    mState = GameControllerState.BONUS_TIME
                    mTotalMillis = 0L
                }
            }
            GameControllerState.PLAYER_LOSS -> {
                if (mBubbleSystem.isShifting) {
                    return
                }
                mTotalMillis += elapsedMillis
                if (mTotalMillis >= 500L) {
                    mState = GameControllerState.WAITING
                    mTotalMillis = 0L
                    if (balanceFailed) {
                        showLossDialog(balanceLost = true)
                        return
                    }
                    if (timedExtraOffer) {
                        val balance = (mParent as MainActivity).userProfileRepository
                            .getItemNum(Item.COIN)
                        if (coinOfferAvailable && balance >= UserProfileEntity.EXTRA_MOVES_PRICE) {
                            coinOfferAvailable = false
                            mHudState.postOnMain {
                                mHudState.moveOfferBalance = balance
                            }
                        } else if (adOfferAvailable) {
                            adOfferAvailable = false
                            timedExtraOffer = false
                            mHudState.postOnMain { mHudState.showExtraTime = true }
                        } else {
                            timedExtraOffer = false
                            showLossDialog()
                        }
                        return
                    }
                    if (coinOfferAvailable) {
                        coinOfferAvailable = false
                        val balance = (mParent as MainActivity).userProfileRepository.getItemNum(Item.COIN)
                        if (balance >= UserProfileEntity.EXTRA_MOVES_PRICE) {
                            mHudState.postOnMain { mHudState.moveOfferBalance = balance }
                            return
                        }
                    }
                    offerAdMoves()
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
                launcherTurnPending = true
                (mGame as MyGame).inputController.shotInFlight = true
            }
            MyGameEvent.BUBBLE_RETURNED -> launcherTurnPending = false
            MyGameEvent.BUBBLE_CONSUMED, MyGameEvent.BOOSTER_CONSUMED -> {
                if (launcherTurnPending && !winStarted && !lossLifeCharged) mBubbleSystem.advanceLauncherTurn()
                launcherTurnPending = false
                mBubbleSystem.finishBalanceTurn()
                (mGame as MyGame).inputController.shotInFlight = false
                if (gameEvent == MyGameEvent.BOOSTER_CONSUMED) boosterManager.consumeBooster()
            }
            MyGameEvent.EMIT_CONFETTI -> createConfetti(800L)
            MyGameEvent.GAME_WIN -> {
                if (winStarted || exitRequested || lossLifeCharged) return
                winStarted = true
                timerExpiryPending = false
                timedRunning = false
                mTotalMillis = 0L
                (mGame as MyGame).dismissPauseForResult()
                mBasicBubble.enable = false
                boosterManager.setEnable(false)
                mState = GameControllerState.PLAYER_WIN
            }
            MyGameEvent.GAME_OVER -> {
                if (winStarted || exitRequested || lossLifeCharged || mState == GameControllerState.PLAYER_LOSS) return
                if (mBubbleSystem.isCleared && (mGame.level as MyLevel).mLevelType?.isCollect != true) return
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
                mTotalMillis = 0L
                (mGame as MyGame).dismissPauseForResult()
                mBasicBubble.enable = false
                boosterManager.setEnable(false)
                mState = GameControllerState.PLAYER_LOSS
            }
            MyGameEvent.SHOW_WIN_DIALOG -> {
                if (winDialogShown) return
                winDialogShown = true
                mHudState.postOnMain {
                    mHudState.showStateBar = false
                    mHudState.showMoves = false
                }
                showWinDialog()
            }
            MyGameEvent.ADD_EXTRA_MOVE -> {
                awaitingMoves = false
                if (timedMoveOffer) {
                    timedMoveOffer = false
                    timedRunning = true
                }
                mState = GameControllerState.WAITING
                mBasicBubble.enable = true
                boosterManager.setEnable(true)
            }
            else -> {}
        }
    }

    private fun createConfetti(duration: Long) {
        mLeftConfetti.setDuration(duration).emit()
        mRightConfetti.setDuration(duration).emit()
    }

    private fun showStartDialog() {
        val level = mGame.level as MyLevel
        val levelType = level.mLevelType ?: return
        val data = StartDialogData(
            level = level.mLevel,
            titleRes = levelType.targetStringId,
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
            showTimedObjective = level.isTimed && levelType != LevelType.TIMED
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
        if ((mGame.level as MyLevel).mLevelTutorial != null) {
            showTutorialDialog()
        }
    }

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
        mHudState.postOnMain { mHudState.tutorialDialog = data }
    }

    fun onTutorialPlayClick() {
        val current = mHudState.tutorialDialog ?: return
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mParent.soundManager.playSound(MySoundEvent.SWEEP_OUT)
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
        activity.lifecycleScope.launch {
            val reward = activity.userProfileRepository.recordLevelResult(
                number, stars, score
            )
            if (reward < 0) {
                if (!exitRequested) android.app.AlertDialog.Builder(activity)
                    .setTitle("Progress could not be saved")
                    .setMessage("Retry saving this level?")
                    .setCancelable(false)
                    .setPositiveButton("Retry") { _, _ -> showWinDialog() }
                    .setNegativeButton("Map") { _, _ -> (mGame as MyGame).quitToMap() }
                    .show()
                return@launch
            }
            val data = WinDialogData(number, score, stars, reward)
            mParent.soundManager.playSound(MySoundEvent.GAME_COMPLETE)
            val showResult = { if (!exitRequested) mHudState.winDialog = data }
            if (reward > 0 && number % 10 == 0) {
                activity.adManager.showLevelInterstitial(showResult)
            } else showResult()
        }
    }

    fun onWinNext() {
        if (exitRequested || !winDialogShown) return
        exitRequested = true
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.winDialog = null
        (mGame as? MyGame)?.stopOnce() ?: mGame.stop()
        mOnExitToMap.run()
    }

    private fun showLossDialog(boardBlocked: Boolean = false, balanceLost: Boolean = false) {
        if (lossLifeCharged) return
        lossLifeCharged = true
        mHudState.postOnMain {
            mHudState.lossBoardBlocked = boardBlocked
            mHudState.lossBalance = balanceLost
            mHudState.showLoss = true
        }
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

    private fun offerAdMoves() {
        if (!adOfferAvailable) {
            showLossDialog()
            return
        }
        adOfferAvailable = false
        mHudState.postOnMain { mHudState.showAdExtraMove = true }
    }

    fun onCoinMoveChoice(buy: Boolean) {
        if (mHudState.moveOfferBalance == null || !awaitingMoves || exitRequested || winStarted) return
        mHudState.moveOfferBalance = null
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        if (buy) {
            purchaseRequested = true
        } else if (timedExtraOffer) {
            adOfferAvailable = false
            timedExtraOffer = false
            mHudState.showExtraTime = true
        } else {
            offerAdMoves()
        }
    }

    fun onExtraMoveWatchAd() {
        if (!mHudState.showAdExtraMove && !mHudState.showExtraTime) return
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        val isExtraTime = mHudState.showExtraTime
        mHudState.showAdExtraMove = false
        mHudState.showExtraTime = false
        if (isExtraTime) timedExtraOffer = true
        showRewardedAd()
    }

    fun onExtraMoveQuit() {
        if (!mHudState.showAdExtraMove && !mHudState.showExtraTime) return
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.showAdExtraMove = false
        val isExtraTime = mHudState.showExtraTime
        mHudState.showExtraTime = false
        if (isExtraTime) {
            timedExtraOffer = false
            showLossDialog()
            return
        }
        timedMoveOffer = false
        gameEvent(MyGameEvent.GAME_OVER)
    }

    fun onRetryAd() {
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.showError = false
        val adManager = (mParent as MainActivity).adManager
        adManager.requestAd(AdManager.Reward.MOVES)
        showRewardedAd()
    }

    fun onErrorQuit() {
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.showError = false
        timedMoveOffer = false
        gameEvent(MyGameEvent.GAME_OVER)
    }

    private fun showRewardedAd() {
        val adManager = (mParent as MainActivity).adManager
        mGame.gameEngine.pauseGame()
        val isConnected = adManager.showRewardAd(AdManager.Reward.MOVES, this)
        if (!isConnected) {
            mGame.gameEngine.resumeGame()
            mParent.soundManager.playSound(MySoundEvent.SWEEP_IN)
            mHudState.postOnMain { mHudState.showError = true }
        }
    }

    override fun onEarnReward() {
        mGame.gameEngine.resumeGame()
        if (timedExtraOffer) {
            timedExtraOffer = false
            awaitingMoves = false
            timedRemainingMillis = EXTRA_TIME_SECONDS * 1000L
            timedRunning = true
            mBasicBubble.enable = true
            boosterManager.setEnable(true)
            publishTime(EXTRA_TIME_SECONDS)
            return
        }
        gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
    }

    override fun onLossReward() {
        mGame.gameEngine.resumeGame()
        gameEvent(MyGameEvent.GAME_OVER)
    }

    private companion object {
        const val EXTRA_TIME_SECONDS = 5
    }
}
