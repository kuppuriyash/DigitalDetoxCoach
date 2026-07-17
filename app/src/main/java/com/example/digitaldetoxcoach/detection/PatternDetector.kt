package com.example.digitaldetoxcoach.detection

import com.example.digitaldetoxcoach.data.local.UsageSessionEntity

object PatternDetector {

    fun detectAll(sessions: List<UsageSessionEntity>): List<PatternResult> {
        val results = mutableListOf<PatternResult>()

        DoomScrollDetector.detect(sessions)?.let { results.add(it) }
        LateNightSpikeDetector.detect(sessions)?.let { results.add(it) }
        AppSwitchingFatigueDetector.detect(sessions)?.let { results.add(it) }
        CompulsiveReopenDetector.detect(sessions)?.let { results.add(it) }
        EscalationTrendDetector.detect(sessions)?.let { results.add(it) }

        return results
    }
}
