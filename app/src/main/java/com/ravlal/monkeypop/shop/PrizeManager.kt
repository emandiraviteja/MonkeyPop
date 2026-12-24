package com.ravlal.monkeypop.shop

import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity

class PrizeManager {

    private val prizeMap: Map<String, Prize> = mapOf(
        PRIZE_COIN_50 to Prize(Item.COIN, UserProfileEntity.WHEEL_SMALL_COIN_REWARD).apply { setView(R.drawable.product_coin_50) },
        PRIZE_COIN_150 to Prize(Item.COIN, UserProfileEntity.WHEEL_LARGE_COIN_REWARD).apply { setView(R.drawable.product_coin_150) },
        PRIZE_COLOR_BALL to Prize(Item.COLOR_BALL, 1).apply { setView(R.drawable.product_color_ball) },
        PRIZE_FIREBALL to Prize(Item.FIREBALL, 1).apply { setView(R.drawable.product_fireball) },
        PRIZE_BOMB to Prize(Item.BOMB, 1).apply { setView(R.drawable.product_bomb) }
    )

    fun getPrize(key: String): Prize = requireNotNull(prizeMap[key]) { "Unknown prize key: $key" }

    companion object {
        const val PRIZE_COIN_50 = "prize_coin_50"
        const val PRIZE_COIN_150 = "prize_coin_150"
        const val PRIZE_COLOR_BALL = "prize_color_ball"
        const val PRIZE_FIREBALL = "prize_fireball"
        const val PRIZE_BOMB = "prize_bomb"
    }
}
