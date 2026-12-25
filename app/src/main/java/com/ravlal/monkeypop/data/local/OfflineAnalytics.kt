package com.ravlal.monkeypop.data.local

import androidx.room.Dao
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

/** Bounded, local-only lifetime counters. No event or player history is stored. */
@Entity(tableName = "offline_analytics")
data class OfflineAnalytics(
    @PrimaryKey val id: Int = SINGLETON_ID,
    @ColumnInfo(defaultValue = "0") val attemptsStarted: Long = 0,
    @ColumnInfo(defaultValue = "0") val attemptsFinished: Long = 0,
    @ColumnInfo(defaultValue = "0") val wins: Long = 0,
    @ColumnInfo(defaultValue = "0") val losses: Long = 0,
    @ColumnInfo(defaultValue = "0") val shots: Long = 0,
    @ColumnInfo(defaultValue = "0") val successfulShots: Long = 0,
    @ColumnInfo(defaultValue = "0") val bubblesPopped: Long = 0
) {
    /** Productive player shots as a percentage; zero shots always means zero, never NaN. */
    val accuracyPercent: Int
        get() = if (shots <= 0L) 0 else ((successfulShots.coerceIn(0, shots) * 100L) / shots).toInt()

    companion object { const val SINGLETON_ID = 1 }
}

@Dao
interface OfflineAnalyticsDao {
    @Query("INSERT INTO offline_analytics (id, attemptsStarted) VALUES (1, 1) " +
        "ON CONFLICT(id) DO UPDATE SET attemptsStarted = attemptsStarted + 1")
    fun incrementStarted()

    @Query("INSERT INTO offline_analytics (id, attemptsFinished, wins, losses, shots, successfulShots, bubblesPopped) " +
        "VALUES (1, 1, :wins, :losses, :shots, :successfulShots, :bubblesPopped) " +
        "ON CONFLICT(id) DO UPDATE SET attemptsFinished = attemptsFinished + 1, " +
        "wins = wins + :wins, losses = losses + :losses, shots = shots + :shots, " +
        "successfulShots = successfulShots + :successfulShots, bubblesPopped = bubblesPopped + :bubblesPopped")
    fun addFinished(wins: Long, losses: Long, shots: Long, successfulShots: Long, bubblesPopped: Long)

    @Query("SELECT * FROM offline_analytics WHERE id = 1 LIMIT 1")
    fun get(): OfflineAnalytics?
}
