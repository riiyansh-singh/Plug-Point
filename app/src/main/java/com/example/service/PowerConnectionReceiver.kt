package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.util.Log

class PowerConnectionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.d("PowerConnectionReceiver", "Received broadcast: $action")

        val serviceIntent = Intent(context, ChargingForegroundService::class.java)

        when (action) {
            Intent.ACTION_POWER_CONNECTED -> {
                startChargingTracker(context, serviceIntent)
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                try {
                    Log.d("PowerConnectionReceiver", "Stopping ChargingForegroundService on power disconnect")
                    context.stopService(serviceIntent)
                } catch (e: Exception) {
                    Log.e("PowerConnectionReceiver", "Failed to stop ChargingForegroundService: ${e.message}", e)
                }
            }
            Intent.ACTION_BOOT_COMPLETED -> {
                // If the device reboots and is currently charging, resume background tracking!
                if (isDeviceCharging(context)) {
                    startChargingTracker(context, serviceIntent)
                }
            }
        }
    }

    private fun startChargingTracker(context: Context, serviceIntent: Intent) {
        try {
            Log.d("PowerConnectionReceiver", "Starting ChargingForegroundService tracker")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (e: Exception) {
            Log.e("PowerConnectionReceiver", "Failed to start ChargingForegroundService tracker: ${e.message}", e)
        }
    }

    private fun isDeviceCharging(context: Context): Boolean {
        return try {
            val batteryStatus: Intent? = context.registerReceiver(
                null, 
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val status = batteryStatus?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        } catch (e: Exception) {
            Log.e("PowerConnectionReceiver", "Failed to check if device is charging: ${e.message}", e)
            false
        }
    }
}
