package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.getThemeStyle
import com.example.ui.theme.ThemeStyle
import com.example.ui.viewmodel.MainViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: MainViewModel, onNavigateToDetail: (Int) -> Unit) {
    val sessions by viewModel.allSessions.collectAsState()
    val themePreset by viewModel.themePreset.collectAsState()
    val themeStyle = getThemeStyle(themePreset)

    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Day", "Week", "Month", "Year", "All")

    val filteredSessions = remember(sessions, selectedTab) {
        val now = System.currentTimeMillis()
        val filterMillis = when (selectedTab) {
            0 -> 24 * 60 * 60 * 1000L // last 24 hours
            1 -> 7 * 24 * 60 * 60 * 1000L // 7 days
            2 -> 30 * 24 * 60 * 60 * 1000L // 30 days
            3 -> 365 * 24 * 60 * 60 * 1000L // 1 year
            else -> Long.MAX_VALUE
        }
        if (selectedTab == 4) sessions else sessions.filter { (now - it.endTime) <= filterMillis }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeStyle.background)
    ) {
        // Header
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Charging Logs",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = themeStyle.textPrimary
            )
            Text(
                text = "Compare session speeds and capacity changes",
                fontSize = 12.sp,
                color = themeStyle.textSecondary
            )
        }

        // Tab selection
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = themeStyle.background,
            contentColor = themeStyle.primary,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                    color = themeStyle.primary
                )
            },
            divider = {}
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = {
                        Text(
                            text = title,
                            fontSize = 12.sp,
                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                            color = if (selectedTab == index) themeStyle.primary else themeStyle.textSecondary
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Session List or Empty Placeholder
        if (filteredSessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 80.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(themeStyle.cardBg, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = themeStyle.textSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = "No charging sessions found",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeStyle.textPrimary
                    )
                    Text(
                        text = "Plug in your charger to capture automatic records.",
                        fontSize = 12.sp,
                        color = themeStyle.textSecondary,
                        modifier = Modifier.padding(horizontal = 40.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 80.dp), // bottom padding for navigation
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredSessions) { session ->
                    SessionRowItem(
                        session = session, 
                        themeStyle = themeStyle, 
                        onClick = { onNavigateToDetail(session.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun SessionRowItem(session: ChargingSession, themeStyle: ThemeStyle, onClick: () -> Unit) {
    val durationMin = (session.endTime - session.startTime) / 60000
    val deltaPercent = session.endPercent - session.startPercent
    val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

    val samples = remember(session) { session.getBatterySamples() }
    val maxTemp = remember(samples) { samples.maxOfOrNull { it.temperature } ?: 0f }
    
    val issues = remember(session, maxTemp) {
        val list = mutableListOf<String>()
        if (session.startPercent < 15) {
            list.add("Deep discharge (started at ${session.startPercent}%)")
        }
        if (session.completedToFull || session.endPercent >= 95) {
            list.add("High voltage stress (ended at ${session.endPercent}%)")
        }
        if (maxTemp > 38f) {
            list.add("High heat (${String.format("%.1f", maxTemp)}°C)")
        }
        list
    }
    
    val isGood = issues.isEmpty()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("session_item_card"),
        colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, themeStyle.border),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Status Badge and Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Color-coded badge for 'Good' or 'Needs Attention'
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isGood) themeStyle.batteryOk.copy(alpha = 0.15f)
                            else themeStyle.batteryWarn.copy(alpha = 0.15f)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(
                                    if (isGood) themeStyle.batteryOk else themeStyle.batteryWarn,
                                    CircleShape
                                )
                        )
                        Text(
                            text = if (isGood) "Good Session" else "Needs Attention",
                            color = if (isGood) themeStyle.batteryOk else themeStyle.batteryWarn,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Date
                Text(
                    text = sdf.format(Date(session.startTime)),
                    fontSize = 11.sp,
                    color = themeStyle.textSecondary,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main stats row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left details: Charger Type & Battery Delta
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                color = themeStyle.primary.copy(alpha = 0.12f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ElectricalServices,
                            contentDescription = null,
                            tint = themeStyle.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "+$deltaPercent% charged",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeStyle.textPrimary
                        )
                        Text(
                            text = "${session.chargerType} charger • $durationMin mins",
                            fontSize = 13.sp,
                            color = themeStyle.textSecondary
                        )
                    }
                }

                // Right details: Rates & Chevron
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = String.format("%.2f%%/m", session.avgRatePercentPerMin),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeStyle.primary
                        )
                        Text(
                            text = "charge rate",
                            fontSize = 10.sp,
                            color = themeStyle.textSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
                        contentDescription = "View Details",
                        tint = themeStyle.textSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Habits/Health explanation text
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = (if (isGood) themeStyle.batteryOk else themeStyle.batteryWarn).copy(alpha = 0.05f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = (if (isGood) themeStyle.batteryOk else themeStyle.batteryWarn).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(8.dp)
            ) {
                Text(
                    text = if (isGood) {
                        "✨ Healthy charging! You unplugged before reaching maximum voltage limits and avoided deep battery depletion."
                    } else {
                        "⚠️ Stressors: ${issues.joinToString(", ")}. Keeping charge between 20-80% prevents premature cell aging."
                    },
                    fontSize = 11.5.sp,
                    color = if (isGood) themeStyle.batteryOk else themeStyle.batteryWarn.copy(alpha = 0.9f),
                    lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
