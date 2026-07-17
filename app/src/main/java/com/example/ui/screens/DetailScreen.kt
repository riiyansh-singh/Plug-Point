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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChargingSession
import com.example.ui.components.SessionLineChart
import com.example.ui.theme.getThemeStyle
import com.example.ui.theme.ThemeStyle
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DetailScreen(
    sessionId: Int,
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit
) {
    var session by remember { mutableStateOf<ChargingSession?>(null) }
    val scrollState = rememberScrollState()
    val sessions by viewModel.allSessions.collectAsState()
    val themePreset by viewModel.themePreset.collectAsState()
    val themeStyle = getThemeStyle(themePreset)

    LaunchedEffect(sessionId, viewModel.allSessions) {
        session = viewModel.getSessionById(sessionId)
    }

    if (session == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(themeStyle.background),
            contentAlignment = Alignment.Center
        ) {
            Text("Loading session details...", color = themeStyle.textPrimary)
        }
        return
    }

    val s = session!!
    val durationMin = (s.endTime - s.startTime) / 60000
    val deltaPercent = s.endPercent - s.startPercent
    val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy 'at' h:mm a", Locale.getDefault())
    
    val samples = s.getBatterySamples()
    val maxTemp = samples.maxOfOrNull { it.temperature } ?: 0f
    val maxVoltage = samples.maxOfOrNull { it.voltage } ?: 0

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeStyle.background)
            .verticalScroll(scrollState)
            .padding(16.dp)
            .padding(bottom = 80.dp), // space for bottom padding
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(themeStyle.cardBg)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = themeStyle.textPrimary
                )
            }
            Text(
                text = "Session Deep Dive",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = themeStyle.textPrimary
            )
            IconButton(
                onClick = {
                    viewModel.deleteSession(s)
                    onNavigateBack()
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(themeStyle.cardBg)
                    .testTag("delete_session_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Log",
                    tint = themeStyle.batteryWarn
                )
            }
        }

        // Summary Card
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = sdf.format(Date(s.startTime)),
                    fontSize = 12.sp,
                    color = themeStyle.textSecondary,
                    fontWeight = FontWeight.Medium
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "+$deltaPercent%",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Black,
                            color = themeStyle.primary
                        )
                        Text(
                            text = "${s.startPercent}% → ${s.endPercent}%",
                            fontSize = 12.sp,
                            color = themeStyle.textSecondary
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${durationMin}m",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "${s.chargerType} Power",
                            fontSize = 12.sp,
                            color = themeStyle.textSecondary
                        )
                    }
                }
            }
        }

        // VISUAL LINE CHART CARD
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Charging Slope Chart",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textPrimary
                )
                Spacer(modifier = Modifier.height(16.dp))
                SessionLineChart(
                    samples = samples,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                )
            }
        }

        // ADAPTIVE WARNINGS LOGIC
        val healthWarnings = remember(s, sessions) {
            val list = mutableListOf<String>()
            if (s.startPercent < 15) {
                list.add("Deep Discharge Stress: Plugging in at ${s.startPercent}% causes high electrochemical strain. Try plugging in around 20% to increase battery lifespan.")
            }
            if (s.completedToFull) {
                list.add("High Voltage Plateau: Leaving the phone on charger at 100% causes mechanical degradation of cathode materials. Unplugging around 80-90% helps conserve lifespan.")
            }
            if (maxTemp > 38f) {
                list.add("Elevated Temperature ($maxTemp°C): High temperatures accelerate battery electrode aging. Avoid heavy gaming or processor load while connected to plugpoint.")
            }
            
            val otherSessions = sessions.filter { it.id != s.id }
            val typicalDurationMin = if (otherSessions.isNotEmpty()) {
                otherSessions.sumOf { (it.endTime - it.startTime) / 60000 } / otherSessions.size
            } else {
                0L
            }
            
            if (typicalDurationMin >= 15 && durationMin < (typicalDurationMin * 0.3).toInt() && durationMin < typicalDurationMin - 10) {
                list.add("Unusually Short Session: This session ($durationMin mins) was significantly shorter than your typical charging duration ($typicalDurationMin mins). Frequent short charges can strain calibration.")
            } else if (typicalDurationMin >= 10 && durationMin > (typicalDurationMin * 2.5).toInt() && durationMin > typicalDurationMin + 20) {
                list.add("Excessively Long Session: This session ($durationMin mins) was substantially longer than your typical charging duration ($typicalDurationMin mins). Leaving the phone connected way past average stresses materials.")
            } else if (durationMin < 5) {
                list.add("Micro-Charging: This session was unusually short ($durationMin mins). Too many micro-sessions confuse the operating system's fuel gauge calibration.")
            }
            list
        }

        if (healthWarnings.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Battery Health Alerts",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textPrimary
                )
                healthWarnings.forEach { alert ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF2E1C1F)),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, themeStyle.batteryWarn.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BatteryAlert,
                                contentDescription = "Alert",
                                tint = themeStyle.batteryWarn
                            )
                            Text(
                                text = alert,
                                fontSize = 11.sp,
                                color = Color(0xFFFFCDD2),
                                lineHeight = 14.sp
                            )
                        }
                    }
                }
            }
        }

        // SENSOR LOGS CARD
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Thermal & Voltage Metrics",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textPrimary
                )

                DetailMetricRow(
                    icon = Icons.Default.Thermostat,
                    tint = themeStyle.primary,
                    label = "Peak Temperature",
                    value = String.format("%.1f°C", maxTemp),
                    themeStyle = themeStyle
                )

                DetailMetricRow(
                    icon = Icons.Default.Power,
                    tint = themeStyle.primary,
                    label = "Max Charging Voltage",
                    value = "$maxVoltage mV",
                    themeStyle = themeStyle
                )

                DetailMetricRow(
                    icon = Icons.Default.Timer,
                    tint = themeStyle.batteryOk,
                    label = "Average Charging Rate",
                    value = String.format("%.3f%% / minute", s.avgRatePercentPerMin),
                    themeStyle = themeStyle
                )
            }
        }
    }
}

@Composable
fun DetailMetricRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    label: String,
    value: String,
    themeStyle: ThemeStyle
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(Color.White.copy(alpha = 0.05f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(label, fontSize = 12.sp, color = themeStyle.textSecondary)
        }
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}
