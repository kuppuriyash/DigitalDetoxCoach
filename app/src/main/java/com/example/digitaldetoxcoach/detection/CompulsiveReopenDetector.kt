package com.example.digitaldetoxcoach.detection

import com.example.digitaldetoxcoach.data.AppCategoryMapper
import com.example.digitaldetoxcoach.data.local.UsageSessionEntity

object CompulsiveReopenDetector {

    fun detect(sessions: List<UsageSessionEntity>): PatternResult? {
        val sessionsByApp = sessions.sortedBy { it.startTime }.groupBy { it.packageName }

        for ((packageName, appSessions) in sessionsByApp) {
            if (appSessions.size < 5) continue

            // Look for 5 consecutive sessions with short gaps
            for (i in 0..appSessions.size - 5) {
                val window = appSessions.subList(i, i + 5)
                val firstSession = window.first()
                val lastSession = window.last()

                val timeSpan = lastSession.startTime - firstSession.startTime
                if (timeSpan <= 60 * 60 * 1000) { // 1 hour
                    // Check if all gaps in this window are < 3 minutes (180,000 ms)
                    var allGapsShort = true
                    for (j in 0 until window.size - 1) {
                        val gap = window[j + 1].startTime - window[j].endTime
                        if (gap > 3 * 60 * 1000) {
                            allGapsShort = false
                            break
                        }
                    }

                    if (allGapsShort) {
                        val displayName = AppCategoryMapper.getDisplayName(packageName)
                        val averageGap = window.zipWithNext { a, b -> b.startTime - a.endTime }.average()
                        val risk = Math.min(1.0, 0.5 + ((180000 - averageGap) / 180000) * 0.5)

                        return PatternResult(
                            patternType = "COMPULSIVE_REOPEN",
                            riskScore = risk,
                            appInvolved = displayName,
                            detectedAt = System.currentTimeMillis(),
                            contextDetails = "Reopened $displayName 5 times within ${timeSpan / 60000} mins. Average time away was ${(averageGap / 1000).toInt()}s."
                        )
                    }
                }
            }
        }

        return null
    }
}
