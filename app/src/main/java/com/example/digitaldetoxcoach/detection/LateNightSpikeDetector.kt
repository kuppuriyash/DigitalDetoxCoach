package com.example.digitaldetoxcoach.detection

import com.example.digitaldetoxcoach.data.AppCategoryMapper
import com.example.digitaldetoxcoach.data.local.UsageSessionEntity
import java.util.Calendar

object LateNightSpikeDetector {

    fun detect(sessions: List<UsageSessionEntity>): PatternResult? {
        val calendar = Calendar.getInstance()
        
        // Find the most recent session that matches the late-night spike criteria
        val spikes = sessions.filter { session ->
            calendar.timeInMillis = session.startTime
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            
            val isLateNight = hour >= 23 || hour < 4
            val isLongDuration = session.durationMs > 15 * 60 * 1000 // 15 mins
            
            isLateNight && isLongDuration
        }.sortedByDescending { it.startTime }

        if (spikes.isNotEmpty()) {
            val spike = spikes.first()
            val durationMins = spike.durationMs / 60000
            val risk = Math.min(1.0, 0.3 + (0.7 * (spike.durationMs - 900000).toDouble() / (45 * 60 * 1000))) // Maxes out at 1 hour
            
            calendar.timeInMillis = spike.startTime
            val hourStr = String.format("%02d:%02d", calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE))
            val displayName = AppCategoryMapper.getDisplayName(spike.packageName)

            return PatternResult(
                patternType = "LATE_NIGHT_SPIKE",
                riskScore = risk,
                appInvolved = displayName,
                detectedAt = System.currentTimeMillis(),
                contextDetails = "Late night usage of $displayName started at $hourStr lasting for $durationMins minutes."
            )
        }

        return null
    }
}
