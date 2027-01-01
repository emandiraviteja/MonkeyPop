package com.ravlal.monkeypop

import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.repository.EconomyPolicy
import com.ravlal.monkeypop.shop.Item
import org.junit.Assert.*
import org.junit.Test

class EconomyPolicyTest {
    @Test fun exactPricePurchaseIsAtomicAndRejectsWrongPrices() {
        val colorPrice = UserProfileEntity.COLOR_BALL_PRICE
        val exact = EconomyPolicy.purchase(UserProfileEntity(coins = colorPrice), Item.COLOR_BALL, colorPrice)!!
        assertEquals(0, exact.coins)
        assertEquals(UserProfileEntity.STARTING_COLOR_BALLS + 1, exact.colorBalls)
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = 500), Item.COLOR_BALL, 0))
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = 500), Item.COLOR_BALL, colorPrice - 1))
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = 500), Item.COIN, 0))
    }

    @Test fun insufficientBalanceAndFullInventoryNeverCharge() {
        val colorPrice = UserProfileEntity.COLOR_BALL_PRICE
        val bombPrice = UserProfileEntity.BOMB_PRICE
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = colorPrice - 1), Item.COLOR_BALL, colorPrice))
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = 100, bombs = Int.MAX_VALUE), Item.BOMB, bombPrice))
        assertEquals(49, EconomyPolicy.spend(UserProfileEntity(coins = 50), 1)?.coins)
        assertNull(EconomyPolicy.spend(UserProfileEntity(coins = 50), 51))
        assertNull(EconomyPolicy.spend(UserProfileEntity(coins = 50), -1))
    }

    @Test fun rewardsAndBoosterConsumptionClampWithoutOverflowOrNegativeBalance() {
        assertEquals(100, EconomyPolicy.add(UserProfileEntity(coins = 50), Item.COIN, 50).coins)
        assertEquals(Int.MAX_VALUE, EconomyPolicy.add(UserProfileEntity(coins = Int.MAX_VALUE), Item.COIN, 50).coins)
        assertEquals(0, EconomyPolicy.add(UserProfileEntity(bombs = 0), Item.BOMB, -1).bombs)
        assertEquals(2, EconomyPolicy.add(UserProfileEntity(colorBalls = 1), Item.COLOR_BALL, 1).colorBalls)
        assertEquals(50, EconomyPolicy.add(UserProfileEntity(coins = 50), "unknown", 100).coins)
    }

    @Test fun allSpendingPathsRejectNegativeCostsAndNeverProduceNegativeWallets() {
        val profile = UserProfileEntity(coins = 0, colorBalls = 0, fireballs = 0, bombs = 0)
        assertNull(EconomyPolicy.spend(profile, -50))
        assertNull(EconomyPolicy.spend(profile, 1))
        assertEquals(0, EconomyPolicy.add(profile, Item.COIN, -1).coins)
        assertEquals(0, EconomyPolicy.add(profile, Item.COLOR_BALL, -1).colorBalls)
        assertEquals(0, EconomyPolicy.add(profile, Item.FIREBALL, -1).fireballs)
        assertEquals(0, EconomyPolicy.add(profile, Item.BOMB, -1).bombs)
    }

    @Test fun bulkPurchaseChargesExactTotalAndRejectsInvalidQuantities() {
        val price = UserProfileEntity.COLOR_BALL_PRICE
        val bought = EconomyPolicy.purchase(UserProfileEntity(coins = price * 5 + 10), Item.COLOR_BALL, price * 5, quantity = 5)!!
        assertEquals(10, bought.coins)
        assertEquals(UserProfileEntity.STARTING_COLOR_BALLS + 5, bought.colorBalls)

        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = price * 5 - 1), Item.COLOR_BALL, price * 5, quantity = 5))
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = price * 5), Item.COLOR_BALL, price, quantity = 5))
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = 10_000), Item.COLOR_BALL, 0, quantity = 0))
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = 10_000), Item.COLOR_BALL, -price, quantity = -1))
        assertNull(EconomyPolicy.purchase(UserProfileEntity(coins = 10_000, bombs = Int.MAX_VALUE - 2), Item.BOMB, UserProfileEntity.BOMB_PRICE * 3, quantity = 3))
    }
}
