package com.ravlal.monkeypop.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert

/** Single encrypted checkpoint for the current attempt; replacing it cannot grow storage. */
@Entity(tableName = "active_game_checkpoint")
data class ActiveGameCheckpoint(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val formatVersion: Int,
    val level: Int,
    val payload: String,
    val savedAtMillis: Long
) {
    companion object { const val SINGLETON_ID = 1; const val CURRENT_FORMAT = 1 }
}

@Dao
interface ActiveGameCheckpointDao {
    @Upsert fun put(checkpoint: ActiveGameCheckpoint)
    @Query("SELECT * FROM active_game_checkpoint WHERE id = 1 LIMIT 1")
    fun get(): ActiveGameCheckpoint?
    @Query("DELETE FROM active_game_checkpoint WHERE id = 1")
    fun clear()
}
