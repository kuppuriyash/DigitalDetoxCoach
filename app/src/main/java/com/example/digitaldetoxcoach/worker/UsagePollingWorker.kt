package com.example.digitaldetoxcoach.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.digitaldetoxcoach.coaching.CoachingMessageGenerator
import com.example.digitaldetoxcoach.coaching.InterventionScheduler
import com.example.digitaldetoxcoach.data.UsageStatsRepository
import com.example.digitaldetoxcoach.data.local.AppDatabase
import com.example.digitaldetoxcoach.detection.PatternDetector

class UsagePollingWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        private const val TAG = "UsagePollingWorker"
        private const val PREFS_NAME = "detox_coach_worker_prefs"
        private const val KEY_LAST_POLL_TIME = "last_poll_time"
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "Starting periodic usage polling background job...")
        
        val context = applicationContext
        val repository = UsageStatsRepository(context)
        
        if (!repository.isPermissionGranted()) {
            Log.w(TAG, "Usage Access permission not granted. Background check aborted.")
            return Result.success()
        }

        val now = System.currentTimeMillis()
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastPollTime = prefs.getLong(KEY_LAST_POLL_TIME, 0L)

        // On first run, poll the last 2 hours. Otherwise, poll since last check.
        val startTime = if (lastPollTime == 0L) {
            now - 2 * 60 * 60 * 1000L
        } else {
            // Overlap slightly by 1 minute to make sure we don't miss borderline events
            lastPollTime - 60 * 1000L
        }

        Log.d(TAG, "Polling events from $startTime to $now")

        // 1. Fetch raw events and save new sessions to Room
        repository.queryAndSaveSessions(startTime, now)

        // 2. Fetch history (last 14 days) to feed into the detectors
        val db = AppDatabase.getDatabase(context)
        val fourteenDaysAgo = now - 14L * 24 * 60 * 60 * 1000L
        val historySessions = db.usageSessionDao().getSessionsInRange(fourteenDaysAgo, now)

        // 3. Run pattern detectors
        val detectedPatterns = PatternDetector.detectAll(historySessions)
        Log.d(TAG, "Detector run completed. Found ${detectedPatterns.size} active patterns.")

        // 4. Retrieve dashboard/API prefs to check if Gemini key is available
        val dashboardPrefs = context.getSharedPreferences("detox_coach_dashboard_prefs", Context.MODE_PRIVATE)
        val apiKey = dashboardPrefs.getString("gemini_api_key", "")

        for (pattern in detectedPatterns) {
            // Check if cooldown allows delivering notification
            if (InterventionScheduler.shouldShowIntervention(context, pattern.patternType)) {
                
                // Record intervention timestamp
                InterventionScheduler.recordInterventionShown(context, pattern.patternType)
                
                // Save detected pattern to Room DB for local history viewing
                InterventionScheduler.savePatternToDatabase(context, pattern)

                // Generate coaching intervention text
                val message = CoachingMessageGenerator.generateMessage(pattern, apiKey)

                // Post system status bar notification
                InterventionScheduler.deliverNotification(context, pattern.patternType, message)
            }
        }

        // Save last poll timestamp
        prefs.edit().putLong(KEY_LAST_POLL_TIME, now).apply()
        Log.d(TAG, "Periodic usage polling job completed successfully.")

        return Result.success()
    }
}
