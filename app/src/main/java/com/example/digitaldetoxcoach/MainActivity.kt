package com.example.digitaldetoxcoach

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.digitaldetoxcoach.detection.PatternResult
import com.example.digitaldetoxcoach.theme.DigitalDetoxCoachTheme
import com.example.digitaldetoxcoach.ui.coaching.InterventionOverlay
import com.example.digitaldetoxcoach.ui.dashboard.DashboardViewModel
import com.example.digitaldetoxcoach.worker.UsagePollingWorker
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    private val activeInterventionState = mutableStateOf<Pair<PatternResult, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 1. Initialize WorkManager background polling worker
        scheduleBackgroundUsagePolling()

        // 2. Handle intent if launched from notification
        handleNotificationIntent(intent)

        setContent {
            val dashboardViewModel: DashboardViewModel = viewModel()
            val activeIntervention by activeInterventionState

            // 3. Listen to foreground events detected in VM to display in-app overlay
            LaunchedEffect(dashboardViewModel.interventionTrigger) {
                dashboardViewModel.interventionTrigger.collect { pair ->
                    Log.d("MainActivity", "Foreground pattern trigger received: ${pair.first.patternType}")
                    activeInterventionState.value = pair
                }
            }

            DigitalDetoxCoachTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BoxWithOverlay(
                        activeIntervention = activeIntervention,
                        onDismissOverlay = { activeInterventionState.value = null }
                    ) {
                        MainNavigation()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent != null && intent.getBooleanExtra("OPEN_PATTERN_INTERVENTION", false)) {
            val patternType = intent.getStringExtra("INTERVENTION_PATTERN_TYPE") ?: "DOOM_SCROLL"
            val message = intent.getStringExtra("INTERVENTION_MESSAGE") ?: "Let's take a mindful pause."
            
            val mockPatternResult = PatternResult(
                patternType = patternType,
                riskScore = 0.8,
                appInvolved = "Notification",
                detectedAt = System.currentTimeMillis(),
                contextDetails = "Triggered from background notification click."
            )

            Log.d("MainActivity", "App opened from notification click for pattern: $patternType")
            activeInterventionState.value = mockPatternResult to message
        }
    }

    private fun scheduleBackgroundUsagePolling() {
        try {
            val workRequest = PeriodicWorkRequestBuilder<UsagePollingWorker>(
                15, TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(applicationContext).enqueueUniquePeriodicWork(
                "UsagePollingWork",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
            Log.d("MainActivity", "Enqueued Unique Periodic UsagePollingWorker successfully.")
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to schedule background polling worker", e)
        }
    }
}

@Composable
fun BoxWithOverlay(
    activeIntervention: Pair<PatternResult, String>?,
    onDismissOverlay: () -> Unit,
    content: @Composable () -> Unit
) {
    var showOverlay by remember { mutableStateOf(false) }
    var currentPair by remember { mutableStateOf<Pair<PatternResult, String>?>(null) }

    LaunchedEffect(activeIntervention) {
        if (activeIntervention != null) {
            currentPair = activeIntervention
            showOverlay = true
        } else {
            showOverlay = false
        }
    }

    content()

    if (showOverlay && currentPair != null) {
        // Show breathing overlay over the entire screen layout
        InterventionOverlay(
            pattern = currentPair!!.first,
            coachingMessage = currentPair!!.second,
            onDismiss = {
                showOverlay = false
                onDismissOverlay()
            },
            onNavigateToHistory = {
                // If they click 'logs', the dialog will close and navigation is handled by history.
                // In our navigation structure, they will be redirected when clicking logs.
            }
        )
    }
}
