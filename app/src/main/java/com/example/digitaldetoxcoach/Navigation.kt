package com.example.digitaldetoxcoach

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.example.digitaldetoxcoach.data.UsageStatsRepository
import com.example.digitaldetoxcoach.ui.dashboard.DashboardScreen
import com.example.digitaldetoxcoach.ui.dashboard.DashboardViewModel
import com.example.digitaldetoxcoach.ui.patterns.PatternHistoryScreen
import com.example.digitaldetoxcoach.ui.patterns.PatternHistoryViewModel
import com.example.digitaldetoxcoach.ui.permissions.UsageAccessPermissionScreen

@Composable
fun MainNavigation() {
    val context = LocalContext.current
    val repository = remember { UsageStatsRepository(context) }
    val initialDestination = if (repository.isPermissionGranted()) Dashboard else Permissions
    val backStack = rememberNavBackStack(initialDestination)

    val dashboardViewModel: DashboardViewModel = viewModel()
    val patternHistoryViewModel: PatternHistoryViewModel = viewModel()

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Permissions> {
                UsageAccessPermissionScreen(
                    onPermissionsGranted = {
                        backStack.removeLastOrNull()
                        backStack.add(Dashboard)
                    }
                )
            }
            entry<Dashboard> {
                DashboardScreen(
                    viewModel = dashboardViewModel,
                    onNavigateToHistory = {
                        backStack.add(PatternHistory)
                    }
                )
            }
            entry<PatternHistory> {
                PatternHistoryScreen(
                    viewModel = patternHistoryViewModel,
                    onBack = {
                        backStack.removeLastOrNull()
                    }
                )
            }
        }
    )
}
