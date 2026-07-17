package com.example.digitaldetoxcoach.ui.dashboard

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.digitaldetoxcoach.data.AppCategoryMapper
import com.example.digitaldetoxcoach.data.UsageSession
import com.example.digitaldetoxcoach.detection.PatternResult

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToHistory: () -> Unit
) {
    val totalTime by viewModel.totalScreenTimeToday.collectAsState()
    val categoryStats by viewModel.categoryBreakdown.collectAsState()
    val appStats by viewModel.appBreakdown.collectAsState()
    val activeSession by viewModel.activeSession.collectAsState()
    val activeRisks by viewModel.activeRiskPatterns.collectAsState()
    val apiKey by viewModel.geminiApiKey.collectAsState()

    var showDeveloperConsole by remember { mutableStateOf(false) }
    var showApiKeyDialog by remember { mutableStateOf(false) }
    var tempApiKey by remember { mutableStateOf(apiKey) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFECEFF1), // very light cool grey
                        Color(0xFFE0F2F1)  // very soft teal
                    )
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(top = 24.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Daily Balance",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF004D40) // deep teal
                        )
                        Text(
                            text = "Mindful screen usage analytics",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF556B2F) // olive/greyish green
                        )
                    }
                    
                    Row {
                        IconButton(
                            onClick = { 
                                tempApiKey = apiKey
                                showApiKeyDialog = true 
                            },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White)
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color(0xFF00796B))
                        }
                        
                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = onNavigateToHistory,
                            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.White)
                        ) {
                            Icon(Icons.Default.History, contentDescription = "History", tint = Color(0xFF00796B))
                        }
                    }
                }
            }

            // Live active app card
            item {
                AnimatedVisibility(
                    visible = activeSession != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    activeSession?.let {
                        ActiveSessionCard(session = it)
                    }
                }
            }

            // Screen time Gauge & Summary Card
            item {
                ScreenTimeGaugeCard(totalDurationMs = totalTime)
            }

            // Risk alerts card
            item {
                RiskAlertsCard(activeRisks = activeRisks, onNavigateToHistory = onNavigateToHistory)
            }

            // Category chart card
            item {
                CategoryBreakdownCard(categoryStats = categoryStats)
            }

            // Top apps list card
            item {
                TopAppsCard(appStats = appStats)
            }

            // Collapsible developer simulation tools
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFCFD8DC).copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showDeveloperConsole = !showDeveloperConsole },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🛠️ Developer Simulation Console",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF37474F)
                            )
                            Icon(
                                imageVector = if (showDeveloperConsole) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                tint = Color(0xFF37474F)
                            )
                        }

                        AnimatedVisibility(visible = showDeveloperConsole) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Inject mock logs to trigger and verify pattern detections & coaching overlays instantly.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF455A64)
                                )

                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.simulateUsage("DOOM_SCROLL") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Doom Scroll", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { viewModel.simulateUsage("LATE_NIGHT_SPIKE") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Late Night", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { viewModel.simulateUsage("COMPULSIVE_REOPEN") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Compulsive Reopen", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { viewModel.simulateUsage("APP_SWITCHING_FATIGUE") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("App Switching", fontSize = 12.sp)
                                    }
                                    Button(
                                        onClick = { viewModel.simulateUsage("ESCALATION_TREND") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Weekly Escalation", fontSize = 12.sp)
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedButton(
                                    onClick = { viewModel.clearAllData() },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Clear All Data")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Settings / API Key Dialog
    if (showApiKeyDialog) {
        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = { Text("Gemini API Configuration") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Enter a Gemini API Key to enable live, personalized AI coaching messages. Leaving it blank falls back to local behavioral template nudges.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    OutlinedTextField(
                        value = tempApiKey,
                        onValueChange = { tempApiKey = it },
                        label = { Text("Gemini API Key") },
                        placeholder = { Text("AIzaSy...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveApiKey(tempApiKey)
                        showApiKeyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B))
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showApiKeyDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ActiveSessionCard(session: UsageSession) {
    val displayAppName = AppCategoryMapper.getDisplayName(session.packageName)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)) // soft red
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color.Red)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Currently Using: $displayAppName",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFC62828)
                )
                Text(
                    text = "Category: ${session.category} • Active session start logged.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD32F2F)
                )
            }
        }
    }
}

