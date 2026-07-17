package com.example.digitaldetoxcoach.ui.dashboard

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.digitaldetoxcoach.coaching.CoachingMessageGenerator
import com.example.digitaldetoxcoach.coaching.InterventionScheduler
import com.example.digitaldetoxcoach.data.AppCategoryMapper
import com.example.digitaldetoxcoach.data.UsageSession
import com.example.digitaldetoxcoach.data.UsageStatsRepository
import com.example.digitaldetoxcoach.data.local.AppDatabase
import com.example.digitaldetoxcoach.data.local.UsageSessionEntity
import com.example.digitaldetoxcoach.detection.PatternDetector
import com.example.digitaldetoxcoach.detection.PatternResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UsageStatsRepository(application)
    private val db = AppDatabase.getDatabase(application)

    // UI state
    val totalScreenTimeToday = MutableStateFlow(0L)
    val categoryBreakdown = MutableStateFlow<Map<String, Long>>(emptyMap())
    val appBreakdown = MutableStateFlow<List<Pair<String, Long>>>(emptyList())
    val activeSession = MutableStateFlow<UsageSession?>(null)
    
    // Live risk indicators
    val activeRiskPatterns = MutableStateFlow<List<PatternResult>>(emptyList())

    // UI Trigger for in-app overlay
    private val _interventionTrigger = MutableSharedFlow<Pair<PatternResult, String>>()
    val interventionTrigger: SharedFlow<Pair<PatternResult, String>> = _interventionTrigger.asSharedFlow()

    private val sharedPrefs = application.getSharedPreferences("detox_coach_dashboard_prefs", Context.MODE_PRIVATE)
    val geminiApiKey = MutableStateFlow(sharedPrefs.getString("gemini_api_key", "") ?: "")

    init {
        loadTodayStats()
        startLiveSessionMonitoring()
    }

    fun saveApiKey(key: String) {
        geminiApiKey.value = key
        sharedPrefs.edit().putString("gemini_api_key", key).apply()
    }

    fun loadTodayStats() {
        viewModelScope.launch {
            // Reconstruct sessions for today
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            val startOfToday = calendar.timeInMillis
            val now = System.currentTimeMillis()

            // Poll latest events and store in database
            repository.queryAndSaveSessions(startOfToday, now)

            // Load all sessions since start of today
            val sessions = repository.getSessionsSince(startOfToday)
            
            // Total Screen Time
            val total = sessions.sumOf { it.durationMs }
            totalScreenTimeToday.value = total

            // Category breakdown
            val categories = sessions.groupBy { it.category }
                .mapValues { (_, list) -> list.sumOf { it.durationMs } }
            categoryBreakdown.value = categories

            // Individual App list
            val apps = sessions.groupBy { it.packageName }
                .map { (pkg, list) -> pkg to list.sumOf { it.durationMs } }
                .sortedByDescending { it.second }
            appBreakdown.value = apps

            // Run detectors on today's sessions to populate live warning cards
            val detected = PatternDetector.detectAll(sessions)
            activeRiskPatterns.value = detected
        }
    }

    private fun startLiveSessionMonitoring() {
        // Simple polling for foreground app status every 5 seconds
        viewModelScope.launch {
            while (true) {
                try {
                    val active = repository.getActiveSession()
                    activeSession.value = active
                } catch (e: Exception) {
                    Log.e("DashboardViewModel", "Error fetching active session", e)
                }
                kotlinx.coroutines.delay(5000)
            }
        }
    }

    fun runPatternChecksAndTrigger(sessions: List<UsageSessionEntity>) {
        viewModelScope.launch {
            val detected = PatternDetector.detectAll(sessions)
            activeRiskPatterns.value = detected

            for (pattern in detected) {
                // Check hourly cooldown
                if (InterventionScheduler.shouldShowIntervention(getApplication(), pattern.patternType)) {
                    // Record it
                    InterventionScheduler.recordInterventionShown(getApplication(), pattern.patternType)
                    
                    // Save to history DB
                    InterventionScheduler.savePatternToDatabase(getApplication(), pattern)

                    // Generate coaching message
                    val message = CoachingMessageGenerator.generateMessage(pattern, geminiApiKey.value)

                    // Deliver: emit to UI flow if app is in foreground, and show notification
                    _interventionTrigger.emit(pattern to message)
                    InterventionScheduler.deliverNotification(getApplication(), pattern.patternType, message)
                }
            }
        }
    }

    // Developer debug options: Inject simulated data
    fun simulateUsage(patternType: String) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val simulatedSessions = mutableListOf<UsageSession>()

            when (patternType) {
                "DOOM_SCROLL" -> {
                    // Inject a 55-minute continuous session of TikTok
                    simulatedSessions.add(
                        UsageSession(
                            packageName = "com.zhiliaoapp.musically",
                            category = AppCategoryMapper.SOCIAL,
                            startTime = now - 55 * 60 * 1000L,
                            endTime = now - 1000L,
                            durationMs = 55 * 60 * 1000L - 1000L
                        )
                    )
                }
                "LATE_NIGHT_SPIKE" -> {
                    // Inject a session starting at 11:30 PM (23:30) with 45 mins duration
                    val calendar = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 30)
                    }
                    simulatedSessions.add(
                        UsageSession(
                            packageName = "com.instagram.android",
                            category = AppCategoryMapper.SOCIAL,
                            startTime = calendar.timeInMillis,
                            endTime = calendar.timeInMillis + 45 * 60 * 1000L,
                            durationMs = 45 * 60 * 1000L
                        )
                    )
                }
                "COMPULSIVE_REOPEN" -> {
                    // Inject 5 sessions of Twitter/X in the last 20 minutes with 1-minute gaps
                    var start = now - 20 * 60 * 1000L
                    for (i in 1..5) {
                        val duration = 2 * 60 * 1000L // 2 min use
                        simulatedSessions.add(
                            UsageSession(
                                packageName = "com.twitter.android",
                                category = AppCategoryMapper.SOCIAL,
                                startTime = start,
                                endTime = start + duration,
                                durationMs = duration
                            )
                        )
                        start += duration + 60 * 1000L // 1 min gap
                    }
                }
                "APP_SWITCHING_FATIGUE" -> {
                    // Inject 8 different apps in the last 8 minutes
                    val apps = listOf(
                        "com.android.settings", "com.android.chrome", "com.google.android.gm",
                        "com.google.android.youtube", "com.notion.org", "com.android.vending",
                        "com.spotify.music", "com.instagram.android"
                    )
                    var start = now - 8 * 60 * 1000L
                    for (pkg in apps) {
                        val duration = 40 * 1000L // 40 seconds
                        simulatedSessions.add(
                            UsageSession(
                                packageName = pkg,
                                category = AppCategoryMapper.mapPackage(pkg),
                                startTime = start,
                                endTime = start + duration,
                                durationMs = duration
                            )
                        )
                        start += duration + 10 * 1000L // 10s gap
                    }
                }
                "ESCALATION_TREND" -> {
                    // Inject 4 hours of YouTube last week (10-7 days ago), and 9 hours of YouTube this week
                    val oneWeekMs = 7L * 24 * 60 * 60 * 1000
                    
                    // Last week: 4 sessions of 60 mins
                    var lastWeekStart = now - 12 * 24 * 60 * 60 * 1000L
                    for (i in 1..4) {
                        simulatedSessions.add(
                            UsageSession(
                                packageName = "com.google.android.youtube",
                                category = AppCategoryMapper.ENTERTAINMENT,
                                startTime = lastWeekStart,
                                endTime = lastWeekStart + 60 * 60 * 1000L,
                                durationMs = 60 * 60 * 1000L
                            )
                        )
                        lastWeekStart += 24 * 60 * 60 * 1000L
                    }

                    // This week: 9 sessions of 60 mins
                    var thisWeekStart = now - 5 * 24 * 60 * 60 * 1000L
                    for (i in 1..9) {
                        simulatedSessions.add(
                            UsageSession(
                                packageName = "com.google.android.youtube",
                                category = AppCategoryMapper.ENTERTAINMENT,
                                startTime = thisWeekStart,
                                endTime = thisWeekStart + 60 * 60 * 1000L,
                                durationMs = 60 * 60 * 1000L
                            )
                        )
                        thisWeekStart += 12 * 60 * 60 * 1000L // every 12 hours
                    }
                }
            }

            // Write to DB
            repository.insertSessionsDirectly(simulatedSessions)
            
            // Reload stats so it shows in dashboard
            loadTodayStats()
            
            // Trigger check on database data (query all sessions in the last 14 days)
            val allHistory = db.usageSessionDao().getSessionsInRange(now - 14 * 24 * 60 * 60 * 1000L, now)
            runPatternChecksAndTrigger(allHistory)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAll()
            db.patternResultDao().clearAll()
            totalScreenTimeToday.value = 0L
            categoryBreakdown.value = emptyMap()
            appBreakdown.value = emptyList()
            activeRiskPatterns.value = emptyList()
        }
    }
}
