package com.ravlal.monkeypop.game

import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.MainActivity
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.game.counter.MoveCounter
import com.ravlal.monkeypop.game.counter.ProgressBarCounter
import com.ravlal.monkeypop.game.counter.ScoreCounter
import com.ravlal.monkeypop.game.counter.combo.ComboCounter
import com.ravlal.monkeypop.game.counter.target.CollectTargetCounter
import com.ravlal.monkeypop.game.counter.target.PopTargetCounter
import com.ravlal.monkeypop.game.effect.ComboJuiceController
import com.ravlal.monkeypop.game.input.InputController
import com.ravlal.monkeypop.game.level.LevelType
import com.ravlal.monkeypop.game.level.MyLevel
import com.ravlal.monkeypop.services.performance.DevicePerformanceMonitor
import com.ravlal.monkeypop.services.sound.MySoundManager
import com.ravlal.ravlal_gameengine.Game
import com.ravlal.ravlal_gameengine.GameView
import com.ravlal.ravlal_gameengine.ui.GameActivity
import com.ravlal.monkeypop.ui.state.GameHudState
import java.util.concurrent.atomic.AtomicBoolean

class MyGame(
    activity: GameActivity,
    gameView: GameView,
    level: Int,
    val hudState: GameHudState,
    private val mOnExitToMap: Runnable,
    preloadedCheckpoint: GameAttemptCheckpoint? = null
) : Game(activity, gameView) {

    private var quitToMapRequested = false
    private val stopRequested = AtomicBoolean(false)

    val inputController: InputController
    val gameController: GameController
    val comboJuice: ComboJuiceController

    init {
        setPixelFactor(BubbleSystem.DESIGN_WIDTH)
        inputController = InputController(this)
        setTouchController(inputController)
        setSoundManager(gameActivity.soundManager)
        setLevel(gameActivity.levelManager.getLevel(level))

        val myLevel = getLevel() as MyLevel
        val profileRepo = (activity as? MainActivity)?.userProfileRepository
        hudState.colorAssistEnabled = profileRepo?.isColorAssistEnabled == true
        hudState.reducedMotionEnabled = profileRepo?.isReducedMotionEnabled == true
        hudState.performanceTier = DevicePerformanceMonitor.refresh(activity)
        val levelType = requireNotNull(myLevel.mLevelType) { "LevelType missing for level ${myLevel.mLevel}" }
        hudState.level = myLevel.mLevel
        hudState.isTimedLevel = myLevel.isTimed
        hudState.hasMagnetZone = levelType == LevelType.MAGNET_ZONES
        hudState.hasPortalPair = levelType == LevelType.PORTAL_PAIR
        hudState.timeSeconds = myLevel.mTimeLimitSeconds
        hudState.targetDrawableRes = when (levelType) {
            LevelType.KEY_COLLECTION -> R.drawable.target_pop
            LevelType.COLLECT_ITEM, LevelType.COLLECT_GATE_TIMED, LevelType.SPREADING_SAP -> R.drawable.banana
            LevelType.TRIPLE_BALANCE, LevelType.DOUBLE_BALANCE, LevelType.MOVING_BALANCE, LevelType.MOVING_LAUNCHER, LevelType.BALANCE_SCALES, LevelType.BALANCE_SCALES_TIGHT, LevelType.DOUBLE_SHOOTER, LevelType.POP_BUBBLE, LevelType.DROP_RESCUE, LevelType.LOCKED, LevelType.OBSTACLE, LevelType.MIXED, LevelType.TIMED, LevelType.SHIFTING_HEX, LevelType.BLACKOUT_SHOTS, LevelType.MAGNET_ZONES,
            LevelType.GRAVITY_FLIP, LevelType.COLOR_CHAIN, LevelType.PORTAL_PAIR, LevelType.MOVING_GATE, LevelType.BUBBLE_SHIELD, LevelType.ECHO_SHOT, LevelType.DECOY_BUBBLES, LevelType.RISING_TIDE, LevelType.COLOR_RELAY, LevelType.PULSE_WAVE, LevelType.DECOY_GATE_TIMED,
            LevelType.TICKING_BOMB, LevelType.CHAMELEON, LevelType.BOMB_CHAMELEON, LevelType.ICE_SHELL, LevelType.SPLASH_PAINT -> levelType.targetDrawableId
        }

        hudState.keysRemaining = if (levelType == LevelType.KEY_COLLECTION) myLevel.mBubble.count { it == 'z' } else -1

        comboJuice = ComboJuiceController(this, gameView)
        comboJuice.addToGame()
        gameController = GameController(this, hudState, mOnExitToMap, preloadedCheckpoint)
        gameController.addToGame()
        MoveCounter(this).addToGame()
        ComboCounter(this).addToGame()
        ScoreCounter(this).addToGame()
        ProgressBarCounter(this).addToGame()
        setTargetCounter(levelType)
    }

    private fun setTargetCounter(levelType: LevelType) {
        when (levelType) {
            LevelType.TRIPLE_BALANCE, LevelType.DOUBLE_BALANCE, LevelType.MOVING_BALANCE, LevelType.MOVING_LAUNCHER, LevelType.BALANCE_SCALES, LevelType.BALANCE_SCALES_TIGHT, LevelType.DOUBLE_SHOOTER, LevelType.KEY_COLLECTION, LevelType.POP_BUBBLE, LevelType.DROP_RESCUE, LevelType.LOCKED, LevelType.OBSTACLE, LevelType.MIXED, LevelType.TIMED, LevelType.SHIFTING_HEX, LevelType.BLACKOUT_SHOTS, LevelType.MAGNET_ZONES,
            LevelType.GRAVITY_FLIP, LevelType.COLOR_CHAIN, LevelType.PORTAL_PAIR, LevelType.MOVING_GATE, LevelType.BUBBLE_SHIELD, LevelType.ECHO_SHOT, LevelType.DECOY_BUBBLES, LevelType.RISING_TIDE, LevelType.COLOR_RELAY, LevelType.PULSE_WAVE, LevelType.DECOY_GATE_TIMED,
            LevelType.TICKING_BOMB, LevelType.CHAMELEON, LevelType.BOMB_CHAMELEON, LevelType.ICE_SHELL, LevelType.SPLASH_PAINT -> PopTargetCounter(this).addToGame()
            LevelType.COLLECT_ITEM, LevelType.COLLECT_GATE_TIMED, LevelType.SPREADING_SAP -> CollectTargetCounter(this).addToGame()
        }
    }

    fun quitToMap() {
        if (quitToMapRequested) return
        quitToMapRequested = true
        hudState.showPause = false
        gameController.discardCheckpoint()
        gameController.cancelUnconsumedRecoveryPurchase()
        stopOnce()
        mOnExitToMap.run()
    }

    /** Engine shutdown may be requested by the result callback and Compose disposal. */
    fun stopOnce() {
        if (stopRequested.compareAndSet(false, true)) {
            stop()
        }
    }

    override fun onStart() {
        gameActivity.soundManager.loadMusic(R.raw.happy_adventure)
    }

    private var backgroundPaused = false

    fun pauseForBackground() {
        inputController.cancelGesture()
        if (stopRequested.get() || !gameEngine.isRunning) return
        if (gameEngine.isPaused) {
            // A manual pause stays open. If a result dismisses it while away,
            // foregrounding the activity must still restart the result animation.
            if (hudState.showPause) backgroundPaused = true
            return
        }
        backgroundPaused = true
        gameEngine.pauseGame()
    }

    fun resumeFromBackground() {
        val tier = DevicePerformanceMonitor.refresh(gameActivity)
        hudState.postOnMain { hudState.performanceTier = tier }
        if (!backgroundPaused) return
        backgroundPaused = false
        if (stopRequested.get()) return
        if (gameController.playing) {
            // Keep the loop frozen until the player explicitly resumes.
            hudState.requiresResumeTap = true
            showPauseDialog()
        } else if (!hudState.showPause) {
            gameEngine.resumeGame()
        }
    }

    @Volatile private var interruptionPausePending = false

    fun pauseForInterruption() {
        if (stopRequested.get() || !gameController.playing || gameEngine.isPaused) return
        interruptionPausePending = true
        try {
            pause()
        } finally {
            interruptionPausePending = false
        }
    }

    fun resumeFromDialog() {
        if (backgroundPaused || stopRequested.get() || !hudState.showPause) return
        val tier = DevicePerformanceMonitor.refresh(gameActivity)
        hudState.postOnMain { hudState.performanceTier = tier }
        inputController.cancelGesture()
        hudState.requiresResumeTap = false
        hudState.showPause = false
        resume()
    }

    fun dismissPauseForResult() {
        hudState.postOnMain {
            if (hudState.showPause) {
                hudState.requiresResumeTap = false
                hudState.showQuitConfirm = false
                hudState.showPause = false
                if (!backgroundPaused && !stopRequested.get()) resume()
            }
        }
    }

    override fun onPause() {
        inputController.cancelGesture()
        val requireTap = interruptionPausePending
        interruptionPausePending = false
        hudState.postOnMain {
            if (gameController.playing) {
                if (requireTap) hudState.requiresResumeTap = true
                showPauseDialog()
            } else if (!backgroundPaused && !stopRequested.get()) {
                resume()
            }
        }
    }

    private fun showPauseDialog() {
        val soundManager = gameActivity.soundManager as MySoundManager
        hudState.musicEnabled = soundManager.musicState
        hudState.soundEnabled = soundManager.soundState
        hudState.showPause = true
    }

    override fun onStop() {
        gameActivity.soundManager.unloadMusic()
        gameActivity.soundManager.loadMusic(R.raw.happy_and_joyful_children)
    }
}
