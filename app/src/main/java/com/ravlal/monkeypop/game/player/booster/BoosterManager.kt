package com.ravlal.monkeypop.game.player.booster

import com.ravlal.monkeypop.MainActivity
import com.ravlal.monkeypop.data.repository.UserProfileRepository
import com.ravlal.monkeypop.ui.state.ActiveBooster
import com.ravlal.monkeypop.ui.state.GameHudState
import com.ravlal.monkeypop.game.MyGame
import com.ravlal.monkeypop.game.bubble.BubbleSystem
import com.ravlal.monkeypop.shop.Item
import com.ravlal.ravlal_gameengine.Game

class BoosterManager(
    bubbleSystem: BubbleSystem,
    game: Game,
    private val canActivateBetweenShots: () -> Boolean
) {

    private val mProfileRepo: UserProfileRepository =
        (game.gameActivity as MainActivity).userProfileRepository
    private val mHudState: GameHudState = (game as MyGame).hudState

    private val mColorBubble: ColorBubble = ColorBubble(bubbleSystem, game)
    private val mFireBubble: FireBubble = FireBubble(bubbleSystem, game)
    private val mBombBubble: BombBubble = BombBubble(bubbleSystem, game)

    private var mColorBubbleNum: Int = 0
    private var mFireBubbleNum: Int = 0
    private var mBombBubbleNum: Int = 0

    private var mActiveBooster: ActiveBooster = ActiveBooster.NONE

    init {
        initBoosterText()
    }

    fun initBoosterText() {
        mColorBubbleNum = mProfileRepo.getItemNum(Item.COLOR_BALL)
        mFireBubbleNum = mProfileRepo.getItemNum(Item.FIREBALL)
        mBombBubbleNum = mProfileRepo.getItemNum(Item.BOMB)
        mHudState.updateBoosterCounts(mColorBubbleNum, mFireBubbleNum, mBombBubbleNum)
    }

    fun toggleBooster(booster: ActiveBooster) {
        // A queued shot owns the launcher until its collision has resolved.
        if (mActiveBooster == ActiveBooster.NONE && !canActivateBetweenShots()) return
        if (mActiveBooster == ActiveBooster.NONE) initBoosterText()

        if (mColorBubble.isShotPendingOrInFlight || mFireBubble.isShotPendingOrInFlight ||
            mBombBubble.isShotPendingOrInFlight) return
        when (booster) {
            ActiveBooster.COLOR_BUBBLE -> {
                if (mColorBubbleNum <= 0 || !mColorBubble.enable) return
                when (mActiveBooster) {
                    ActiveBooster.NONE -> {
                        mColorBubble.addToGame()
                        mActiveBooster = ActiveBooster.COLOR_BUBBLE
                    }
                    ActiveBooster.COLOR_BUBBLE -> {
                        mColorBubble.removeFromGame()
                        mActiveBooster = ActiveBooster.NONE
                    }
                    else -> {}
                }
            }
            ActiveBooster.FIRE_BUBBLE -> {
                if (mFireBubbleNum <= 0 || !mFireBubble.enable) return
                when (mActiveBooster) {
                    ActiveBooster.NONE -> {
                        mFireBubble.addToGame()
                        mActiveBooster = ActiveBooster.FIRE_BUBBLE
                    }
                    ActiveBooster.FIRE_BUBBLE -> {
                        mFireBubble.removeFromGame()
                        mActiveBooster = ActiveBooster.NONE
                    }
                    else -> {}
                }
            }
            ActiveBooster.BOMB_BUBBLE -> {
                if (mBombBubbleNum <= 0 || !mBombBubble.enable) return
                when (mActiveBooster) {
                    ActiveBooster.NONE -> {
                        mBombBubble.addToGame()
                        mActiveBooster = ActiveBooster.BOMB_BUBBLE
                    }
                    ActiveBooster.BOMB_BUBBLE -> {
                        mBombBubble.removeFromGame()
                        mActiveBooster = ActiveBooster.NONE
                    }
                    else -> {}
                }
            }
            ActiveBooster.NONE -> return
        }
        val current = mActiveBooster
        mHudState.postOnMain { mHudState.activeBooster = current }
    }

    fun setEnable(enable: Boolean) {
        mFireBubble.enable = enable
        mBombBubble.enable = enable
        mColorBubble.enable = enable
        mHudState.postOnMain { mHudState.boostersEnabled = enable }
    }

    fun consumeBooster() {
        val consumed = mActiveBooster
        if (consumed == ActiveBooster.NONE) return
        mActiveBooster = ActiveBooster.NONE
        when (consumed) {
            ActiveBooster.COLOR_BUBBLE -> {
                mProfileRepo.addItem(Item.COLOR_BALL, -1)
            }
            ActiveBooster.FIRE_BUBBLE -> {
                mProfileRepo.addItem(Item.FIREBALL, -1)
            }
            ActiveBooster.BOMB_BUBBLE -> {
                mProfileRepo.addItem(Item.BOMB, -1)
            }
            ActiveBooster.NONE -> {}
        }
        initBoosterText()
        mHudState.postOnMain { mHudState.activeBooster = ActiveBooster.NONE }
    }
}
