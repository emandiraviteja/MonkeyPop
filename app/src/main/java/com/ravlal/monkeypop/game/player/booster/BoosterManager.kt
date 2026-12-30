package com.ravlal.monkeypop.game.player.booster

import com.ravlal.monkeypop.MainActivity
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.ui.state.ActiveBooster
import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.game.MyGame
import java.util.UUID
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.shop.Item
import com.ravlal.monkeypop.services.analytics.AnalyticsTracker
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Event
import com.ravlal.monkeypop.services.analytics.FirebaseAnalyticsEvents.Parameter
import com.ravlal.ravlal_gameengine.Game

class BoosterManager(
    bubbleSystem: BubbleSystem,
    game: Game,
    private val canActivateBetweenShots: () -> Boolean
) {

    private val activity: MainActivity = game.gameActivity as MainActivity
    private val myGame: MyGame = game as MyGame
    private val mProfileRepo: UserProfileRepository = activity.userProfileRepository
    private val mHudState: GameHudState = myGame.hudState

    private val mColorBubble: ColorBubble = ColorBubble(bubbleSystem, game)
    private val mFireBubble: FireBubble = FireBubble(bubbleSystem, game)
    private val mBombBubble: BombBubble = BombBubble(bubbleSystem, game)

    private var mColorBubbleNum: Int = 0
    private var mFireBubbleNum: Int = 0
    private var mBombBubbleNum: Int = 0

    private val useState = BoosterUseState()

    init {
        initBoosterText()
    }

    fun initBoosterText() {
        mColorBubbleNum = mProfileRepo.getItemNum(Item.COLOR_BALL)
        mFireBubbleNum = mProfileRepo.getItemNum(Item.FIREBALL)
        mBombBubbleNum = mProfileRepo.getItemNum(Item.BOMB)
        mHudState.updateBoosterCounts(mColorBubbleNum, mFireBubbleNum, mBombBubbleNum)
    }

    val isShotPendingOrInFlight: Boolean
        get() = mColorBubble.isShotPendingOrInFlight ||
            mFireBubble.isShotPendingOrInFlight ||
            mBombBubble.isShotPendingOrInFlight

    fun toggleBooster(booster: ActiveBooster) {
        // A queued shot owns the launcher until its collision has resolved.
        if (useState.active == ActiveBooster.NONE) initBoosterText()

        if (isShotPendingOrInFlight) return
        val (stock, enabled, bubble) = when (booster) {
            ActiveBooster.COLOR_BUBBLE -> Triple(mColorBubbleNum, mColorBubble.enable, mColorBubble)
            ActiveBooster.FIRE_BUBBLE -> Triple(mFireBubbleNum, mFireBubble.enable, mFireBubble)
            ActiveBooster.BOMB_BUBBLE -> Triple(mBombBubbleNum, mBombBubble.enable, mBombBubble)
            ActiveBooster.NONE -> return
        }
        val result = useState.toggle(
            booster,
            hasStock = stock > 0 && enabled,
            canStart = useState.active != ActiveBooster.NONE || canActivateBetweenShots()
        )
        when (result) {
            BoosterToggleResult.ACTIVATE -> {
                bubble.addToGame()
                AnalyticsTracker.log(
                    Event.BOOSTER_ACTIVATED,
                    mapOf(
                        Parameter.BOOSTER_TYPE to booster.name.lowercase(),
                        Parameter.LEVEL to myGame.hudState.level,
                    )
                )
            }
            BoosterToggleResult.CANCEL -> {
                bubble.removeFromGame()
                AnalyticsTracker.log(
                    Event.BOOSTER_CANCELLED,
                    mapOf(
                        Parameter.BOOSTER_TYPE to booster.name.lowercase(),
                        Parameter.LEVEL to myGame.hudState.level,
                    )
                )
            }
            BoosterToggleResult.IGNORE -> {
                if (stock <= 0 && useState.active == ActiveBooster.NONE) {
                    AnalyticsTracker.log(
                        Event.BOOSTER_OUT_OF_STOCK,
                        mapOf(
                            Parameter.BOOSTER_TYPE to booster.name.lowercase(),
                            Parameter.LEVEL to myGame.hudState.level,
                        )
                    )
                }
                return
            }
        }
        val current = useState.active
        mHudState.postOnMain { mHudState.activeBooster = current }
    }

    fun setEnable(enable: Boolean) {
        mFireBubble.enable = enable
        mBombBubble.enable = enable
        mColorBubble.enable = enable
        mHudState.postOnMain { mHudState.boostersEnabled = enable }
    }

    fun consumeBooster() {
        val consumed = useState.consume()
        if (consumed == ActiveBooster.NONE) return
        val item = when (consumed) {
            ActiveBooster.COLOR_BUBBLE -> Item.COLOR_BALL
            ActiveBooster.FIRE_BUBBLE -> Item.FIREBALL
            ActiveBooster.BOMB_BUBBLE -> Item.BOMB
            ActiveBooster.NONE -> return
        }
        AnalyticsTracker.log(
            Event.BOOSTER_USED,
            mapOf(
                Parameter.BOOSTER_TYPE to consumed.name.lowercase(),
                Parameter.LEVEL to myGame.hudState.level,
            )
        )
        mProfileRepo.enqueueDurableItemTransaction(
            name = item,
            delta = -1,
            transactionId = "booster:${UUID.randomUUID()}",
            operation = "booster-consume"
        ) {
            if (!activity.isFinishing && !activity.isDestroyed) {
                myGame.inputController.postToGameThread {
                    initBoosterText()
                }
            }
        }
        mHudState.postOnMain { mHudState.activeBooster = ActiveBooster.NONE }
    }
}
