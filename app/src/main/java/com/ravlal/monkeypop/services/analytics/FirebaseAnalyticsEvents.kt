package com.ravlal.monkeypop.services.analytics

/**
 * Event and parameter names reserved for Firebase Analytics integration.
 * All keys follow Firebase rules: lowercase snake_case, max 40 characters, no reserved prefixes.
 */
object FirebaseAnalyticsEvents {
    enum class Event(val key: String) {
        // App & session lifecycle
        APP_OPENED("app_opened"),
        APP_BACKGROUNDED("app_backgrounded"),
        APP_EXIT_CONFIRMED("app_exit_confirmed"),
        SESSION_STARTED("session_started"),
        SCREEN_VIEWED("screen_viewed"),

        // Profile & migration
        PROFILE_CREATED("profile_created"),
        PROFILE_UPDATED("profile_updated"),
        PROFILE_RESET("profile_reset"),
        DATA_MIGRATION_COMPLETED("data_migration_completed"),

        // Level funnel & lifecycle
        LEVEL_SELECTED("level_selected"),
        LEVEL_STARTED("level_started"),
        LEVEL_CHECKPOINT_RESTORED("level_checkpoint_restored"),
        LEVEL_PAUSED("level_paused"),
        LEVEL_RESUMED("level_resumed"),
        LEVEL_QUIT("level_quit"),
        LEVEL_WON("level_won"),
        LEVEL_LOST("level_lost"),
        LEVEL_REPLAYED("level_replayed"),
        LEVEL_NEXT_CLICKED("level_next_clicked"),
        TUTORIAL_SHOWN("tutorial_shown"),
        TUTORIAL_COMPLETED("tutorial_completed"),

        // Core gameplay & mechanics
        SHOT_FIRED("shot_fired"),
        BUBBLE_SWITCHED("bubble_switched"),
        BUBBLES_POPPED("bubbles_popped"),
        COMBO_TRIGGERED("combo_triggered"),
        NEAR_MISS_TRIGGERED("near_miss_triggered"),
        CHALLENGE_COMPLETED("challenge_completed"),
        KEY_COLLECTED("key_collected"),
        KEY_GATE_OPENED("key_gate_opened"),
        BONUS_TIME_STARTED("bonus_time_started"),

        // Loss recovery (extra moves / extra time)
        EXTRA_MOVE_OFFERED("extra_move_offered"),
        EXTRA_MOVE_ACCEPTED("extra_move_accepted"),
        EXTRA_MOVE_DECLINED("extra_move_declined"),
        EXTRA_TIME_OFFERED("extra_time_offered"),
        EXTRA_TIME_ACCEPTED("extra_time_accepted"),
        EXTRA_TIME_DECLINED("extra_time_declined"),

        // Boosters
        BOOSTER_ACTIVATED("booster_activated"),
        BOOSTER_CANCELLED("booster_cancelled"),
        BOOSTER_USED("booster_used"),
        BOOSTER_OUT_OF_STOCK("booster_out_of_stock"),

        // Economy, lives, wheel & shop
        COINS_EARNED("coins_earned"),
        COINS_SPENT("coins_spent"),
        LIFE_CONSUMED("life_consumed"),
        LIFE_RESTORED("life_restored"),
        LIFE_PURCHASED("life_purchased"),
        LIVES_DEPLETED("lives_depleted"),
        SHOP_OPENED("shop_opened"),
        SHOP_CLOSED("shop_closed"),
        ITEM_PURCHASED("item_purchased"),
        PURCHASE_FAILED("purchase_failed"),
        WHEEL_OPENED("wheel_opened"),
        WHEEL_SPUN("wheel_spun"),
        WHEEL_REWARD_CLAIMED("wheel_reward_claimed"),

        // Daily login & missions
        DAILY_LOGIN_OPENED("daily_login_opened"),
        DAILY_REWARD_CLAIMED("daily_reward_claimed"),
        DAILY_LOGIN_STREAK_RESET("daily_login_streak_reset"),
        DAILY_MISSION_VIEWED("daily_mission_viewed"),
        DAILY_MISSION_PROGRESS("daily_mission_progress"),
        DAILY_MISSION_COMPLETED("daily_mission_completed"),
        DAILY_MISSION_CLAIMED("daily_mission_claimed"),

