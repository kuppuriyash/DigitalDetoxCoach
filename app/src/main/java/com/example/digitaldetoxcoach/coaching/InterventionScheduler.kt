package com.example.digitaldetoxcoach.coaching

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.digitaldetoxcoach.MainActivity
import com.example.digitaldetoxcoach.data.local.AppDatabase
import com.example.digitaldetoxcoach.detection.PatternResult

object InterventionScheduler {

    private const val TAG = "InterventionScheduler"
    private const val PREFS_NAME = "detox_coach_scheduler_prefs"
    private const val CHANNEL_ID = "digital_detox_coaching_channel"
    private const val CHANNEL_NAME = "Mindful Coaching Interventions"

    // Cooldown duration: 1 hour (3,600,000 ms)
    private const val COOLDOWN_MS = 60 * 60 * 1000L

    fun shouldShowIntervention(context: Context, patternType: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastTime = prefs.getLong("last_time_$patternType", 0L)
        val now = System.currentTimeMillis()
        
        val elapsed = now - lastTime
        val allowed = elapsed >= COOLDOWN_MS
        
        Log.d(TAG, "Pattern $patternType check: last shown at $lastTime, elapsed: ${elapsed / 60000} mins, allowed? $allowed")
        return allowed
    }

    fun recordInterventionShown(context: Context, patternType: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong("last_time_$patternType", System.currentTimeMillis()).apply()
        Log.d(TAG, "Recorded intervention for $patternType as shown just now")
    }

    suspend fun savePatternToDatabase(context: Context, pattern: PatternResult) {
        val db = AppDatabase.getDatabase(context)
        db.patternResultDao().insert(pattern)
    }

    fun deliverNotification(context: Context, patternType: String, message: String) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            // Signal to MainActivity to open the pattern history or show the coaching dialog
            putExtra("OPEN_PATTERN_INTERVENTION", true)
            putExtra("INTERVENTION_PATTERN_TYPE", patternType)
            putExtra("INTERVENTION_MESSAGE", message)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            patternType.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Map patternType to friendly title
        val title = when (patternType) {
            "DOOM_SCROLL" -> "Doom Scroll Interruption"
            "LATE_NIGHT_SPIKE" -> "Late Night Wind Down"
            "COMPULSIVE_REOPEN" -> "Mindful Pause Nudge"
            "APP_SWITCHING_FATIGUE" -> "Attention Fragmentation"
            "ESCALATION_TREND" -> "Weekly Usage Reflection"
            else -> "Mindful Break Reminder"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info) // built-in standard icon
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            val notificationManager = NotificationManagerCompat.from(context)
            // Permission check is bypassed in library, but managed in runtime onboarding
            notificationManager.notify(patternType.hashCode(), builder.build())
            Log.d(TAG, "Notification successfully posted for $patternType")
        } catch (e: SecurityException) {
            Log.e(TAG, "Notification permission missing when attempting to notify", e)
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = "Channel for gentle, non-judgmental behavioral coaching interventions."
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
