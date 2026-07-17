package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.StatsBarChart
import com.example.ui.components.TimeOfDayPieChart
import com.example.ui.theme.getThemeStyle
import com.example.ui.theme.ThemeStyle
import com.example.ui.viewmodel.MainViewModel

@Composable
fun StatsScreen(viewModel: MainViewModel) {
    val sessions by viewModel.allSessions.collectAsState()
    val stats by viewModel.dashboardStats.collectAsState()
    val themePreset by viewModel.themePreset.collectAsState()
    val themeStyle = getThemeStyle(themePreset)
    
    val scrollState = rememberScrollState()

    // Calculate charge rate by charger type
    val speedByChargerType = remember(sessions) {
        val groups = sessions.groupBy { it.chargerType }
        val map = mutableMapOf<String, Double>()
        listOf("AC", "USB", "Wireless").forEach { type ->
            val typeSessions = groups[type] ?: emptyList()
            val avg = if (typeSessions.isNotEmpty()) {
                typeSessions.map { it.avgRatePercentPerMin }.average()
            } else {
                0.0
            }
            map[type] = avg
        }
        map
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeStyle.background)
            .verticalScroll(scrollState)
            .padding(16.dp)
            .padding(bottom = 80.dp), // space for navigation bar
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column {
            Text(
                text = "Habit Analytics",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = themeStyle.textPrimary
            )
            Text(
                text = "Understand your power profiles and care diagnostics",
                fontSize = 12.sp,
                color = themeStyle.textSecondary
            )
        }

        // Advanced Charging Stats Grid (2 rows x 2 columns)
        val peakChargingPeriod = remember(stats.timeOfDayDistribution) {
            val maxEntry = stats.timeOfDayDistribution.filter { it.value > 0 }.maxByOrNull { it.value }
maxEntry?.key ?: "Evening"
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatsGridItem(
                    modifier = Modifier.weight(1f),
                    label = "Charging Streak",
                    value = "${stats.streakCount} Days",
                    color = themeStyle.batteryOk,
                    icon = Icons.Default.Whatshot,
                    themeStyle = themeStyle
                )
                StatsGridItem(
                    modifier = Modifier.weight(1f),
                    label = "Avg Duration",
                    value = "${stats.averageSessionDurationMinutes} mins",
                    color = themeStyle.primary,
                    icon = Icons.Default.Timer,
                    themeStyle = themeStyle
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatsGridItem(
                    modifier = Modifier.weight(1f),
                    label = "Longest Charge",
                    value = "${stats.longestSessionMinutes} mins",
                    color = themeStyle.primary,
                    icon = Icons.Default.Schedule,
                    themeStyle = themeStyle
                )
                StatsGridItem(
                    modifier = Modifier.weight(1f),
                    label = "Frequent Time",
                    value = peakChargingPeriod,
                    color = themeStyle.primary,
                    icon = Icons.Default.AutoAwesome,
                    themeStyle = themeStyle
                )
            }
        }

        // Habit Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Habit Summary",
                    tint = themeStyle.primary,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Charging Habit Summary",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeStyle.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val descriptionText = if (sessions.isEmpty()) {
                        "No charging habits recorded yet. Plug in your device to start tracking your schedules, streaks, and battery health trends!"
                    } else {
                        "You typically charge your phone in the $peakChargingPeriod for an average of ${stats.averageSessionDurationMinutes} minutes. Your active tracking streak is currently at ${stats.streakCount} days!"
                    }
                    Text(
                        text = descriptionText,
                        fontSize = 12.sp,
                        color = themeStyle.textSecondary,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // NATIVE GRAPH 1: SPEED COMPARISON
        StatsBarChart(
            data = speedByChargerType,
            title = "Average Charging Speed (% / min)"
        )

        // NATIVE GRAPH 2: TIME OF DAY DISTRIBUTION
        TimeOfDayPieChart(
            data = stats.timeOfDayDistribution
        )

        // DIAGNOSTIC CARDS
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = "Diagnostics",
                        tint = themeStyle.batteryOk
                    )
                    Text(
                        text = "Electrochemical Recommendations",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeStyle.textPrimary
                    )
                }

                Text(
                    text = "• Avoid High Temperatures: Your charts show temperature trends during charging. Heat is the #1 accelerant of lithium-ion anode corrosion. Keep phone out of warm blankets while plugged in.",
                    fontSize = 11.sp,
                    color = themeStyle.textSecondary,
                    lineHeight = 15.sp
                )

                Text(
                    text = "• Optimize Cycle Depths: Aim to keep your charge percentage between 20% and 80%. Repeatedly draining to 0% and charging to 100% reduces long-term battery cell cycles by up to 50%.",
                    fontSize = 11.sp,
                    color = themeStyle.textSecondary,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
fun StatsGridItem(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    themeStyle: ThemeStyle
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, themeStyle.border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textSecondary
                )
                Text(
                    text = value,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = color
                )
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color.copy(alpha = 0.8f),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}
