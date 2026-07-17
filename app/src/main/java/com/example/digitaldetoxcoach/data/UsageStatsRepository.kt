package com.example.digitaldetoxcoach.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import android.util.Log
import com.example.digitaldetoxcoach.data.local.AppDatabase
import com.example.digitaldetoxcoach.data.local.UsageSessionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UsageStatsRepository(private val context: Context) {

    private val db = AppDatabase.getDatabase(context)
    private val sessionDao = db.usageSessionDao()

    fun isPermissionGranted(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun queryAndSaveSessions(startTime: Long, endTime: Long): List<UsageSession> = withContext(Dispatchers.IO) {
        if (!isPermissionGranted()) {
            Log.w("UsageStatsRepository", "Permission OPSTR_GET_USAGE_STATS not granted")
            return@withContext emptyList<UsageSession>()
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events: UsageEvents
        try {
            events = usageStatsManager.queryEvents(startTime, endTime)
        } catch (e: Exception) {
            Log.e("UsageStatsRepository", "Failed to query usage events", e)
            return@withContext emptyList<UsageSession>()
        }

        val event = UsageEvents.Event()
        val openSessions = mutableMapOf<String, Long>() // packageName -> startTime
        val sessionsToSave = mutableListOf<UsageSessionEntity>()

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val packageName = event.packageName
            // Skip our own app's events to avoid feedback loops
            if (packageName == context.packageName) continue

            val eventType = event.eventType
            val timeStamp = event.timeStamp

            // We treat both MOVE_TO_FOREGROUND (type 1) and ACTIVITY_RESUMED (type 1) as start
            if (eventType == UsageEvents.Event.MOVE_TO_FOREGROUND || eventType == 1) {
                openSessions[packageName] = timeStamp
            } 
            // We treat MOVE_TO_BACKGROUND (type 2) and ACTIVITY_PAUSED (type 2) as end
            else if (eventType == UsageEvents.Event.MOVE_TO_BACKGROUND || eventType == 2) {
                val start = openSessions.remove(packageName)
                if (start != null && timeStamp > start) {
                    val duration = timeStamp - start
                    // Filter out short context-switches or noise (under 2 seconds)
                    if (duration >= 2000) {
                        sessionsToSave.add(
                            UsageSessionEntity(
                                packageName = packageName,
                                category = AppCategoryMapper.mapPackage(packageName),
                                startTime = start,
                                endTime = timeStamp,
                                durationMs = duration
                            )
                        )
                    }
                }
            }
        }

        if (sessionsToSave.isNotEmpty()) {
            try {
                sessionDao.insertAll(sessionsToSave)
                Log.d("UsageStatsRepository", "Saved ${sessionsToSave.size} usage sessions to Room")
            } catch (e: Exception) {
                Log.e("UsageStatsRepository", "Database insert failed", e)
            }
        }

        return@withContext sessionsToSave.map { it.toUsageSession() }
    }

    suspend fun getSessionsSince(fromTime: Long): List<UsageSessionEntity> = withContext(Dispatchers.IO) {
        sessionDao.getSessionsInRange(fromTime, System.currentTimeMillis())
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        sessionDao.clearAll()
    }

    suspend fun insertSessionsDirectly(sessions: List<UsageSession>) = withContext(Dispatchers.IO) {
        sessionDao.insertAll(sessions.map { UsageSessionEntity.fromUsageSession(it) })
    }

    fun getActiveSession(): UsageSession? {
        if (!isPermissionGranted()) return null
        
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val now = System.currentTimeMillis()
        // Query the last 15 minutes to find the most recent foreground event
        val events = try {
            usageStatsManager.queryEvents(now - 15 * 60 * 1000, now)
        } catch (e: Exception) {
            return null
        }
        
        val event = UsageEvents.Event()
        val activeState = mutableMapOf<String, Long>()
        
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName == context.packageName) continue
            val type = event.eventType
            val name = event.packageName
            val time = event.timeStamp
            if (type == UsageEvents.Event.MOVE_TO_FOREGROUND || type == 1) {
                activeState[name] = time
            } else if (type == UsageEvents.Event.MOVE_TO_BACKGROUND || type == 2) {
                activeState.remove(name)
            }
        }
        
        val active = activeState.maxByOrNull { it.value }
        return active?.let {
            UsageSession(
                packageName = it.key,
                category = AppCategoryMapper.mapPackage(it.key),
                startTime = it.value,
                endTime = now,
                durationMs = now - it.value
            )
        }
    }
}
