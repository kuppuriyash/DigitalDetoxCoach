package com.example.digitaldetoxcoach.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface UsageSessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: UsageSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<UsageSessionEntity>)

    @Query("SELECT * FROM usage_sessions ORDER BY startTime DESC")
    suspend fun getAllSessions(): List<UsageSessionEntity>

    @Query("SELECT * FROM usage_sessions WHERE startTime >= :fromTime AND startTime <= :toTime ORDER BY startTime ASC")
    suspend fun getSessionsInRange(fromTime: Long, toTime: Long): List<UsageSessionEntity>

    @Query("SELECT * FROM usage_sessions WHERE packageName = :packageName AND startTime >= :fromTime ORDER BY startTime ASC")
    suspend fun getSessionsForApp(packageName: String, fromTime: Long): List<UsageSessionEntity>

    @Query("DELETE FROM usage_sessions")
    suspend fun clearAll()
}
