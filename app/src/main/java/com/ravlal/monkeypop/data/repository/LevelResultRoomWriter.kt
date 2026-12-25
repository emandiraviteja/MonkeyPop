package com.ravlal.monkeypop.data.repository

import com.ravlal.monkeypop.data.local.MonkeyPopDatabase
import com.ravlal.monkeypop.data.local.UserProfileDao
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.local.EconomyTransaction
import com.ravlal.monkeypop.data.security.SecureKeyStoreManager
import com.ravlal.monkeypop.shop.Item

/** The Room transaction used by the repository, kept injectable for on-device persistence tests. */
internal class LevelResultRoomWriter(
    private val database: MonkeyPopDatabase,
    private val profileDao: UserProfileDao
) {
    fun record(before: UserProfileEntity, level: Int, stars: Int, score: Int): LevelResultUpdate {
        lateinit var update: LevelResultUpdate
        database.runInTransaction {
            val progressDao = database.levelProgressDao()
            update = LevelResultPolicy.apply(before, progressDao.get(level), level, stars, score)
            progressDao.put(update.progress)
            if (update.firstClear && update.coinReward > 0) {
                database.economyTransactionDao().insertIfAbsent(
                    EconomyTransaction(
                        transactionId = "first-clear:$level",
                        operation = "level-reward",
                        item = Item.COIN,
                        coinsDelta = update.coinReward,
                        itemDelta = update.coinReward,
                        coinsAfter = update.profile.coins,
                        itemAfter = update.profile.coins
                    )
                )
            }
            profileDao.upsertProfile(
                update.profile.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(update.profile))
            )
        }
        return update
    }
}
