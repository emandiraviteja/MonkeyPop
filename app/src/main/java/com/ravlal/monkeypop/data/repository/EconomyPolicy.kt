package com.ravlal.monkeypop.data.repository

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.shop.Item

/** Pure, bounded wallet rules shared by purchases, rewards, and booster inventory. */
internal object EconomyPolicy {
    fun add(profile: UserProfileEntity, item: String, delta: Int): UserProfileEntity {
        fun next(value: Int) = (value.toLong() + delta.toLong())
            .coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        return when (item) {
            Item.COIN -> profile.copy(coins = next(profile.coins))
            Item.COLOR_BALL -> profile.copy(colorBalls = next(profile.colorBalls))
            Item.FIREBALL -> profile.copy(fireballs = next(profile.fireballs))
            Item.BOMB -> profile.copy(bombs = next(profile.bombs))
            else -> profile
        }
    }

    fun purchase(profile: UserProfileEntity, item: String, suppliedPrice: Int): UserProfileEntity? {
        val price = when (item) {
            Item.COLOR_BALL -> UserProfileEntity.COLOR_BALL_PRICE
            Item.FIREBALL -> UserProfileEntity.FIREBALL_PRICE
            Item.BOMB -> UserProfileEntity.BOMB_PRICE
            else -> return null
        }
        if (suppliedPrice != price || profile.coins < price) return null
        val count = when (item) {
            Item.COLOR_BALL -> profile.colorBalls
            Item.FIREBALL -> profile.fireballs
            else -> profile.bombs
        }
        if (count == Int.MAX_VALUE) return null
        val updated = when (item) {
            Item.COLOR_BALL -> profile.copy(colorBalls = count + 1)
            Item.FIREBALL -> profile.copy(fireballs = count + 1)
            else -> profile.copy(bombs = count + 1)
        }
        return updated.copy(coins = profile.coins - price)
    }

    fun spend(profile: UserProfileEntity, amount: Int): UserProfileEntity? =
        if (amount < 0 || profile.coins < amount) null else profile.copy(coins = profile.coins - amount)
}
