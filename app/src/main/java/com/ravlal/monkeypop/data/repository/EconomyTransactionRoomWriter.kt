package com.ravlal.monkeypop.data.repository

import com.ravlal.monkeypop.data.local.EconomyTransaction
import com.ravlal.monkeypop.data.local.MonkeyPopDatabase
import com.ravlal.monkeypop.data.local.UserProfileEntity
import com.ravlal.monkeypop.data.local.STATUS_COMMITTED
import com.ravlal.monkeypop.data.local.STATUS_PENDING
import com.ravlal.monkeypop.data.local.STATUS_REFUNDED
import com.ravlal.monkeypop.data.security.SecureKeyStoreManager

/** Writes an economy receipt and its resulting profile as one encrypted Room transaction. */
internal class EconomyTransactionRoomWriter(private val database: MonkeyPopDatabase) {
    enum class Status { APPLIED, DUPLICATE, CONFLICT, INVALID, SETTLED, REFUNDED }
    data class Result(val status: Status, val persistedProfile: UserProfileEntity?)

    fun apply(after: UserProfileEntity, receipt: EconomyTransaction): Result {
        if (receipt.transactionId.isBlank() || after.coins < 0 || after.colorBalls < 0 ||
            after.fireballs < 0 || after.bombs < 0 || receipt.coinsAfter != after.coins ||
            receipt.itemAfter != itemCount(after, receipt.item) ||
            (receipt.status != STATUS_COMMITTED &&
                !(receipt.status == STATUS_PENDING && receipt.operation == "recovery-spend"))) {
            return Result(Status.INVALID, null)
        }
        var result = Result(Status.INVALID, null)
        database.runInTransaction {
            val dao = database.economyTransactionDao()
            val prior = dao.get(receipt.transactionId)
            if (prior != null) {
                val sameAction = prior.operation == receipt.operation && prior.item == receipt.item &&
                    prior.coinsDelta == receipt.coinsDelta && prior.itemDelta == receipt.itemDelta
                result = Result(if (sameAction) Status.DUPLICATE else Status.CONFLICT,
                    database.userProfileDao().getProfile())
            } else if (dao.insertIfAbsent(receipt) != -1L) {
                val signed = after.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(after))
                database.userProfileDao().upsertProfile(signed)
                result = Result(Status.APPLIED, signed)
            }
        }
        return result
    }

    /** Atomically finalizes a pending recovery charge after the player has used its grant. */
    fun settleRecoveryPurchase(transactionId: String): Result {
        var result = Result(Status.INVALID, null)
        database.runInTransaction {
            val dao = database.economyTransactionDao()
            val receipt = dao.get(transactionId)
            result = when {
                receipt == null || receipt.operation != "recovery-spend" -> Result(Status.INVALID, null)
                receipt.status == STATUS_COMMITTED -> Result(Status.SETTLED, database.userProfileDao().getProfile())
                receipt.status == STATUS_REFUNDED -> Result(Status.REFUNDED, database.userProfileDao().getProfile())
                receipt.status == STATUS_PENDING && dao.settlePending(transactionId, STATUS_COMMITTED) == 1 ->
                    Result(Status.SETTLED, database.userProfileDao().getProfile())
                else -> Result(Status.INVALID, database.userProfileDao().getProfile())
            }
        }
        return result
    }

    /** Refund abandoned recovery charges at startup; the incomplete board cannot be resumed yet. */
    fun refundInterruptedRecoveryPurchases(): UserProfileEntity? {
        var persisted: UserProfileEntity? = null
        database.runInTransaction {
            val dao = database.economyTransactionDao()
            val pending = dao.pendingRecoveryPurchases()
            if (pending.isEmpty()) {
                persisted = database.userProfileDao().getProfile()
                return@runInTransaction
            }
            val profileDao = database.userProfileDao()
            val current = profileDao.getProfile() ?: return@runInTransaction
            val refundCoins = pending.sumOf { (-it.coinsDelta.toLong()).coerceAtLeast(0L) }
            val refunded = current.copy(
                coins = (current.coins.toLong() + refundCoins).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                updatedAt = System.currentTimeMillis(),
                integrityHash = ""
            )
            val signed = refunded.copy(integrityHash = SecureKeyStoreManager.computeIntegrityHash(refunded))
            profileDao.upsertProfile(signed)
            pending.forEach { dao.settlePending(it.transactionId, STATUS_REFUNDED) }
            persisted = signed
        }
        return persisted
    }

    private fun itemCount(profile: UserProfileEntity, item: String): Int = when (item) {
        com.ravlal.monkeypop.shop.Item.COIN -> profile.coins
        com.ravlal.monkeypop.shop.Item.COLOR_BALL -> profile.colorBalls
        com.ravlal.monkeypop.shop.Item.FIREBALL -> profile.fireballs
        com.ravlal.monkeypop.shop.Item.BOMB -> profile.bombs
        else -> -1
    }
}
