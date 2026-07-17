package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DataUsage
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.SentimentNeutral
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChargingSession
import com.example.service.LiveChargingState
import com.example.ui.theme.getThemeStyle
import com.example.ui.theme.ThemeStyle
import com.example.ui.components.BatteryCareGauge
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(viewModel: MainViewModel, onNavigateToDetail: (Int) -> Unit) {
    val liveState by viewModel.liveChargingState.collectAsState()
    val sessions by viewModel.allSessions.collectAsState()
    val stats by viewModel.dashboardStats.collectAsState()
    
    // Live device state (unplugged or plugged)
    val deviceBatteryPercent by viewModel.deviceBatteryPercent.collectAsState()
    val isDevicePluggedIn by viewModel.isDevicePluggedIn.collectAsState()
    val deviceChargerType by viewModel.deviceChargerType.collectAsState()
    val themePreset by viewModel.themePreset.collectAsState()

    val themeStyle = getThemeStyle(themePreset)
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeStyle.background)
            .verticalScroll(scrollState)
            .padding(16.dp)
            .padding(bottom = 80.dp), // space for navigation bar
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // App Title Block
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = themeStyle.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = themeStyle.primary
                    )
                    Text(
                        text = themeStyle.batteryEmoji,
                        fontSize = 22.sp
                    )
                }
                Text(
                    text = themeStyle.description,
                    fontSize = 12.sp,
                    color = themeStyle.textSecondary
                )
            }

            // Streak indicator
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(themeStyle.cardBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = "Streak",
                    tint = themeStyle.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${stats.streakCount} Day Streak",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textPrimary
                )
            }
        }

        // Friendly Welcome Text
        Text(
            text = themeStyle.friendlyGreeting,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = themeStyle.textPrimary,
            modifier = Modifier.padding(bottom = 2.dp)
        )

        // MAIN BATTERY STATE WIDGET (Dynamic)
        if (liveState != null && liveState?.isCharging == true) {
            LiveChargingCard(state = liveState!!, themeStyle = themeStyle)
        } else {
            FriendlyDisconnectedCard(
                batteryPercent = deviceBatteryPercent,
                isPlugged = isDevicePluggedIn,
                chargerType = deviceChargerType,
                themeStyle = themeStyle
            )
        }

        // HEALTH SCORE & CHARGING HABITS ROW
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Care Score Card
            Card(
                modifier = Modifier.weight(1.1f),
                colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, themeStyle.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Battery Health Care",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeStyle.textSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    BatteryCareGauge(
                        score = stats.batteryCareScore,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }

            // Habits Summary Card
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, themeStyle.border)
            ) {
                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .height(180.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Your Habits",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeStyle.textSecondary
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HabitRow(
                            icon = Icons.Default.Timer,
                            title = "Avg Time",
                            value = "${stats.averageSessionDurationMinutes} mins",
                            themeStyle = themeStyle
                        )
                        HabitRow(
                            icon = Icons.Default.Speed,
                            title = "Avg Speed",
                            value = String.format("%.2f%%/m", stats.averageRate),
                            themeStyle = themeStyle
                        )
                        HabitRow(
                            icon = Icons.Default.DataUsage,
                            title = "Total Logs",
                            value = "${stats.totalSessionsCount}",
                            themeStyle = themeStyle
                        )
                    }

                    // Simple advice for children and seniors
                    val customAdvice = when {
                        stats.batteryCareScore >= 85 -> "Keep it up! Your battery is super strong!"
                        stats.batteryCareScore >= 70 -> "Good job! Try to unplug at 80% if you can."
                        else -> "Tip: Avoid letting it go below 20% to keep it safe!"
                    }
                    Text(
                        text = customAdvice,
                        fontSize = 10.sp,
                        color = themeStyle.textSecondary,
                        lineHeight = 12.sp
                    )
                }
            }
        }

        // WARNINGS PANEL
        val lastSession = sessions.firstOrNull()
        if (lastSession != null) {
            val durationMin = (lastSession.endTime - lastSession.startTime) / 60000
            val warningMessage = when {
                durationMin < 5 -> "Your last charge session was very short ($durationMin mins). Try to charge fully for best battery performance!"
                durationMin > 480 -> "Your last charge was over 8 hours! Unplugging when full keeps battery from wearing out."
                else -> null
            }

            if (warningMessage != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2D1E20)),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFCF6679).copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatteryAlert,
                            contentDescription = "Care Tip",
                            tint = Color(0xFFCF6679)
                        )
                        Text(
                            text = warningMessage,
                            fontSize = 11.sp,
                            color = Color(0xFFFFCDD2),
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }

        // RECENT LOGS SECTION
        if (sessions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Charges",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "History",
                        tint = themeStyle.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "History",
                        fontSize = 12.sp,
                        color = themeStyle.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            sessions.take(3).forEach { session ->
                LastSessionCard(
                    lastSession = session, 
                    themeStyle = themeStyle, 
                    onNavigateToDetail = onNavigateToDetail
                )
            }
        }
    }
}

