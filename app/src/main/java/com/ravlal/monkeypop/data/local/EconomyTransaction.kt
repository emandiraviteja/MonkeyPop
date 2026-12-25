package com.ravlal.monkeypop.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.ColumnInfo
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/** Append-only receipt for wallet and booster inventory changes. */
@Entity(tableName = "economy_transactions")
data class EconomyTransaction(
    @PrimaryKey val transactionId: String,
    val operation: String,
    val item: String,
    val coinsDelta: Int,
    val itemDelta: Int,
    val coinsAfter: Int,
    val itemAfter: Int,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'COMMITTED'")
    val status: String = STATUS_COMMITTED
)

@Dao
interface EconomyTransactionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertIfAbsent(transaction: EconomyTransaction): Long

    @Query("SELECT * FROM economy_transactions WHERE transactionId = :id LIMIT 1")
    fun get(id: String): EconomyTransaction?

    @Query("SELECT * FROM economy_transactions ORDER BY createdAt DESC LIMIT :limit")
    fun recent(limit: Int): List<EconomyTransaction>

    @Query("SELECT * FROM economy_transactions WHERE status = 'PENDING' AND operation = 'recovery-spend'")
    fun pendingRecoveryPurchases(): List<EconomyTransaction>

    @Query("UPDATE economy_transactions SET status = :status WHERE transactionId = :id AND status = 'PENDING'")
    fun settlePending(id: String, status: String): Int
}

const val STATUS_PENDING = "PENDING"
const val STATUS_COMMITTED = "COMMITTED"
const val STATUS_REFUNDED = "REFUNDED"