        // Ads & monetization
        AD_REQUESTED("ad_requested"),
        AD_LOAD_FAILED("ad_load_failed"),
        AD_SHOWN("ad_shown"),
        AD_FAILED_TO_SHOW("ad_failed_to_show"),
        AD_IMPRESSION("ad_impression"),
        AD_CLICKED("ad_clicked"),
        AD_DISMISSED("ad_dismissed"),
        AD_REWARD_GRANTED("ad_reward_granted"),

        // Play Games auth & cloud save
        CLOUD_SIGN_IN_STARTED("cloud_sign_in_started"),
        CLOUD_SIGN_IN_SUCCEEDED("cloud_sign_in_succeeded"),
        CLOUD_SIGN_IN_FAILED("cloud_sign_in_failed"),
        CLOUD_SYNC_STARTED("cloud_sync_started"),
        CLOUD_SYNC_COMPLETED("cloud_sync_completed"),
        CLOUD_SYNC_FAILED("cloud_sync_failed"),
        CLOUD_CONFLICT_DETECTED("cloud_conflict_detected"),
        CLOUD_RESTORE_PROMPTED("cloud_restore_prompted"),
        CLOUD_RESTORE_COMPLETED("cloud_restore_completed"),
        CLOUD_RESTORE_DECLINED("cloud_restore_declined"),

        // Settings & diagnostics
        SHARE_CLICKED("share_clicked"),
        SETTING_CHANGED("setting_changed"),
        NON_FATAL_ERROR("non_fatal_error"),
    }

    enum class Parameter(val key: String) {
        SCREEN_NAME("screen_name"),
        SOURCE("source"),
        REASON("reason"),
        LEVEL("level"),
        LEVEL_TYPE("level_type"),
        ATTEMPT_NUMBER("attempt_number"),
        RESULT("result"),
        FAIL_REASON("fail_reason"),
        SCORE("score"),
        STARS("stars"),
        SHOTS("shots"),
        MOVES_REMAINING("moves_remaining"),
        MOVES_USED("moves_used"),
        TIME_REMAINING_MS("time_remaining_ms"),
        TARGET_REMAINING("target_remaining"),
        KEYS_REMAINING("keys_remaining"),
        BUBBLES("bubbles"),
        BUBBLE_COLOR("bubble_color"),
        COMBO_SIZE("combo_size"),
        CHALLENGE_ID("challenge_id"),
        TUTORIAL_TYPE("tutorial_type"),
        HAS_DOUBLE_SHOOTER("has_double_shooter"),
        HAS_MOVING_LAUNCHER("has_moving_launcher"),
        IS_TIMED("is_timed"),
        IS_RESUMED("is_resumed"),
        BOOSTER_TYPE("booster_type"),
        ITEM_ID("item_id"),
        PRIZE_ID("prize_id"),
        PAYMENT_METHOD("payment_method"),
        CURRENCY("currency"),
        AMOUNT("amount"),
        BALANCE("balance"),
        LIVES_COUNT("lives_count"),
        REWARD_TYPE("reward_type"),
        REWARD_AMOUNT("reward_amount"),
        AD_FORMAT("ad_format"),
        AD_PLACEMENT("ad_placement"),
        MISSION_ID("mission_id"),
        MISSION_TYPE("mission_type"),
        MISSION_TARGET("mission_target"),
        DAY_INDEX("day_index"),
        STREAK_DAYS("streak_days"),
        SYNC_RESULT("sync_result"),
        CONFLICT_CHOICE("conflict_choice"),
        SETTING_NAME("setting_name"),
        SETTING_VALUE("setting_value"),
        DURATION_MS("duration_ms"),
        APP_VERSION("app_version"),
        ERROR_CODE("error_code"),
        ERROR_MESSAGE("error_message"),
    }
}
