package com.example.digitaldetoxcoach.ui.patterns

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.digitaldetoxcoach.detection.PatternResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatternHistoryScreen(
    viewModel: PatternHistoryViewModel,
    onBack: () -> Unit
) {
    val patternsList by viewModel.patternsList.collectAsState()

    // Reload history on composition
    LaunchedEffect(Unit) {
        viewModel.loadHistory()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFECEFF1),
                        Color(0xFFE0F2F1)
                    )
                )
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Attention Log",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF004D40)
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF004D40)
                            )
                        }
                    },
                    actions = {
                        if (patternsList.isNotEmpty()) {
                            IconButton(onClick = { viewModel.clearHistory() }) {
                                Icon(
                                    Icons.Default.DeleteSweep,
                                    contentDescription = "Clear History",
                                    tint = Color(0xFFB71C1C)
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
                )
            }
        ) { padding ->
            if (patternsList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🌱", fontSize = 72.sp, modifier = Modifier.padding(bottom = 16.dp))
                        Text(
                            text = "Log is empty",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF004D40)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "As you use your phone, any doom scrolling, late-night spikes, or focus fragmentation will appear here with reflection prompts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(patternsList) { pattern ->
                        PatternResultItem(pattern = pattern)
                    }
                }
            }
        }
    }
}

@Composable
fun PatternResultItem(pattern: PatternResult) {
    val date = Date(pattern.detectedAt)
    val sdf = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
    val dateString = sdf.format(date)

    val title = when (pattern.patternType) {
        "DOOM_SCROLL" -> "Doom Scroll Spiral"
        "LATE_NIGHT_SPIKE" -> "Late Night Screen Spike"
        "COMPULSIVE_REOPEN" -> "Compulsive Reopen Cycle"
        "APP_SWITCHING_FATIGUE" -> "Attention Fragmentation"
        "ESCALATION_TREND" -> "Weekly Escalation Trend"
        else -> "Screen Pattern Triggered"
    }

    val themeColor = when (pattern.patternType) {
        "DOOM_SCROLL" -> Color(0xFF1E88E5) // Blue
        "LATE_NIGHT_SPIKE" -> Color(0xFFFB8C00) // Orange
        "COMPULSIVE_REOPEN" -> Color(0xFFE53935) // Red
        "APP_SWITCHING_FATIGUE" -> Color(0xFF8E24AA) // Purple
        "ESCALATION_TREND" -> Color(0xFF43A047) // Green
        else -> Color(0xFF78909C)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header: Title and Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1.0f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = themeColor
                    )
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(themeColor.copy(alpha = 0.1f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${(pattern.riskScore * 100).toInt()}% Risk",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = themeColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Body: Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color.LightGray,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = pattern.contextDetails,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.DarkGray
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer: Intervention Nudge Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1F8E9)) // light calm green background
                    .padding(12.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Micro-Intervention Nudge",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    // Look up a placeholder coaching message if contextDetails doesn't store it,
                    // but wait! CoachingMessageGenerator creates it. We store the details in DB
                    // and we can display a custom template, but let's query the generator or since
                    // the generator generated the message and saved it, wait:
                    // Did we save the message inside PatternResult? Yes, wait!
                    // PatternResult only has packageName, category, startTime, endTime... wait.
                    // PatternResult has: patternType, riskScore, appInvolved, detectedAt, contextDetails.
                    // We can reconstruct a demo coaching text from CoachingMessageGenerator,
                    // or since contextDetails stores details, what if we show a reflection?
                    // Let's print a reflection quote based on pattern type!
                    val reflectionText = getReflectionPrompt(pattern.patternType, pattern.appInvolved)
                    Text(
                        text = "\"$reflectionText\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = Color(0xFF33691E)
                    )
                }
            }
        }
    }
}

// Generates a mock review reflection based on pattern type, to help users review in log
private fun getReflectionPrompt(patternType: String, appName: String): String {
    return when (patternType) {
        "DOOM_SCROLL" -> "Did scrolling $appName bring you the value or calm you sought, or was it just a comfort habit?"
        "LATE_NIGHT_SPIKE" -> "Late usage of $appName can push back sleep. Was it worth the delay, or would rest have served you better?"
        "COMPULSIVE_REOPEN" -> "You reopened $appName very quickly after closing. What need did you feel compelled to check?"
        "APP_SWITCHING_FATIGUE" -> "Jumping between apps divides focus. What is one task you can give your undivided attention to right now?"
        "ESCALATION_TREND" -> "Your weekly usage of $appName spiked by over 40%. What triggered this increase, and is it a trend you want to sustain?"
        else -> "Let's take a mindful pause to review this screen session."
    }
}
