package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.getThemeStyle
import com.example.ui.viewmodel.MainViewModel

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isPlaygroundMode by viewModel.isPlaygroundMode.collectAsState()
    val isPlaygroundCharging by viewModel.isPlaygroundCharging.collectAsState()
    val isBatteryExempt by viewModel.isBatteryExempt.collectAsState()
    val themePreset by viewModel.themePreset.collectAsState()

    val themeStyle = getThemeStyle(themePreset)

    var showClearConfirmation by remember { mutableStateOf(false) }

    // Launcher for Notification permission (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        // Handle result if needed
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themeStyle.background)
            .verticalScroll(scrollState)
            .padding(16.dp)
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Column {
            Text(
                text = "System Settings",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = themeStyle.textPrimary
            )
            Text(
                text = "Configure visual theme, device setup, and backup data",
                fontSize = 12.sp,
                color = themeStyle.textSecondary
            )
        }

        // 0. THEME COLOR PRESET CARD
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth().testTag("theme_selector_card")
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "CHOOSE YOUR THEME",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.primary,
                    letterSpacing = 0.1.sp
                )
                
                Text(
                    text = "Pick an easy-to-read color. Toy Sparky (Yellow) is designed to be extremely simple and fun for kids and seniors!",
                    fontSize = 12.sp,
                    color = themeStyle.textPrimary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val presets = listOf(
                        Triple("pastel_lavender", Color(0xFFD0BCFF), "Purple"),
                        Triple("forest_mint", Color(0xFF81C784), "Green"),
                        Triple("sunset_peach", Color(0xFFFFAB91), "Peach"),
                        Triple("sky_ocean", Color(0xFF90CAF9), "Blue"),
                        Triple("kids_canary", Color(0xFFFFF176), "Sparky 💛")
                    )

                    presets.forEach { (presetId, color, name) ->
                        val isSelected = themePreset == presetId
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.updateThemePreset(presetId) }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.Transparent,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = name,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) themeStyle.primary else themeStyle.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // 1. SYSTEM COUPLING / PERMISSIONS CARD
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "RELIABILITY & PERMISSIONS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textSecondary,
                    letterSpacing = 0.1.sp
                )

                // Battery exemption setting row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery Optimization",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeStyle.textPrimary
                        )
                        Text(
                            text = if (isBatteryExempt) "Exemption Authorized (Recommended)" else "Restricted by Android system",
                            fontSize = 11.sp,
                            color = if (isBatteryExempt) themeStyle.batteryOk else themeStyle.textSecondary
                        )
                    }
                    Button(
                        onClick = { viewModel.requestBatteryOptimizationExemption(context) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBatteryExempt) Color.DarkGray else themeStyle.primary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        enabled = !isBatteryExempt,
                        modifier = Modifier.testTag("request_battery_opt_button")
                    ) {
                        Text(
                            text = if (isBatteryExempt) "Exempt" else "Exempt",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBatteryExempt) Color.LightGray else Color.Black
                        )
                    }
                }

                // Notification Permission Row (For Android 13+)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Divider(color = themeStyle.textSecondary.copy(alpha = 0.1f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Charging Alerts",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeStyle.textPrimary
                            )
                            Text(
                                text = "Required to show active live ETA indicators",
                                fontSize = 11.sp,
                                color = themeStyle.textSecondary
                            )
                        }
                        Button(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = themeStyle.primary),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Grant", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }
                    }
                }
            }
        }

        // 2. BACKUP & EXPORTS CARD
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "DATA MANAGEMENT",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.textSecondary,
                    letterSpacing = 0.1.sp
                )

                // Export row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.exportToCsv(context) }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = themeStyle.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Export Charging Sessions", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = themeStyle.textPrimary)
                            Text("Generates standard .CSV and opens share intent", fontSize = 11.sp, color = themeStyle.textSecondary)
                        }
                    }
                }

                Divider(color = themeStyle.textSecondary.copy(alpha = 0.1f))

                // Reset database row
                if (!showClearConfirmation) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showClearConfirmation = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                tint = themeStyle.batteryWarn,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Clear Logging Database", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = themeStyle.textPrimary)
                                Text("Permanently erase all charging history", fontSize = 11.sp, color = themeStyle.textSecondary)
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Are you absolutely sure? This cannot be undone.",
                            color = themeStyle.batteryWarn,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.clearAllSessions()
                                    showClearConfirmation = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = themeStyle.batteryWarn),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Yes, Clear All", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                            Button(
                                onClick = { showClearConfirmation = false },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // 3. INTERACTIVE SIMULATION / PLAYGROUND CARD (FOR EMULATORS)
        Card(
            colors = CardDefaults.cardColors(containerColor = themeStyle.cardBg),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, themeStyle.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "EMULATOR PLAYGROUND SIMULATOR",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = themeStyle.primary,
                    letterSpacing = 0.1.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Simulation Mode",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeStyle.textPrimary
                        )
                        Text(
                            text = "Test plug-in actions and line graphs directly",
                            fontSize = 11.sp,
                            color = themeStyle.textSecondary
                        )
                    }
                    Switch(
                        checked = isPlaygroundMode,
                        onCheckedChange = { viewModel.togglePlaygroundMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = themeStyle.primary,
                            checkedTrackColor = themeStyle.primary.copy(alpha = 0.4f)
                        )
                    )
                }

                if (isPlaygroundMode) {
                    Divider(color = themeStyle.textSecondary.copy(alpha = 0.1f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Simulator Trigger",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = themeStyle.textPrimary
                            )
                            Text(
                                text = if (isPlaygroundCharging) "Charging at 1% / 10s" else "Charger disconnected",
                                fontSize = 11.sp,
                                color = if (isPlaygroundCharging) themeStyle.batteryOk else themeStyle.textSecondary
                            )
                        }

                        Button(
                            onClick = {
                                if (isPlaygroundCharging) {
                                    viewModel.stopSimulation()
                                } else {
                                    viewModel.startSimulation(35, "AC")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaygroundCharging) themeStyle.batteryWarn else themeStyle.batteryOk
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaygroundCharging) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = Color.Black
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPlaygroundCharging) "Stop" else "Plug In",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                }
            }
        }

        // 4. DEPENDENCY TECHNICAL DISCLOSURE CARD (HILT & DATASTORE AS REQUESTED)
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
                        imageVector = Icons.Default.Code,
                        contentDescription = "Dependencies",
                        tint = themeStyle.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Technical Dependencies Info",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = themeStyle.textSecondary
                    )
                }

                Text(
                    text = "As requested, here is the verified dependency declaration list for integrating Hilt (Dependency Injection) and Jetpack DataStore (Preferences Persistence) in production-ready projects:",
                    fontSize = 11.sp,
                    color = themeStyle.textSecondary,
                    lineHeight = 14.sp
                )

                Text(
                    text = """
// 1. libs.versions.toml
[versions]
hilt = "2.51.1"
datastore = "1.1.7"

[libraries]
hilt-android = { group = "com.google.dagger", name = "hilt-android", version.ref = "hilt" }
hilt-compiler = { group = "com.google.dagger", name = "hilt-compiler", version.ref = "hilt" }
androidx-datastore-preferences = { group = "androidx.datastore", name = "datastore-preferences", version.ref = "datastore" }

// 2. app/build.gradle.kts
dependencies {
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.datastore.preferences)
}
                    """.trimIndent(),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = themeStyle.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                        .padding(8.dp),
                    lineHeight = 11.sp
                )
            }
        }
    }
}
