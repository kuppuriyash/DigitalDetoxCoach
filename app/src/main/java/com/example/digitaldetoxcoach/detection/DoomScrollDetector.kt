package com.example.digitaldetoxcoach.detection

import com.example.digitaldetoxcoach.data.AppCategoryMapper
import com.example.digitaldetoxcoach.data.local.UsageSessionEntity

object DoomScrollDetector {

    fun detect(sessions: List<UsageSessionEntity>): PatternResult? {
        // Filter social & entertainment apps
        val targetSessions = sessions.filter {
            it.category == AppCategoryMapper.SOCIAL || it.category == AppCategoryMapper.ENTERTAINMENT
        }.sortedBy { it.startTime }

        if (targetSessions.isEmpty()) return null

        // 1. Check for single sitting continuous usage exceeding 45 minutes (2,700,000 ms)
        // A "sitting" allows small gaps between sessions (e.g. less than 2 minutes / 120,000 ms)
        var currentSittingDuration = 0L
        var sittingStartTime = 0L
        var lastEndTime = 0L
        var activeSittingApp = ""

        for (session in targetSessions) {
            val gap = if (lastEndTime == 0L) 0L else session.startTime - lastEndTime
            
            if (gap < 120000 && lastEndTime != 0L) {
                // Same sitting, accumulate
                currentSittingDuration += session.durationMs
                lastEndTime = session.endTime
            } else {
                // New sitting
                if (currentSittingDuration >= 2700000) {
                    val risk = Math.min(1.0, currentSittingDuration.toDouble() / (90 * 60 * 1000))
                    return PatternResult(
                        patternType = "DOOM_SCROLL",
                        riskScore = risk,
                        appInvolved = activeSittingApp,
                        detectedAt = System.currentTimeMillis(),
                        contextDetails = "Continuous usage of $activeSittingApp for ${currentSittingDuration / 60000} mins in one sitting."
                    )
                }
                currentSittingDuration = session.durationMs
                sittingStartTime = session.startTime
                lastEndTime = session.endTime
                activeSittingApp = AppCategoryMapper.getDisplayName(session.packageName)
            }
        }

        // Check the last sitting
        if (currentSittingDuration >= 2700000) {
            val risk = Math.min(1.0, currentSittingDuration.toDouble() / (90 * 60 * 1000))
            return PatternResult(
                patternType = "DOOM_SCROLL",
                riskScore = risk,
                appInvolved = activeSittingApp,
                detectedAt = System.currentTimeMillis(),
                contextDetails = "Continuous usage of $activeSittingApp for ${currentSittingDuration / 60000} mins in one sitting."
            )
        }

        // 2. Check for 3+ consecutive sessions of the same app with increasing duration within a 2-hour window (7,200,000 ms)
        val sessionsByApp = targetSessions.groupBy { it.packageName }
        for ((packageName, appSessions) in sessionsByApp) {
            if (appSessions.size < 3) continue
            
            // Check sliding windows of size 3
            for (i in 0..appSessions.size - 3) {
                val s1 = appSessions[i]
                val s2 = appSessions[i + 1]
                val s3 = appSessions[i + 2]

                val totalTimeSpan = s3.endTime - s1.startTime
                if (totalTimeSpan <= 7200000) { // 2 hours
                    if (s3.durationMs > s2.durationMs && s2.durationMs > s1.durationMs) {
                        // Pattern detected! Increasingly longer sessions
                        val escalationRate = (s3.durationMs.toDouble() - s1.durationMs.toDouble()) / s1.durationMs.toDouble()
                        val risk = Math.min(1.0, 0.4 + (escalationRate / 2.0))
                        val displayName = AppCategoryMapper.getDisplayName(packageName)
                        return PatternResult(
                            patternType = "DOOM_SCROLL",
                            riskScore = risk,
                            appInvolved = displayName,
                            detectedAt = System.currentTimeMillis(),
                            contextDetails = "3 consecutive sessions of increasingly longer usage on $displayName within 2 hours (${s1.durationMs / 1000}s -> ${s2.durationMs / 1000}s -> ${s3.durationMs / 1000}s)."
                        )
                    }
                }
            }
        }

        return null
    }
}
