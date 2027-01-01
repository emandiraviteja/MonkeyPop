package com.ravlal.monkeypop.game.level

import com.ravlal.monkeypop.R

enum class LevelType {
    TRIPLE_BALANCE, DOUBLE_BALANCE, MOVING_BALANCE, MOVING_LAUNCHER, BALANCE_SCALES, BALANCE_SCALES_TIGHT, DOUBLE_SHOOTER, KEY_COLLECTION,
    POP_BUBBLE,
    COLLECT_ITEM,
    DROP_RESCUE,
    LOCKED,
    OBSTACLE,
    MIXED,
    TIMED,
    SHIFTING_HEX, BLACKOUT_SHOTS, MAGNET_ZONES,
    GRAVITY_FLIP, COLOR_CHAIN, PORTAL_PAIR, MOVING_GATE, BUBBLE_SHIELD,
    ECHO_SHOT, DECOY_BUBBLES, RISING_TIDE, COLOR_RELAY, PULSE_WAVE,
    DECOY_GATE_TIMED, COLLECT_GATE_TIMED,
    TICKING_BOMB, CHAMELEON, BOMB_CHAMELEON,
    SPREADING_SAP, ICE_SHELL, SPLASH_PAINT;

    val balanceLimit: Int get() = when (this) {
        TRIPLE_BALANCE, DOUBLE_BALANCE -> 8
        MOVING_BALANCE, BALANCE_SCALES -> 4
        BALANCE_SCALES_TIGHT -> 3
        else -> 0
    }

    val hasDoubleShooter: Boolean get() = this == TRIPLE_BALANCE || this == DOUBLE_SHOOTER || this == DOUBLE_BALANCE

    val hasMovingLauncher: Boolean get() = this == TRIPLE_BALANCE || this == MOVING_LAUNCHER || this == MOVING_BALANCE

    val isBalance: Boolean get() = balanceLimit > 0

    val isCollect: Boolean get() = this == COLLECT_ITEM || this == COLLECT_GATE_TIMED || this == SPREADING_SAP

    val targetDrawableId: Int
        get() = when (this) {
            TRIPLE_BALANCE, DOUBLE_BALANCE, MOVING_BALANCE, MOVING_LAUNCHER, BALANCE_SCALES, BALANCE_SCALES_TIGHT, DOUBLE_SHOOTER -> R.drawable.target_pop
            KEY_COLLECTION -> R.drawable.key_icon
            POP_BUBBLE -> R.drawable.target_pop
            COLLECT_ITEM -> R.drawable.tutorial_collect_items
            COLLECT_GATE_TIMED, SPREADING_SAP -> R.drawable.banana
            DROP_RESCUE, LOCKED, OBSTACLE, MIXED, TIMED, SHIFTING_HEX, BLACKOUT_SHOTS, MAGNET_ZONES,
            GRAVITY_FLIP, COLOR_CHAIN, PORTAL_PAIR, MOVING_GATE, BUBBLE_SHIELD, ECHO_SHOT,
            DECOY_BUBBLES, RISING_TIDE, COLOR_RELAY, PULSE_WAVE, DECOY_GATE_TIMED,
            TICKING_BOMB, CHAMELEON, BOMB_CHAMELEON, ICE_SHELL, SPLASH_PAINT -> R.drawable.target_pop
        }

    val animalDrawableId: Int
        get() = when (this) {
            TRIPLE_BALANCE, DOUBLE_BALANCE, MOVING_BALANCE, MOVING_LAUNCHER, BALANCE_SCALES, BALANCE_SCALES_TIGHT, DOUBLE_SHOOTER -> R.drawable.monkey_target_pop
            KEY_COLLECTION -> R.drawable.monkey_target_pop
            POP_BUBBLE -> R.drawable.monkey_target_pop
            COLLECT_ITEM, COLLECT_GATE_TIMED, SPREADING_SAP -> R.drawable.tutorial_collect_items
            DROP_RESCUE, LOCKED, OBSTACLE, MIXED, TIMED, SHIFTING_HEX, BLACKOUT_SHOTS, MAGNET_ZONES,
            GRAVITY_FLIP, COLOR_CHAIN, PORTAL_PAIR, MOVING_GATE, BUBBLE_SHIELD, ECHO_SHOT,
            DECOY_BUBBLES, RISING_TIDE, COLOR_RELAY, PULSE_WAVE, DECOY_GATE_TIMED,
            TICKING_BOMB, CHAMELEON, BOMB_CHAMELEON, ICE_SHELL, SPLASH_PAINT -> R.drawable.monkey_target_pop
        }

    val targetStringId: Int
        get() = when (this) {
            TRIPLE_BALANCE -> R.string.txt_level_type_triple_balance
            DOUBLE_BALANCE -> R.string.txt_level_type_double_balance
            MOVING_BALANCE -> R.string.txt_level_type_moving_balance
            MOVING_LAUNCHER -> R.string.txt_level_type_moving_launcher
            BALANCE_SCALES, BALANCE_SCALES_TIGHT -> R.string.txt_level_type_balance_scales
            DOUBLE_SHOOTER -> R.string.txt_level_type_double_shooter
            KEY_COLLECTION -> R.string.txt_level_type_key_collection
            POP_BUBBLE -> R.string.txt_level_type_pop
            COLLECT_ITEM -> R.string.txt_level_type_collect
            DROP_RESCUE -> R.string.txt_level_type_drop_rescue
            LOCKED -> R.string.txt_level_type_locked
            OBSTACLE -> R.string.txt_level_type_obstacle
            MIXED -> R.string.txt_level_type_mixed
            SHIFTING_HEX -> R.string.txt_level_type_shifting_hex
            BLACKOUT_SHOTS -> R.string.txt_level_type_blackout
            MAGNET_ZONES -> R.string.txt_level_type_magnet
            TIMED -> R.string.txt_level_type_timed
            GRAVITY_FLIP -> R.string.txt_level_type_gravity_flip
            COLOR_CHAIN -> R.string.txt_level_type_color_chain
            PORTAL_PAIR -> R.string.txt_level_type_portal_pair
            MOVING_GATE -> R.string.txt_level_type_moving_gate
            BUBBLE_SHIELD -> R.string.txt_level_type_bubble_shield
            ECHO_SHOT -> R.string.txt_level_type_echo_shot
            DECOY_BUBBLES -> R.string.txt_level_type_decoy_bubbles
            RISING_TIDE -> R.string.txt_level_type_rising_tide
            COLOR_RELAY -> R.string.txt_level_type_color_relay
            PULSE_WAVE -> R.string.txt_level_type_pulse_wave
            DECOY_GATE_TIMED -> R.string.txt_level_type_decoy_gate_timed
            COLLECT_GATE_TIMED -> R.string.txt_level_type_collect_gate_timed
            TICKING_BOMB -> R.string.txt_level_type_ticking_bomb
            CHAMELEON -> R.string.txt_level_type_chameleon
            BOMB_CHAMELEON -> R.string.txt_level_type_bomb_chameleon
            SPREADING_SAP -> R.string.txt_level_type_spreading_sap
            ICE_SHELL -> R.string.txt_level_type_ice_shell
            SPLASH_PAINT -> R.string.txt_level_type_splash_paint
        }
}