@Composable
fun FriendlyDisconnectedCard(
    batteryPercent: Int,
    isPlugged: Boolean,
    chargerType: String,
    themeStyle: ThemeStyle
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friendly_disconnected_card"),
        colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, themeStyle.border)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "YOUR PHONE BATTERY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textSecondary,
                    letterSpacing = 0.1.sp
                )
                Text(
                    text = if (isPlugged) "PLUGGED IN" else "UNPLUGGED",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isPlugged) themeStyle.batteryOk else themeStyle.textSecondary
                )
            }

            // Big battery percentage with a smiley emoji
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                val batteryIconColor = when {
                    batteryPercent >= 80 -> themeStyle.batteryOk
                    batteryPercent >= 30 -> themeStyle.primary
                    else -> themeStyle.batteryWarn
                }
                
                // Visual Battery Jar representation
                Box(
                    modifier = Modifier
                        .size(height = 64.dp, width = 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(2.dp, themeStyle.textSecondary, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(batteryPercent / 100f)
                            .background(batteryIconColor)
                    )
                }

                Column {
                    Text(
                        text = "$batteryPercent%",
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        lineHeight = 42.sp
                    )
                    
                    val moodText = when {
                        batteryPercent >= 85 -> "Battery is super happy! 😎"
                        batteryPercent >= 30 -> "Battery feels good! 🙂"
                        else -> "Battery is sleepy, plug in! 😴"
                    }
                    Text(
                        text = moodText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = themeStyle.textPrimary
                    )
                }
            }

            // Clear, actionable advice
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(themeStyle.primary.copy(alpha = 0.05f))
                    .padding(12.dp)
            ) {
                val simpleActionMessage = if (isPlugged) {
                    "⚡ Connected to $chargerType! Plug Point is tracking your battery stats automatically in the background."
                } else {
                    "🔌 Connect your charger whenever you are ready! Plug Point will wake up automatically to log the statistics."
                }
                Text(
                    text = simpleActionMessage,
                    fontSize = 12.sp,
                    color = themeStyle.textPrimary,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
fun LiveChargingCard(state: LiveChargingState, themeStyle: ThemeStyle) {
    var elapsedMinutes by remember { mutableStateOf(0L) }

    LaunchedEffect(state.startTime) {
        while (true) {
            elapsedMinutes = (System.currentTimeMillis() - state.startTime) / 60000
            kotlinx.coroutines.delay(30000) // update timer every 30 seconds
        }
    }

    // Soft, breathing animation (pulsating scale and opacity)
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_charging_card"),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(themeStyle.accentGlow, themeStyle.cardBg)
                    )
                )
                .border(1.dp, themeStyle.primary.copy(alpha = 0.3f), RoundedCornerShape(24.dp))
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(themeStyle.primary.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.BatteryChargingFull,
                            contentDescription = "Charging",
                            tint = themeStyle.primary,
                            modifier = Modifier
                                .size(14.dp)
                                .graphicsLayer { this.alpha = alpha }
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ACTIVE CHARGING",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeStyle.primary,
                            letterSpacing = 0.1.sp
                        )
                    }

                    Text(
                        text = "Plugged for ${elapsedMinutes}m",
                        fontSize = 11.sp,
                        color = themeStyle.textSecondary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Prominent breathing charging icon container
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    this.alpha = alpha
                                }
                                .background(themeStyle.primary.copy(alpha = 0.15f), CircleShape)
                                .border(1.5.dp, themeStyle.primary.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = "Active breathing charging icon",
                                tint = themeStyle.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "${state.currentPercent}%",
                                fontSize = 46.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                lineHeight = 46.sp
                            )
                            Text(
                                text = "${state.chargerType} Charger Connected",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeStyle.textSecondary
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        val etaStr = if (state.etaMinutes >= 0) "${state.etaMinutes} mins" else "Calculating..."
                        Text(
                            text = etaStr,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeStyle.batteryOk
                        )
                        Text(
                            text = "ETA to 100%",
                            fontSize = 10.sp,
                            color = themeStyle.textSecondary
                        )
                    }
                }

                // Dynamic Progress Bar (from Professional Polish Theme)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(state.currentPercent / 100f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(themeStyle.primary)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val eta80 = if (state.currentPercent < 80) {
                            val mins80 = (((80 - state.currentPercent) / state.chargeRatePercentPerMin.coerceAtLeast(0.1))).toInt()
                            "${mins80}m until 80%"
                        } else {
                            "80% reached (Healthy unplug point!)"
                        }
                        Text(
                            text = eta80,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = themeStyle.textSecondary
                        )
                        Text(
                            text = if (state.etaMinutes >= 0) "${state.etaMinutes}m left" else "estimating...",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = themeStyle.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Detailed sensors row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SensorBox(
                        icon = Icons.Default.Speed,
                        label = "Charge Speed",
                        value = String.format("%.2f%% / m", state.chargeRatePercentPerMin),
                        themeStyle = themeStyle
                    )
                    SensorBox(
                        icon = Icons.Default.Thermostat,
                        label = "Battery Temp",
                        value = String.format("%.1f°C", state.currentTemp),
                        themeStyle = themeStyle
                    )
                    SensorBox(
                        icon = Icons.Default.Power,
                        label = "Voltage",
                        value = "${state.currentVoltage} mV",
                        themeStyle = themeStyle
                    )
                }
            }
        }
    }
}

