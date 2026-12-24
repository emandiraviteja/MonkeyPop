package com.ravlal.monkeypop.game.level

import com.ravlal.ravlal_gameengine.level.Level

class MyLevel(level: Int) : Level(level) {

    @JvmField var mLevelType: LevelType? = null
    @JvmField var mLevelTutorial: LevelTutorial? = null
    @JvmField var mBubble: String = ""   // Game board in char
    @JvmField var mPlayer: String = ""   // Bubble queue in char
    @JvmField var mTarget: Int = 0

    @JvmField var mScore: Int = 0
    @JvmField var mStar: Int = 0
    @JvmField var mMove: Int = 0

    fun setLevelType(type: String) {
        mLevelType = when (type) {
            "pop" -> LevelType.POP_BUBBLE
            "collect" -> LevelType.COLLECT_ITEM
            else -> mLevelType
        }
    }

    fun setLevelTutorial(tutorial: String) {
        mLevelTutorial = when (tutorial) {
            "shoot" -> LevelTutorial.SHOOT_BUBBLE
            "bounce" -> LevelTutorial.BOUNCE_BUBBLE
            "switch" -> LevelTutorial.SWITCH_BUBBLE
            "collect_items" -> LevelTutorial.COLLECT_ITEMS
            "color_bubble" -> LevelTutorial.COLOR_BUBBLE
            "fire_bubble" -> LevelTutorial.FIRE_BUBBLE
            "bomb_bubble" -> LevelTutorial.BOMB_BUBBLE
            "locked_bubble" -> LevelTutorial.LOCKED_BUBBLE
            "obstacle_bubble" -> LevelTutorial.OBSTACLE_BUBBLE
            else -> mLevelTutorial
        }
    }
}
