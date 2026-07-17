package com.example.digitaldetoxcoach.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.digitaldetoxcoach.detection.PatternResult

@Dao
interface PatternResultDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: PatternResult): Long

    @Query("SELECT * FROM pattern_results ORDER BY detectedAt DESC")
    suspend fun getAllPatterns(): List<PatternResult>

    @Query("SELECT * FROM pattern_results WHERE detectedAt >= :fromTime ORDER BY detectedAt DESC")
    suspend fun getPatternsSince(fromTime: Long): List<PatternResult>

    @Query("DELETE FROM pattern_results")
    suspend fun clearAll()
}
