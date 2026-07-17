package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

data class BatterySample(
    val timestamp: Long,
    val percent: Int,
    val temperature: Float, // in Celsius
    val voltage: Int // in mV
)

@Entity(tableName = "charging_sessions")
data class ChargingSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val startTime: Long,
    val endTime: Long,
    val startPercent: Int,
    val endPercent: Int,
    val chargerType: String, // AC, USB, Wireless, Unknown
    val completedToFull: Boolean,
    val avgRatePercentPerMin: Double,
    val samplesJson: String // Serialized list of BatterySample
) {
    fun getBatterySamples(): List<BatterySample> {
        if (samplesJson.isBlank()) return emptyList()
        return try {
            samplesJson.split(";").filter { it.isNotBlank() }.map { sampleStr ->
                val parts = sampleStr.split(",")
                BatterySample(
                    timestamp = parts[0].toLong(),
                    percent = parts[1].toInt(),
                    temperature = parts.getOrNull(2)?.toFloatOrNull() ?: 0f,
                    voltage = parts.getOrNull(3)?.toIntOrNull() ?: 0
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    companion object {
        fun serializeSamples(samples: List<BatterySample>): String {
            return samples.joinToString(";") { "${it.timestamp},${it.percent},${it.temperature},${it.voltage}" }
        }
    }
}
