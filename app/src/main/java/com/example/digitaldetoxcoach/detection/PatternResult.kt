package com.example.digitaldetoxcoach.detection

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "pattern_results")
data class PatternResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val patternType: String, // "DOOM_SCROLL", "LATE_NIGHT_SPIKE", "APP_SWITCHING_FATIGUE", "COMPULSIVE_REOPEN", "ESCALATION_TREND"
    val riskScore: Double, // 0.0 to 1.0
    val appInvolved: String,
    val detectedAt: Long,
    val contextDetails: String
)