@Composable
fun LastSessionCard(lastSession: ChargingSession?, themeStyle: ThemeStyle, onNavigateToDetail: (Int) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("last_session_card"),
        colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, themeStyle.border),
        onClick = { lastSession?.let { onNavigateToDetail(it.id) } }
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lastSession?.let {
                        val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                        sdf.format(Date(it.endTime))
                    } ?: "No data",
                    fontSize = 11.sp,
                    color = themeStyle.textSecondary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = lastSession?.chargerType ?: "AC",
                    fontSize = 11.sp,
                    color = themeStyle.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (lastSession != null) {
                val delta = lastSession.endPercent - lastSession.startPercent
                val durationMin = (lastSession.endTime - lastSession.startTime) / 60000

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "+$delta%",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Black,
                            color = themeStyle.primary
                        )
                        Text(
                            text = "${lastSession.startPercent}% → ${lastSession.endPercent}%",
                            fontSize = 11.sp,
                            color = themeStyle.textSecondary
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${durationMin}m",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "Duration",
                            fontSize = 10.sp,
                            color = themeStyle.textSecondary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Avg Speed: ${String.format("%.2f%%/m", lastSession.avgRatePercentPerMin)}",
                        fontSize = 11.sp,
                        color = themeStyle.textSecondary
                    )
                    Text(
                        text = if (lastSession.completedToFull) "Completed to Full" else "Partial Charge",
                        fontSize = 11.sp,
                        color = if (lastSession.completedToFull) themeStyle.batteryOk else themeStyle.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SensorBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector, 
    label: String, 
    value: String,
    themeStyle: ThemeStyle
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(Color.White.copy(alpha = 0.05f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = themeStyle.primary,
                modifier = Modifier.size(12.dp)
            )
        }
        Column {
            Text(label, fontSize = 8.sp, color = themeStyle.textSecondary)
            Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
    }
}

@Composable
fun HabitRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, 
    title: String, 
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = themeStyle.textSecondary,
                modifier = Modifier.size(14.dp)
            )
            Text(title, fontSize = 12.sp, color = themeStyle.textSecondary)
        }
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}
