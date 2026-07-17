package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.R
import com.example.data.AppDatabase
import com.example.service.ChargingForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlugPointWidget : AppWidgetProvider() {

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val liveState = ChargingForegroundService.liveState.value
        
        if (liveState != null && liveState.isCharging) {
            // Live charging state is active
            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.plugpoint_widget_layout)
                views.setTextViewText(R.id.widget_status_title, "Charging: ${liveState.currentPercent}%")
                
                val etaStr = if (liveState.etaMinutes >= 0) "${liveState.etaMinutes}m to full" else "Analyzing rate..."
                views.setTextViewText(R.id.widget_status_desc, "${liveState.chargerType} • $etaStr")
                
                val rateStr = String.format("%.2f%%/min • %.1f°C", liveState.chargeRatePercentPerMin, liveState.currentTemp)
                views.setTextViewText(R.id.widget_sub_stats, rateStr)
                
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        } else {
            // Read last session asynchronously
            widgetScope.launch {
                val lastSession = withContext(Dispatchers.IO) {
                    try {
                        val db = AppDatabase.getDatabase(context)
                        db.chargingSessionDao().getLatestSession()
                    } catch (e: Exception) {
                        null
                    }
                }

                for (appWidgetId in appWidgetIds) {
                    val views = RemoteViews(context.packageName, R.layout.plugpoint_widget_layout)
                    views.setTextViewText(R.id.widget_status_title, "Not Charging")
                    if (lastSession != null) {
                        val duration = (lastSession.endTime - lastSession.startTime) / 60000
                        views.setTextViewText(R.id.widget_status_desc, "Last: +${lastSession.endPercent - lastSession.startPercent}% in ${duration} mins")
                        views.setTextViewText(R.id.widget_sub_stats, "Avg rate: ${String.format("%.2f", lastSession.avgRatePercentPerMin)}%/min • ${lastSession.chargerType}")
                    } else {
                        views.setTextViewText(R.id.widget_status_desc, "Plug in to start tracking")
                        views.setTextViewText(R.id.widget_sub_stats, "System Monitoring Active")
                    }
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // Whenever there's any state change, we refresh all instances of this widget
        val appWidgetManager = AppWidgetManager.getInstance(context)
        val thisWidget = ComponentName(context, PlugPointWidget::class.java)
        val appWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
        onUpdate(context, appWidgetManager, appWidgetIds)
    }
}
