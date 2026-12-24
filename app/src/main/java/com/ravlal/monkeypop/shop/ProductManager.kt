package com.ravlal.monkeypop.shop

import android.app.Activity
import com.ravlal.monkeypop.R
import com.ravlal.monkeypop.data.local.UserProfileEntity

class ProductManager(activity: Activity) {

    val allProducts: List<Product> = listOf(
        Product(Item.COIN, UserProfileEntity.AD_COIN_PRODUCT_PRICE).apply {
            setView(R.drawable.product_coin_50)
            description = activity.getString(R.string.txt_coins)
        },
        Product(Item.COLOR_BALL, UserProfileEntity.COLOR_BALL_PRICE).apply {
            setView(R.drawable.product_color_ball)
            description = activity.getString(R.string.txt_color_ball)
        },
        Product(Item.FIREBALL, UserProfileEntity.FIREBALL_PRICE).apply {
            setView(R.drawable.product_fireball)
            description = activity.getString(R.string.txt_fireball)
        },
        Product(Item.BOMB, UserProfileEntity.BOMB_PRICE).apply {
            setView(R.drawable.product_bomb)
            description = activity.getString(R.string.txt_bomb)
        }
    )
}
