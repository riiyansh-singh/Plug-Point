package com.example.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.SessionRepository
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StatsAggregationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        Log.d("StatsAggregationWorker", "Starting periodic stats aggregation...")
        return try {
            val repository = SessionRepository(applicationContext)
            val sessions = repository.allSessions.first()

            if (sessions.isNotEmpty()) {
                // Perform lightweight calculations on the background worker
                val totalSessions = sessions.size
                val completedToFullCount = sessions.count { it.completedToFull }
                val avgPercentDelta = sessions.map { it.endPercent - it.startPercent }.average()
                
                Log.d(
                    "StatsAggregationWorker", 
                    "Stats calculated: $totalSessions total sessions, $completedToFullCount completed to full. Avg percent gain: $avgPercentDelta%"
                )
            } else {
                Log.d("StatsAggregationWorker", "No sessions to aggregate yet.")
            }

            Result.success()
        } catch (e: Exception) {
            Log.e("StatsAggregationWorker", "Error calculating aggregate stats", e)
            Result.retry()
        }
    }
}
