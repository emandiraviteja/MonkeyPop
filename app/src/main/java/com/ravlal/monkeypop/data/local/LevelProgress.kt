package com.ravlal.monkeypop.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query

@Entity(tableName = "level_progress")
data class LevelProgress(@PrimaryKey val level: Int, val stars: Int, val score: Int)

@Dao
interface LevelProgressDao {
    @Query("SELECT * FROM level_progress WHERE level = :level")
    fun get(level: Int): LevelProgress?

    @Query("SELECT * FROM level_progress WHERE level BETWEEN :first AND :last ORDER BY level")
    fun page(first: Int, last: Int): List<LevelProgress>

    @Query("SELECT * FROM level_progress WHERE level > :after ORDER BY level LIMIT :limit")
    fun after(after: Int, limit: Int): List<LevelProgress>

    @Query("SELECT COUNT(*) FROM level_progress WHERE stars >= 3")
    fun countThreeStarLevels(): Int

    @Query("SELECT MAX(level) FROM level_progress")
    fun maxLevel(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun put(progress: LevelProgress)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun putAll(progress: List<LevelProgress>)

    @Query("DELETE FROM level_progress")
    fun clear()
}
