package com.ravlal.monkeypop.game.level

import com.ravlal.ravlal_gameengine.level.Level

class MyLevel(level: Int) : Level(level) {

    fun freshCopy() = MyLevel(mLevel).also {
        it.mLevelType = mLevelType
        it.mLevelTutorial = mLevelTutorial
        it.mBubble = mBubble
        it.mPlayer = mPlayer
        it.mTarget = mTarget
        it.mCollected = 0
        it.mMove = if (mLevelType?.hasDoubleShooter == true) mPlayer.length / 2 else mPlayer.length
        it.mTimeLimitSeconds = mTimeLimitSeconds
        it.mAimPercent = mAimPercent
    }

    @JvmField var mLevelType: LevelType? = null
    @JvmField var mLevelTutorial: LevelTutorial? = null
    @JvmField var mBubble: String = ""   // Game board in char
    @JvmField var mPlayer: String = ""   // Bubble queue in char
    @JvmField var mTarget: Int = 0

    @JvmField var mScore: Int = 0
    @JvmField var mCollected: Int = 0
    @JvmField var mStar: Int = 0
    @JvmField var mMove: Int = 0
    @JvmField var mTimeLimitSeconds: Int = 0
    @JvmField var mAimPercent: Int = 100
    val isTimed: Boolean get() = mTimeLimitSeconds > 0

    fun setLevelType(type: String) {
        mLevelType = when (type) {
            "shifting_hex" -> LevelType.SHIFTING_HEX
            "blackout_shots" -> LevelType.BLACKOUT_SHOTS
            "magnet_zones" -> LevelType.MAGNET_ZONES
            "gravity_flip" -> LevelType.GRAVITY_FLIP
            "color_chain" -> LevelType.COLOR_CHAIN
            "portal_pair" -> LevelType.PORTAL_PAIR
            "moving_gate" -> LevelType.MOVING_GATE
            "bubble_shield" -> LevelType.BUBBLE_SHIELD
            "echo_shot" -> LevelType.ECHO_SHOT
            "decoy_bubbles" -> LevelType.DECOY_BUBBLES
            "rising_tide" -> LevelType.RISING_TIDE
            "color_relay" -> LevelType.COLOR_RELAY
            "pulse_wave" -> LevelType.PULSE_WAVE
            "decoy_gate_timed" -> LevelType.DECOY_GATE_TIMED
            "collect_gate_timed" -> LevelType.COLLECT_GATE_TIMED
            "triple_balance" -> LevelType.TRIPLE_BALANCE
            "double_balance" -> LevelType.DOUBLE_BALANCE
            "moving_balance" -> LevelType.MOVING_BALANCE
            "moving_launcher" -> LevelType.MOVING_LAUNCHER
            "balance_scales_tight" -> LevelType.BALANCE_SCALES_TIGHT
            "balance_scales" -> LevelType.BALANCE_SCALES
            "double_shooter" -> LevelType.DOUBLE_SHOOTER
            "key_collection" -> LevelType.KEY_COLLECTION
            "pop" -> LevelType.POP_BUBBLE
            "collect" -> LevelType.COLLECT_ITEM
            "drop_rescue" -> LevelType.DROP_RESCUE
            "locked" -> LevelType.LOCKED
            "obstacle" -> LevelType.OBSTACLE
            "mixed" -> LevelType.MIXED
            "timed" -> LevelType.TIMED
            "ticking_bomb" -> LevelType.TICKING_BOMB
            "chameleon" -> LevelType.CHAMELEON
            "bomb_chameleon" -> LevelType.BOMB_CHAMELEON
            "spreading_sap" -> LevelType.SPREADING_SAP
            "ice_shell" -> LevelType.ICE_SHELL
            "splash_paint" -> LevelType.SPLASH_PAINT
            else -> mLevelType
        }
    }

    fun setLevelTutorial(tutorial: String) {
        mLevelTutorial = when (tutorial) {
            "double_shooter" -> LevelTutorial.DOUBLE_SHOOTER
            "key_collection" -> LevelTutorial.KEY_COLLECTION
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
