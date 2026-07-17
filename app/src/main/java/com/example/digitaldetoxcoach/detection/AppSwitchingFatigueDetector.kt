package com.example.digitaldetoxcoach.detection

import com.example.digitaldetoxcoach.data.AppCategoryMapper
import com.example.digitaldetoxcoach.data.local.UsageSessionEntity

object AppSwitchingFatigueDetector {

    fun detect(sessions: List<UsageSessionEntity>): PatternResult? {
        val sortedSessions = sessions.sortedBy { it.startTime }
        if (sortedSessions.size < 8) return null

        // Look for any 10-minute (600,000 ms) window with 8+ sessions
        for (i in 0..sortedSessions.size - 8) {
            val startSession = sortedSessions[i]
            val endSession = sortedSessions[i + 7]

            val windowDuration = endSession.startTime - startSession.startTime
            if (windowDuration <= 10 * 60 * 1000) { // 10 minutes
                // Calculate details
                val uniqueApps = sortedSessions.subList(i, i + 8)
                    .map { AppCategoryMapper.getDisplayName(it.packageName) }
                    .distinct()

                val appSwitchCount = 8
                val risk = Math.min(1.0, (appSwitchCount.toDouble() - 8.0) / 8.0 + 0.5) // Starts at 0.5 risk, scales up

                return PatternResult(
                    patternType = "APP_SWITCHING_FATIGUE",
                    riskScore = risk,
                    appInvolved = uniqueApps.joinToString(", ").take(50),
                    detectedAt = System.currentTimeMillis(),
                    contextDetails = "Switched between apps 8 times within ${windowDuration / 60000} mins. Apps visited: ${uniqueApps.joinToString(", ")}."
                )
            }
        }

        return null
    }
}
