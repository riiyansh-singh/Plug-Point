package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChargingSession
import com.example.data.SessionRepository
import com.example.service.ChargingForegroundService
import com.example.service.LiveChargingState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.os.BatteryManager
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DashboardStats(
    val averageRate: Double = 0.0,
    val totalSessionsCount: Int = 0,
    val longestSessionMinutes: Long = 0,
    val totalTimeMinutes: Long = 0,
    val averageSessionDurationMinutes: Long = 0,
    val batteryCareScore: Int = 100,
    val streakCount: Int = 0,
    val chargerTypeDistribution: Map<String, Int> = emptyMap(),
    val timeOfDayDistribution: Map<String, Int> = emptyMap() // Morning, Afternoon, Evening, Night
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SessionRepository(application)
    private val context = application.applicationContext

    val allSessions: StateFlow<List<ChargingSession>> = repository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val liveChargingState: StateFlow<LiveChargingState?> = ChargingForegroundService.liveState

    val themePreset: StateFlow<String> = repository.preferencesManager.themePreset
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "pastel_lavender")

    fun updateThemePreset(preset: String) {
        viewModelScope.launch {
            repository.preferencesManager.setThemePreset(preset)
        }
    }

    val isDarkMode: StateFlow<Boolean> = repository.preferencesManager.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val isPlaygroundMode: StateFlow<Boolean> = repository.preferencesManager.isPlaygroundMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isPlaygroundCharging: StateFlow<Boolean> = repository.preferencesManager.isPlaygroundCharging
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val streakCount: StateFlow<Int> = repository.preferencesManager.streakCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _isBatteryExempt = MutableStateFlow(false)
    val isBatteryExempt: StateFlow<Boolean> = _isBatteryExempt.asStateFlow()

    private val _deviceBatteryPercent = MutableStateFlow(100)
    val deviceBatteryPercent: StateFlow<Int> = _deviceBatteryPercent.asStateFlow()

    private val _isDevicePluggedIn = MutableStateFlow(false)
    val isDevicePluggedIn: StateFlow<Boolean> = _isDevicePluggedIn.asStateFlow()

    private val _deviceChargerType = MutableStateFlow("Unknown")
    val deviceChargerType: StateFlow<String> = _deviceChargerType.asStateFlow()

    private val batteryStatusReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level >= 0 && scale > 0) {
                    _deviceBatteryPercent.value = (level * 100f / scale).toInt()
                }

                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                _isDevicePluggedIn.value = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
                _deviceChargerType.value = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "AC"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                    else -> "AC"
                }
            }
        }
    }

    private val powerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val action = intent.action ?: return
            android.util.Log.d("MainViewModel", "Dynamic power receiver got: $action")
            
            // Check if isPlaygroundMode is active
            if (isPlaygroundMode.value) return

            val serviceIntent = Intent(context, ChargingForegroundService::class.java)
            if (action == Intent.ACTION_POWER_CONNECTED) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(serviceIntent)
                    } else {
                        context.startService(serviceIntent)
                    }
                } catch (e: Exception) {
                    android.util.Log.e("MainViewModel", "Failed to start service dynamically: ${e.message}")
                }
            } else if (action == Intent.ACTION_POWER_DISCONNECTED) {
                try {
                    context.stopService(serviceIntent)
                } catch (e: Exception) {
                    android.util.Log.e("MainViewModel", "Failed to stop service dynamically: ${e.message}")
                }
            }
        }
    }

    init {
        checkBatteryOptimizationExemption()
        
        // Register the battery status receiver
        try {
            context.registerReceiver(batteryStatusReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (e: Exception) {
            android.util.Log.e("MainViewModel", "Failed to register batteryStatusReceiver: ${e.message}", e)
        }
        
        // Register the dynamic receiver
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
            }
            context.registerReceiver(powerReceiver, filter)
        } catch (e: Exception) {
            android.util.Log.e("MainViewModel", "Failed to register powerReceiver: ${e.message}", e)
        }

        // Check initial charging status on startup and start tracking if plugged in
        viewModelScope.launch {
            try {
                if (!isPlaygroundMode.first()) {
                    val isCharging = checkIfCharging(context)
                    android.util.Log.d("MainViewModel", "Initial charging status check: $isCharging")
                    if (isCharging) {
                        val serviceIntent = Intent(context, ChargingForegroundService::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MainViewModel", "Failed during initial charging check: ${e.message}", e)
            }
        }
    }

    private fun checkIfCharging(context: Context): Boolean {
        return try {
            val batteryStatus: Intent? = context.registerReceiver(
                null, 
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        } catch (e: Exception) {
            false
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            context.unregisterReceiver(powerReceiver)
        } catch (e: Exception) {
            // Ignore
        }
        try {
            context.unregisterReceiver(batteryStatusReceiver)
        } catch (e: Exception) {
            // Ignore
        }
    }

    fun checkBatteryOptimizationExemption() {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        _isBatteryExempt.value = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }

    fun requestBatteryOptimizationExemption(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e: Exception) {
                // Fallback to settings screen
                val intent = Intent(Settings.ACTION_SETTINGS).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            }
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferencesManager.setDarkMode(enabled)
        }
    }

    fun togglePlaygroundMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.preferencesManager.setPlaygroundMode(enabled)
            if (!enabled) {
                stopSimulation()
            }
        }
    }

    fun startSimulation(startPct: Int, chargerType: String) {
        viewModelScope.launch {
            repository.preferencesManager.setPlaygroundCharging(true)
            val intent = Intent(context, ChargingForegroundService::class.java).apply {
                putExtra("EXTRA_SIMULATE", true)
                putExtra("EXTRA_START_PCT", startPct)
                putExtra("EXTRA_CHARGER_TYPE", chargerType)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
    }

    fun stopSimulation() {
        viewModelScope.launch {
            repository.preferencesManager.setPlaygroundCharging(false)
            val intent = Intent(context, ChargingForegroundService::class.java)
            context.stopService(intent)
        }
    }

    fun deleteSession(session: ChargingSession) {
        viewModelScope.launch {
            repository.deleteSession(session)
        }
    }

    suspend fun getSessionById(id: Int): ChargingSession? {
        return repository.getSessionById(id)
    }

    fun clearAllSessions() {
        viewModelScope.launch {
            repository.clearAll()
            repository.preferencesManager.resetStreak()
        }
    }

    // Stats calculations
    val dashboardStats: StateFlow<DashboardStats> = combine(allSessions, streakCount) { sessions, streak ->
        if (sessions.isEmpty()) {
            return@combine DashboardStats(streakCount = streak)
        }

        val totalSessions = sessions.size
        val totalDurationMillis = sessions.sumOf { it.endTime - it.startTime }
        val totalTimeMinutes = totalDurationMillis / 60000
        val avgDurationMinutes = if (totalSessions > 0) totalTimeMinutes / totalSessions else 0L
        
        val longestDurationMillis = sessions.maxOf { it.endTime - it.startTime }
        val longestSessionMinutes = longestDurationMillis / 60000

        val avgRate = sessions.map { it.avgRatePercentPerMin }.average()

        // Charger type distribution
        val chargerDistribution = sessions.groupBy { it.chargerType }.mapValues { it.value.size }

        // Time of day distribution
        val timeDistribution = mutableMapOf("Morning" to 0, "Afternoon" to 0, "Evening" to 0, "Night" to 0)
        val calendar = Calendar.getInstance()
        for (session in sessions) {
            calendar.timeInMillis = session.startTime
            val hour = calendar.get(Calendar.HOUR_OF_DAY)
            val category = when (hour) {
                in 5..11 -> "Morning"
                in 12..16 -> "Afternoon"
                in 17..20 -> "Evening"
                else -> "Night"
            }
            timeDistribution[category] = (timeDistribution[category] ?: 0) + 1
        }

        // Battery Care Score computation
        // Start from 100, deduct points for sub-optimal habits:
        // 1. Extreme charging (plugging in below 15%): -10 points per occurrence (up to -30)
        // 2. Charging fully to 100% and holding it there: -5 points per occurrence (up to -20)
        // 3. Extremely hot charging sessions (>38°C): -15 points per occurrence (up to -30)
        // 4. Overly long sessions (plugged in >6 hours): -5 points per occurrence (up to -20)
        var score = 100
        var extremeDischargeDeduction = 0
        var completedFullDeduction = 0
        var overheatDeduction = 0
        var overlongDeduction = 0

        for (session in sessions.take(15)) { // look at last 15 sessions for a rolling score
            if (session.startPercent < 15) {
                extremeDischargeDeduction += 8
            }
            if (session.completedToFull) {
                completedFullDeduction += 4
            }
            // Check average/max temperature from samples
            val samples = session.getBatterySamples()
            val maxTemp = samples.maxOfOrNull { it.temperature } ?: 0f
            if (maxTemp > 38f) {
                overheatDeduction += 12
            }
            val durationMin = (session.endTime - session.startTime) / 60000
            if (durationMin > 360) {
                overlongDeduction += 6
            }
        }

        score -= extremeDischargeDeduction.coerceAtMost(25)
        score -= completedFullDeduction.coerceAtMost(20)
        score -= overheatDeduction.coerceAtMost(30)
        score -= overlongDeduction.coerceAtMost(15)
        score = score.coerceIn(30, 100)

        DashboardStats(
            averageRate = avgRate,
            totalSessionsCount = totalSessions,
            longestSessionMinutes = longestSessionMinutes,
            totalTimeMinutes = totalTimeMinutes,
            averageSessionDurationMinutes = avgDurationMinutes,
            batteryCareScore = score,
            streakCount = streak,
            chargerTypeDistribution = chargerDistribution,
            timeOfDayDistribution = timeDistribution
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    fun exportToCsv(context: Context) {
        viewModelScope.launch {
            val sessions = repository.allSessions.first()
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            
            val csvHeader = "ID,Start Time,End Time,Duration (Mins),Start %,End %,Delta %,Type,Completed Full,Avg Rate (%/min)\n"
            val csvBody = sessions.joinToString("\n") {
                val duration = (it.endTime - it.startTime) / 60000
                val delta = it.endPercent - it.startPercent
                "${it.id},${sdf.format(Date(it.startTime))},${sdf.format(Date(it.endTime))},$duration,${it.startPercent},${it.endPercent},$delta,${it.chargerType},${it.completedToFull},${String.format(Locale.US, "%.3f", it.avgRatePercentPerMin)}"
            }
            val csvContent = csvHeader + csvBody
            
            try {
                val file = File(context.cacheDir, "plugpoint_charging_sessions.csv")
                file.writeText(csvContent)
                
                val uri = FileProvider.getUriForFile(
                    context, 
                    "${context.packageName}.fileprovider", 
                    file
                )
                
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                
                val chooser = Intent.createChooser(intent, "Share Charging Logs CSV").apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(chooser)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
