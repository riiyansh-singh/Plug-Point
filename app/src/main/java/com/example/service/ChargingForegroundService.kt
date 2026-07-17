package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.BatterySample
import com.example.data.ChargingSession
import com.example.data.SessionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class LiveChargingState(
    val isCharging: Boolean = false,
    val startTime: Long = 0,
    val currentPercent: Int = 0,
    val startPercent: Int = 0,
    val chargerType: String = "Unknown",
    val chargeRatePercentPerMin: Double = 0.0,
    val etaMinutes: Int = -1,
    val samples: List<BatterySample> = emptyList(),
    val currentTemp: Float = 0f,
    val currentVoltage: Int = 0
)

class ChargingForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: SessionRepository
    private var notificationManager: NotificationManager? = null

    private var startTime: Long = 0
    private var startPercent: Int = 0
    private var currentPercent: Int = 0
    private var currentTemp: Float = 0f
    private var currentVoltage: Int = 0
    private var chargerType: String = "Unknown"
    private val samples = mutableListOf<BatterySample>()

    private var isSimulated = false

    private var pollingJob: kotlinx.coroutines.Job? = null
    private var simulationJob: kotlinx.coroutines.Job? = null

    companion object {
        private const val CHANNEL_ID = "charging_session_channel"
        private const val NOTIFICATION_ID = 1101

        private val _liveState = MutableStateFlow<LiveChargingState?>(null)
        val liveState: StateFlow<LiveChargingState?> = _liveState.asStateFlow()
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_BATTERY_CHANGED && !isSimulated) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                val pct = if (level >= 0 && scale > 0) (level * 100f / scale).roundToInt() else 0
                
                val rawTemp = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)
                currentTemp = rawTemp / 10f // in C
                
                currentVoltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) // in mV
                
                val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, -1)
                chargerType = when (plugged) {
                    BatteryManager.BATTERY_PLUGGED_AC -> "AC"
                    BatteryManager.BATTERY_PLUGGED_USB -> "USB"
                    BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
                    else -> "AC" // fallback or mock
                }

                if (startPercent == 0) {
                    startPercent = pct
                    currentPercent = pct
                    startTime = System.currentTimeMillis()
                    // Add initial sample
                    val initialSample = BatterySample(startTime, pct, currentTemp, currentVoltage)
                    samples.add(initialSample)
                } else {
                    currentPercent = pct
                }

                updateLiveStateAndNotification()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        android.util.Log.d("ChargingForegroundService", "onCreate called")
        try {
            repository = SessionRepository(applicationContext)
            notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            createNotificationChannel()
        } catch (e: Exception) {
            android.util.Log.e("ChargingForegroundService", "Failed during onCreate: ${e.message}", e)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val simulate = intent?.getBooleanExtra("EXTRA_SIMULATE", false) ?: false
        isSimulated = simulate
        android.util.Log.d("ChargingForegroundService", "onStartCommand started: simulate=$simulate")

        try {
            // Save any active previous session before refreshing/restarting state
            if (startTime > 0L && samples.isNotEmpty()) {
                saveSessionToDb()
            }

            // Determine initial charging parameters and reset states
            if (isSimulated) {
                isSimulated = true
                chargerType = intent?.getStringExtra("EXTRA_CHARGER_TYPE") ?: "AC"
                startTime = System.currentTimeMillis()
                startPercent = intent?.getIntExtra("EXTRA_START_PCT", 35) ?: 35
                currentPercent = startPercent
                currentTemp = 28.5f
                currentVoltage = 3800
                samples.clear()
                samples.add(BatterySample(startTime, startPercent, currentTemp, currentVoltage))
                
                // Start simulation coroutine loop
                simulationJob?.cancel()
                simulationJob = serviceScope.launch {
                    try {
                        simulateChargingLoop()
                    } catch (e: Exception) {
                        android.util.Log.e("ChargingForegroundService", "Error in simulation loop: ${e.message}", e)
                    }
                }
            } else {
                startTime = 0L
                startPercent = 0
                currentPercent = 0
                currentTemp = 25f
                currentVoltage = 3700
                samples.clear()

                // Register receiver for real-time battery broadcasts with robust try-catch
                try {
                    unregisterReceiver(batteryReceiver)
                } catch (e: Exception) {
                    // Ignore if not registered yet
                }
                try {
                    registerReceiver(batteryReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                } catch (e: Exception) {
                    android.util.Log.e("ChargingForegroundService", "Error registering batteryReceiver: ${e.message}", e)
                }
            }

            // Start Foreground immediately to satisfy service constraints with full safety block
            try {
                startForeground(NOTIFICATION_ID, buildNotification("Plugged in for 0 minutes", "Gathering charging stats..."))
            } catch (e: Exception) {
                android.util.Log.e("ChargingForegroundService", "Foreground service start failed (potential background restriction): ${e.message}", e)
                // Fallback to updating live state/notifications on best-effort basis
                try {
                    notificationManager?.notify(NOTIFICATION_ID, buildNotification("Plug Point: Tracker active", "Gathering charging stats..."))
                } catch (ne: Exception) {
                    android.util.Log.e("ChargingForegroundService", "Best-effort notification update failed: ${ne.message}", ne)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("ChargingForegroundService", "Unhandled error in onStartCommand init: ${e.message}", e)
        }

        // Start polling coroutine loop for graphs
        pollingJob?.cancel()
        pollingJob = serviceScope.launch {
            try {
                while (true) {
                    delay(60000) // Sample once every 60 seconds
                    recordBatterySample()
                }
            } catch (e: Exception) {
                android.util.Log.e("ChargingForegroundService", "Polling coroutine failed or cancelled: ${e.message}", e)
            }
        }

        return START_NOT_STICKY
    }

    private fun getPretendIntervalMs(): Long {
        return when (chargerType) {
            "Fast" -> 30_000L      // 1% per 30 seconds (2% / min)
            "USB" -> 180_000L     // 1% per 3 minutes (0.33% / min)
            else -> 60_000L       // 1% per 1 minute (1% / min) - AC
        }
    }

    private suspend fun simulateChargingLoop() {
        while (isSimulated) {
            delay(10000) // Fast forward for emulator demonstration: 1% every 10 seconds!
            if (currentPercent < 100) {
                currentPercent += 1
                currentTemp += 0.1f
                currentVoltage += 15
                recordBatterySample()
                updateLiveStateAndNotification()
            } else {
                // Fully charged, we can stop
                break
            }
        }
    }

    private fun recordBatterySample() {
        if (startTime == 0L) return
        val timestamp = if (isSimulated) {
            val samplesCount = samples.size
            val interval = getPretendIntervalMs()
            startTime + (samplesCount * interval)
        } else {
            System.currentTimeMillis()
        }
        val sample = BatterySample(timestamp, currentPercent, currentTemp, currentVoltage)
        samples.add(sample)
        updateLiveStateAndNotification()
    }

    private fun calculateRateAndETA(): Pair<Double, Int> {
        if (startTime == 0L) return Pair(0.0, -1)
        val elapsedMillis = if (isSimulated) {
            val samplesCount = samples.size - 1
            val interval = getPretendIntervalMs()
            if (samplesCount > 0) samplesCount * interval else 0L
        } else {
            System.currentTimeMillis() - startTime
        }
        if (elapsedMillis <= 0) return Pair(0.0, -1)

        val elapsedMinutes = elapsedMillis / 60000.0
        val percentGained = currentPercent - startPercent
        
        // Calculate rate: percent gained per minute
        val rate = if (elapsedMinutes > 0.1) percentGained / elapsedMinutes else 0.0
        
        // Calculate ETA
        val eta = if (rate > 0.01) {
            val remainingPercent = 100 - currentPercent
            (remainingPercent / rate).roundToInt()
        } else {
            -1
        }

        return Pair(rate, eta)
    }

    private fun updateLiveStateAndNotification() {
        try {
            val (rate, eta) = calculateRateAndETA()
            
            val liveState = LiveChargingState(
                isCharging = true,
                startTime = startTime,
                currentPercent = currentPercent,
                startPercent = startPercent,
                chargerType = chargerType,
                chargeRatePercentPerMin = rate,
                etaMinutes = eta,
                samples = ArrayList(samples),
                currentTemp = currentTemp,
                currentVoltage = currentVoltage
            )

            _liveState.value = liveState

            val elapsedMillis = if (isSimulated) {
                val samplesCount = samples.size - 1
                val interval = getPretendIntervalMs()
                if (samplesCount > 0) samplesCount * interval else 0L
            } else if (startTime > 0L) {
                System.currentTimeMillis() - startTime
            } else {
                0L
            }
            val elapsedMinutes = elapsedMillis / 60000

            val minStr = if (elapsedMinutes == 1L) "minute" else "minutes"
            val titleText = "Plugged in for $elapsedMinutes $minStr"
            val etaStr = if (eta >= 0) "$eta mins to 100%" else "Calculating ETA..."
            val contentText = "$currentPercent% • $etaStr • $chargerType"
            
            try {
                notificationManager?.notify(NOTIFICATION_ID, buildNotification(titleText, contentText))
            } catch (ne: Exception) {
                android.util.Log.e("ChargingForegroundService", "Failed to update notification: ${ne.message}", ne)
            }

            // Trigger live update of widgets
            try {
                val widgetIntent = Intent(this, com.example.widget.PlugPointWidget::class.java).apply {
                    action = android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE
                }
                val ids = android.appwidget.AppWidgetManager.getInstance(this).getAppWidgetIds(
                    android.content.ComponentName(this, com.example.widget.PlugPointWidget::class.java)
                )
                widgetIntent.putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                sendBroadcast(widgetIntent)
            } catch (we: Exception) {
                android.util.Log.e("ChargingForegroundService", "Failed to broadcast widget update: ${we.message}", we)
            }
        } catch (e: Exception) {
            android.util.Log.e("ChargingForegroundService", "Error in updateLiveStateAndNotification: ${e.message}", e)
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, pendingIntentFlags)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_charging)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Charging Session Tracker",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Tracks charging session statistics in the background"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager?.createNotificationChannel(channel)
        }
    }

    private fun saveSessionToDb() {
        if (startTime == 0L || startPercent == 0 || samples.isEmpty()) return
        
        val endTime = if (isSimulated) {
            val samplesCount = samples.size - 1
            val interval = getPretendIntervalMs()
            startTime + if (samplesCount > 0) (samplesCount * interval) else 0L
        } else {
            System.currentTimeMillis()
        }
        val durationMin = (endTime - startTime) / 60000.0
        
        if (durationMin > 0.5 || isSimulated) { // only log sessions lasting more than 30 seconds to filter noise
            try {
                val percentGained = currentPercent - startPercent
                val avgRate = if (durationMin > 0.1) percentGained / durationMin else 0.0
                val completedToFull = currentPercent >= 95

                val session = ChargingSession(
                    startTime = startTime,
                    endTime = endTime,
                    startPercent = startPercent,
                    endPercent = currentPercent,
                    chargerType = chargerType,
                    completedToFull = completedToFull,
                    avgRatePercentPerMin = avgRate,
                    samplesJson = ChargingSession.serializeSamples(ArrayList(samples))
                )

                serviceScope.launch {
                    try {
                        repository.insertSession(session)
                        
                        // Track streak increment on successful plug session
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                        val todayStr = sdf.format(Date(endTime))
                        repository.preferencesManager.incrementStreak(todayStr)

                        // Update widgets after session insertion
                        try {
                            val widgetIntent = Intent(applicationContext, com.example.widget.PlugPointWidget::class.java).apply {
                                action = android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE
                            }
                            val ids = android.appwidget.AppWidgetManager.getInstance(applicationContext).getAppWidgetIds(
                                android.content.ComponentName(applicationContext, com.example.widget.PlugPointWidget::class.java)
                            )
                            widgetIntent.putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                            sendBroadcast(widgetIntent)
                        } catch (we: Exception) {
                            android.util.Log.e("ChargingForegroundService", "Failed to update widget on session insertion: ${we.message}", we)
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("ChargingForegroundService", "Failed to save session in database: ${e.message}", e)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("ChargingForegroundService", "Failed to build session data: ${e.message}", e)
            }
        }
    }

    override fun onDestroy() {
        android.util.Log.d("ChargingForegroundService", "onDestroy called")
        if (!isSimulated) {
            try {
                unregisterReceiver(batteryReceiver)
            } catch (e: Exception) {
                android.util.Log.w("ChargingForegroundService", "Failed to unregister receiver: ${e.message}")
            }
        }
        
        saveSessionToDb()

        try {
            serviceScope.cancel()
        } catch (e: Exception) {
            android.util.Log.e("ChargingForegroundService", "Failed to cancel service scope: ${e.message}", e)
        }
        _liveState.value = null

        try {
            val widgetIntent = Intent(this, com.example.widget.PlugPointWidget::class.java).apply {
                action = android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE
            }
            val ids = android.appwidget.AppWidgetManager.getInstance(this).getAppWidgetIds(
                android.content.ComponentName(this, com.example.widget.PlugPointWidget::class.java)
            )
            widgetIntent.putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            sendBroadcast(widgetIntent)
        } catch (e: Exception) {
            android.util.Log.e("ChargingForegroundService", "Failed to update widget on destroy: ${e.message}", e)
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