@Composable
fun ScreenTimeGaugeCard(totalDurationMs: Long) {
    val totalMins = totalDurationMs / 60000
    val hours = totalMins / 60
    val mins = totalMins % 60
    val limitMins = 180f // 3 hour daily baseline budget
    val progress = Math.min(1.0f, totalMins.toFloat() / limitMins)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Today's Usage",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(180.dp)
            ) {
                // Drawing circle gauge
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Gray background circle
                    drawCircle(
                        color = Color(0xFFEEEEEE),
                        radius = size.minDimension / 2 - 10.dp.toPx(),
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Colored progress sweep
                    drawArc(
                        color = when {
                            progress < 0.5f -> Color(0xFF4CAF50) // Green
                            progress < 0.8f -> Color(0xFFFFB74D) // Yellow/Orange
                            else -> Color(0xFFE57373) // Soft Red
                        },
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (hours > 0) "${hours}h ${mins}m" else "${mins}m",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF263238)
                    )
                    Text(
                        text = "of 3h limit",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = when {
                    progress < 0.5f -> "Excellent balance! Mindful day so far 🌱"
                    progress < 0.8f -> "Nearing moderate usage. Consider a short walk 🚶"
                    else -> "Screen time is high. Consider setting the phone aside 🧘"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF37474F)
            )
        }
    }
}

@Composable
fun RiskAlertsCard(
    activeRisks: List<PatternResult>,
    onNavigateToHistory: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Live Risk Status",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF263238)
            )
            
            Spacer(modifier = Modifier.height(12.dp))

            if (activeRisks.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFE8F5E9))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.SentimentSatisfied, contentDescription = null, tint = Color(0xFF2E7D32))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Your attention is balanced. No abnormal patterns detected 🌱",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF2E7D32)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (risk in activeRisks) {
                        val cardColor = when {
                            risk.riskScore < 0.5 -> Color(0xFFFFF9C4) // Soft yellow
                            risk.riskScore < 0.75 -> Color(0xFFFFE0B2) // Soft orange
                            else -> Color(0xFFFFCDD2) // Soft red
                        }

                        val title = when (risk.patternType) {
                            "DOOM_SCROLL" -> "Doom Scroll Spiral"
                            "LATE_NIGHT_SPIKE" -> "Late Night Screen Spike"
                            "COMPULSIVE_REOPEN" -> "Compulsive Reopen"
                            "APP_SWITCHING_FATIGUE" -> "Attention Fragmentation"
                            "ESCALATION_TREND" -> "Weekly Escalation Trend"
                            else -> "Screen Pattern Trigger"
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(cardColor)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(modifier = Modifier.weight(1.0f), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color.DarkGray,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "$title (${risk.appInvolved})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.DarkGray
                                    )
                                    Text(
                                        text = "Risk level: ${(risk.riskScore * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.Gray
                                    )
                                }
                            }

                            TextButton(onClick = onNavigateToHistory) {
                                Text("Reflect", color = Color(0xFF00796B), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryBreakdownCard(categoryStats: Map<String, Long>) {
    val total = categoryStats.values.sum().toFloat()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Time by Category",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF263238)
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (total == 0f) {
                Text(
                    text = "No category data for today yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    categoryStats.forEach { (category, durationMs) ->
                        val durationMins = durationMs / 60000
                        val percentage = durationMs.toFloat() / total
                        val barColor = when (category) {
                            AppCategoryMapper.SOCIAL -> Color(0xFF1E88E5)       // blue
                            AppCategoryMapper.ENTERTAINMENT -> Color(0xFFE53935) // red
                            AppCategoryMapper.PRODUCTIVITY -> Color(0xFF43A047)  // green
                            AppCategoryMapper.TOOLS -> Color(0xFF8E24AA)         // purple
                            else -> Color(0xFF78909C)                            // grey
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = category, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${durationMins}m (${(percentage * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            // Bar chart progress indicator
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFFEEEEEE))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(percentage)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopAppsCard(appStats: List<Pair<String, Long>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "Today's App Usage",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF263238)
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (appStats.isEmpty()) {
                Text(
                    text = "No usage stats recorded yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Show top 5 apps
                    appStats.take(5).forEach { (pkg, durationMs) ->
                        val durationMins = durationMs / 60000
                        val displayName = AppCategoryMapper.getDisplayName(pkg)
                        val category = AppCategoryMapper.mapPackage(pkg)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val icon = when (category) {
                                    AppCategoryMapper.SOCIAL -> Icons.Default.ChatBubble
                                    AppCategoryMapper.ENTERTAINMENT -> Icons.Default.PlayCircleFilled
                                    AppCategoryMapper.PRODUCTIVITY -> Icons.Default.Work
                                    AppCategoryMapper.TOOLS -> Icons.Default.Build
                                    else -> Icons.Default.Apps
                                }
                                val iconColor = when (category) {
                                    AppCategoryMapper.SOCIAL -> Color(0xFF1E88E5)
                                    AppCategoryMapper.ENTERTAINMENT -> Color(0xFFE53935)
                                    AppCategoryMapper.PRODUCTIVITY -> Color(0xFF43A047)
                                    AppCategoryMapper.TOOLS -> Color(0xFF8E24AA)
                                    else -> Color(0xFF78909C)
                                }

                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(iconColor.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = iconColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.LightGray
                                    )
                                }
                            }

                            Text(
                                text = "${durationMins} min",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF37474F)
                            )
                        }
                    }
                }
            }
        }
    }
}
