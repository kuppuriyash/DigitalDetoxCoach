package com.example.digitaldetoxcoach.detection

import com.example.digitaldetoxcoach.data.AppCategoryMapper
import com.example.digitaldetoxcoach.data.local.UsageSessionEntity

object EscalationTrendDetector {

    fun detect(sessions: List<UsageSessionEntity>): PatternResult? {
        val now = System.currentTimeMillis()
        val oneWeekMs = 7L * 24 * 60 * 60 * 1000
        val twoWeeksMs = 14L * 24 * 60 * 60 * 1000

        val thisWeekSessions = sessions.filter { it.startTime >= now - oneWeekMs }
        val lastWeekSessions = sessions.filter { it.startTime in (now - twoWeeksMs) until (now - oneWeekMs) }

        val thisWeekDurationByApp = thisWeekSessions.groupBy { it.packageName }
            .mapValues { (_, sess) -> sess.sumOf { it.durationMs } }

        val lastWeekDurationByApp = lastWeekSessions.groupBy { it.packageName }
            .mapValues { (_, sess) -> sess.sumOf { it.durationMs } }

        for ((packageName, thisWeekDuration) in thisWeekDurationByApp) {
            val lastWeekDuration = lastWeekDurationByApp[packageName] ?: 0L
            
            // To prevent flagging small noise (e.g. 1 min to 2 min), require at least 10 minutes of usage this week
            if (thisWeekDuration < 10 * 60 * 1000) continue

            // If last week was 0 but this week is substantial, or if it increased by > 40%
            val increaseRate = if (lastWeekDuration == 0L) {
                1.0 // 100% increase
            } else {
                (thisWeekDuration - lastWeekDuration).toDouble() / lastWeekDuration.toDouble()
            }

            if (increaseRate > 0.40) {
                val displayName = AppCategoryMapper.getDisplayName(packageName)
                val risk = Math.min(1.0, 0.4 + (increaseRate - 0.4) * 0.6)
                val thisWeekMins = thisWeekDuration / 60000
                val lastWeekMins = lastWeekDuration / 60000

                return PatternResult(
                    patternType = "ESCALATION_TREND",
                    riskScore = risk,
                    appInvolved = displayName,
                    detectedAt = System.currentTimeMillis(),
                    contextDetails = "Weekly usage of $displayName increased by ${(increaseRate * 100).toInt()}% ($lastWeekMins mins last week -> $thisWeekMins mins this week)."
                )
            }
        }

        return null
    }
}
