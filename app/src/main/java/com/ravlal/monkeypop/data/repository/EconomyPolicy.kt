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

    fun purchase(
        profile: UserProfileEntity,
        item: String,
        suppliedPrice: Int,
        quantity: Int = 1
    ): UserProfileEntity? {
        if (quantity <= 0) return null
        val unitPrice = when (item) {
            Item.COLOR_BALL -> UserProfileEntity.COLOR_BALL_PRICE
            Item.FIREBALL -> UserProfileEntity.FIREBALL_PRICE
            Item.BOMB -> UserProfileEntity.BOMB_PRICE
            else -> return null
        }
        val totalPriceLong = unitPrice.toLong() * quantity.toLong()
        if (totalPriceLong > Int.MAX_VALUE || suppliedPrice != totalPriceLong.toInt()) return null
        val totalPrice = totalPriceLong.toInt()
        if (profile.coins < totalPrice) return null
        val count = when (item) {
            Item.COLOR_BALL -> profile.colorBalls
            Item.FIREBALL -> profile.fireballs
            else -> profile.bombs
        }
        val newCountLong = count.toLong() + quantity.toLong()
        if (newCountLong > Int.MAX_VALUE) return null
        val newCount = newCountLong.toInt()
        val updated = when (item) {
            Item.COLOR_BALL -> profile.copy(colorBalls = newCount)
            Item.FIREBALL -> profile.copy(fireballs = newCount)
            else -> profile.copy(bombs = newCount)
        }
        return updated.copy(coins = profile.coins - totalPrice)
    }

    fun spend(profile: UserProfileEntity, amount: Int): UserProfileEntity? =
        if (amount < 0 || profile.coins < amount) null else profile.copy(coins = profile.coins - amount)
}
