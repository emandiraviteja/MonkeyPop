package com.ravlal.monkeypop.game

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
        mState = GameControllerState.SHIFT_BUBBLE
        mTotalMillis = 0L
        mLeftConfetti.addToGame()
        mRightConfetti.addToGame()
    }

    val isFinishing: Boolean
        get() = winStarted || lossLifeCharged || exitRequested

    val playing: Boolean
        get() = mState == GameControllerState.WAITING && !startDialogPending &&
            !winStarted && !exitRequested && !lossLifeCharged && !mBubbleSystem.isCleared &&
            mHudState.showMoves && mHudState.tutorialDialog == null && !mHudState.showLoss &&
            !mHudState.showAdExtraMove && !mHudState.showError && !awaitingMoves

    @Volatile private var awaitingMoves = false
    private var blockedCheckFrames = 0

    override fun onUpdate(elapsedMillis: Long) {
        if (blockedCheckFrames > 0 && !mBubbleSystem.isShifting && --blockedCheckFrames == 0) {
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
                    gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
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
            MyGameEvent.BUBBLE_SHOT, MyGameEvent.BOOSTER_SHOT ->
                (mGame as MyGame).inputController.shotInFlight = true
            MyGameEvent.BUBBLE_CONSUMED, MyGameEvent.BOOSTER_CONSUMED -> {
                (mGame as MyGame).inputController.shotInFlight = false
                if (gameEvent == MyGameEvent.BOOSTER_CONSUMED) boosterManager.consumeBooster()
            }
            MyGameEvent.EMIT_CONFETTI -> createConfetti(800L)
            MyGameEvent.GAME_WIN -> {
                if (winStarted || exitRequested || lossLifeCharged) return
                winStarted = true
                mTotalMillis = 0L
                (mGame as MyGame).dismissPauseForResult()
                mBasicBubble.enable = false
                boosterManager.setEnable(false)
                mState = GameControllerState.PLAYER_WIN
            }
            MyGameEvent.GAME_OVER -> {
                if (winStarted || exitRequested || lossLifeCharged || mState == GameControllerState.PLAYER_LOSS) return
                if (mBubbleSystem.isCleared && (mGame.level as MyLevel).mLevelType == LevelType.POP_BUBBLE) return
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
            targetCount = level.mTarget,
            monkeyDrawableRes = levelType.animalDrawableId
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
        mBasicBubble.enable = true
        boosterManager.setEnable(true)
        if ((mGame.level as MyLevel).mLevelTutorial != null) {
            showTutorialDialog()
        }
    }

    private fun showTutorialDialog() {
        val repo: UserProfileRepository = (mParent as MainActivity).userProfileRepository
        val levelNum = mGame.level.mLevel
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
        val repo = (mParent as MainActivity).userProfileRepository
        val coinReward = repo.recordLevelResult(
            level.mLevel,
            level.mStar,
            level.mScore,
            WinDialogData.coinRewardForLevel(level.mLevel)
        )
        val data = WinDialogData(level.mLevel, level.mScore, level.mStar, coinReward)
        mParent.soundManager.playSound(MySoundEvent.GAME_COMPLETE)
        mHudState.postOnMain {
            val showResult = { if (!exitRequested) mHudState.winDialog = data }
            if (coinReward > 0 && level.mLevel % 10 == 0) {
                (mParent as MainActivity).adManager.showLevelInterstitial(showResult)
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

    private fun showLossDialog(boardBlocked: Boolean = false) {
        if (lossLifeCharged) return
        lossLifeCharged = true
        mHudState.postOnMain {
            mHudState.lossBoardBlocked = boardBlocked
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
        if (buy) purchaseRequested = true else offerAdMoves()
    }

    fun onExtraMoveWatchAd() {
        if (!mHudState.showAdExtraMove) return
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.showAdExtraMove = false
        showRewardedAd()
    }

    fun onExtraMoveQuit() {
        if (!mHudState.showAdExtraMove) return
        mParent.soundManager.playSound(MySoundEvent.BUTTON_CLICK)
        mHudState.showAdExtraMove = false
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
        gameEvent(MyGameEvent.ADD_EXTRA_MOVE)
    }

    override fun onLossReward() {
        mGame.gameEngine.resumeGame()
        gameEvent(MyGameEvent.GAME_OVER)
    }
}
