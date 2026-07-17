package com.example.digitaldetoxcoach.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.digitaldetoxcoach.data.UsageSession

@Entity(
    tableName = "usage_sessions",
    indices = [Index(value = ["packageName", "startTime"], unique = true)]
)
data class UsageSessionEntity(

    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val category: String,
    val startTime: Long,
    val endTime: Long,
    val durationMs: Long
) {
    fun toUsageSession(): UsageSession {
        return UsageSession(packageName, category, startTime, endTime, durationMs)
    }

    companion object {
        fun fromUsageSession(session: UsageSession): UsageSessionEntity {
            return UsageSessionEntity(
                packageName = session.packageName,
                category = session.category,
                startTime = session.startTime,
                endTime = session.endTime,
                durationMs = session.durationMs
            )
        }
    }
}
