package com.ravlal.monkeypop.shop

import androidx.annotation.DrawableRes
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity

data class WheelSegment(
    val prizeKey: String,
    val label: String,
    val rewardLabel: String,
    @param:DrawableRes val iconRes: Int,
    val isCoin: Boolean,
    val weight: Int
)

class PrizeManager {

    private val prizeMap: Map<String, Prize> = mapOf(
        PRIZE_COIN_15 to Prize(Item.COIN, UserProfileEntity.WHEEL_COIN_15_REWARD).apply { setView(R.drawable.banana_coin) },
        PRIZE_COIN_25 to Prize(Item.COIN, UserProfileEntity.WHEEL_COIN_25_REWARD).apply { setView(R.drawable.product_coin_25) },
        PRIZE_COIN_40 to Prize(Item.COIN, UserProfileEntity.WHEEL_COIN_40_REWARD).apply { setView(R.drawable.banana_coin) },
        PRIZE_COIN_50 to Prize(Item.COIN, UserProfileEntity.WHEEL_SMALL_COIN_REWARD).apply { setView(R.drawable.product_coin_50) },
        PRIZE_COIN_150 to Prize(Item.COIN, UserProfileEntity.WHEEL_LARGE_COIN_REWARD).apply { setView(R.drawable.product_coin_150) },
        PRIZE_COLOR_BALL to Prize(Item.COLOR_BALL, 1).apply { setView(R.drawable.product_color_ball) },
        PRIZE_FIREBALL to Prize(Item.FIREBALL, 1).apply { setView(R.drawable.product_fireball) },
        PRIZE_BOMB to Prize(Item.BOMB, 1).apply { setView(R.drawable.product_bomb) }
    )

    fun getPrize(key: String): Prize = requireNotNull(prizeMap[key]) { "Unknown prize key: $key" }

    fun prizeForDegree(degreeMod360: Int): Prize = getPrize(segmentForDegree(degreeMod360).prizeKey)

    companion object {
        const val PRIZE_COIN_15 = "prize_coin_15"
        const val PRIZE_COIN_25 = "prize_coin_25"
        const val PRIZE_COIN_40 = "prize_coin_40"
        const val PRIZE_COIN_50 = "prize_coin_50"
        const val PRIZE_COIN_150 = "prize_coin_150"
        const val PRIZE_COLOR_BALL = "prize_color_ball"
        const val PRIZE_FIREBALL = "prize_fireball"
        const val PRIZE_BOMB = "prize_bomb"

        /**
         * Single source of truth for the 5 equal 72° segments rendered on the Daily Spin Wheel
         * and resolved against `targetDegree % 360`.
         * Weighted odds (sum = 100): 15 (50%), 25 (35%), 40 (12%), Color Ball (2%), Bomb (1%).
         */
        val WHEEL_SEGMENTS: List<WheelSegment> = listOf(
            WheelSegment(
                prizeKey = PRIZE_COIN_15,
                label = "${UserProfileEntity.WHEEL_COIN_15_REWARD}",
                rewardLabel = "+${UserProfileEntity.WHEEL_COIN_15_REWARD} Bananas",
                iconRes = R.drawable.banana_coin,
                isCoin = true,
                weight = 50
            ),
            WheelSegment(
                prizeKey = PRIZE_COIN_25,
                label = "${UserProfileEntity.WHEEL_COIN_25_REWARD}",
                rewardLabel = "+${UserProfileEntity.WHEEL_COIN_25_REWARD} Bananas",
                iconRes = R.drawable.banana_coin,
                isCoin = true,
                weight = 35
            ),
            WheelSegment(
                prizeKey = PRIZE_COIN_40,
                label = "${UserProfileEntity.WHEEL_COIN_40_REWARD}",
                rewardLabel = "+${UserProfileEntity.WHEEL_COIN_40_REWARD} Bananas",
                iconRes = R.drawable.banana_coin,
                isCoin = true,
                weight = 12
            ),
            WheelSegment(
                prizeKey = PRIZE_COLOR_BALL,
                label = "×1",
                rewardLabel = "+1 Color Ball",
                iconRes = R.drawable.product_color_ball,
                isCoin = false,
                weight = 2
            ),
            WheelSegment(
                prizeKey = PRIZE_BOMB,
                label = "×1",
                rewardLabel = "+1 Bomb",
                iconRes = R.drawable.product_bomb,
                isCoin = false,
                weight = 1
            )
        )

        const val WHEEL_MIN_SPIN_ROUNDS = 10

        fun pickWeightedTargetDegree(
            random: kotlin.random.Random = kotlin.random.Random.Default
        ): Int {
            val totalWeight = WHEEL_SEGMENTS.sumOf { it.weight.coerceAtLeast(0) }
            var roll = random.nextInt(totalWeight)
            var chosenIndex = 0
            for (i in WHEEL_SEGMENTS.indices) {
                roll -= WHEEL_SEGMENTS[i].weight.coerceAtLeast(0)
                if (roll < 0) {
                    chosenIndex = i
                    break
                }
            }
            val sweep = UserProfileEntity.WHEEL_REWARD_SEGMENT_DEGREES
            // Land comfortably inside the wedge (8°..63°), never right on a divider line.
            val insideOffset = 8 + random.nextInt(sweep - 16)
            return WHEEL_MIN_SPIN_ROUNDS * 360 + chosenIndex * sweep + insideOffset
        }

        fun segmentIndexForDegree(degreeMod360: Int): Int {
            val normalized = ((degreeMod360 % 360) + 360) % 360
            return (normalized / UserProfileEntity.WHEEL_REWARD_SEGMENT_DEGREES)
                .coerceIn(0, WHEEL_SEGMENTS.lastIndex)
        }

        fun segmentForDegree(degreeMod360: Int): WheelSegment =
            WHEEL_SEGMENTS[segmentIndexForDegree(degreeMod360)]
    }
}
