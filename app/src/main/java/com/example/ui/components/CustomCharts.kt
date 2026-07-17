package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BatterySample
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Theme helper colors (Professional Polish Palette)
val NeonGreen = Color(0xFFB3FFB3) // Minty light green
val NeonBlue = Color(0xFFD0BCFF)  // Light pastel purple/violet accent
val NeonOrange = Color(0xFFFFB4AB) // Light coral/peach
val NeonRed = Color(0xFFF2B8B5)    // Material 3 Error red/pink
val DarkBackground = Color(0xFF1C1B1F) // Deep slate background
val CardBackground = Color(0xFF2B2930) // Elevated slate container background
val BorderColor = Color(0xFF49454F)     // Core material outline color
val TextPrimary = Color(0xFFE6E1E5)     // Core text color
val TextSecondary = Color(0xFF938F99)   // Muted text color

@Composable
fun BatteryCareGauge(score: Int, modifier: Modifier = Modifier) {
    val animatedScore = remember { Animatable(0f) }
    LaunchedEffect(score) {
        animatedScore.animateTo(
            targetValue = score.toFloat(),
            animationSpec = tween(durationMillis = 1000)
        )
    }

    val color = when {
        score >= 85 -> NeonGreen
        score >= 70 -> NeonBlue
        score >= 50 -> NeonOrange
        else -> NeonRed
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(160.dp)) {
            val sweepAngle = 240f
            val startAngle = 150f
            
            // Background arc
            drawArc(
                color = Color.DarkGray.copy(alpha = 0.3f),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
            )

            // Foreground progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(color.copy(alpha = 0.4f), color),
                    center = Offset(size.width / 2, size.height / 2)
                ),
                startAngle = startAngle,
                sweepAngle = (animatedScore.value / 100f) * sweepAngle,
                useCenter = false,
                style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = score.toString(),
                fontSize = 38.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = "Battery Care",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color.LightGray
            )
            val scoreLabel = when {
                score >= 85 -> "Excellent"
                score >= 70 -> "Good"
                score >= 50 -> "Average"
                else -> "Warning"
            }
            Text(
                text = scoreLabel,
                fontSize = 12.sp,
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
fun SessionLineChart(samples: List<BatterySample>, modifier: Modifier = Modifier) {
    if (samples.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text("No graph samples available for this session", color = Color.Gray, fontSize = 12.sp)
        }
        return
    }

    val animatedProgress = remember { Animatable(0f) }
    LaunchedEffect(samples) {
        animatedProgress.animateTo(1f, animationSpec = tween(1000))
    }

    val minPct = samples.minOf { it.percent }
    val maxPct = samples.maxOf { it.percent }
    val pctRange = (maxPct - minPct).coerceAtLeast(1)

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val padding = 30f

        val chartWidth = width - padding * 2
        val chartHeight = height - padding * 2

        // Draw grids
        val gridLines = 4
        for (i in 0..gridLines) {
            val y = padding + chartHeight * i / gridLines
            val label = maxPct - (pctRange * i / gridLines)
            drawLine(
                color = Color.Gray.copy(alpha = 0.1f),
                start = Offset(padding, y),
                end = Offset(width - padding, y),
                strokeWidth = 1f
            )
        }

        // Generate coordinates
        val points = samples.mapIndexed { index, sample ->
            val x = padding + (chartWidth * index / (samples.size - 1).coerceAtLeast(1))
            val y = padding + chartHeight - (chartHeight * (sample.percent - minPct) / pctRange)
            Offset(x, y)
        }

        if (points.size > 1) {
            val strokePath = Path().apply {
                val first = points.first()
                moveTo(first.x, first.y)
                for (i in 1 until points.size) {
                    val prev = points[i - 1]
                    val current = points[i]
                    // Cubic bezier for smoothing
                    val controlX = (prev.x + current.x) / 2
                    cubicTo(controlX, prev.y, controlX, current.y, current.x, current.y)
                }
            }

            // Fill under the line
            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(points.last().x, padding + chartHeight)
                lineTo(points.first().x, padding + chartHeight)
                close()
            }

            // Draw shaded area
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(NeonBlue.copy(alpha = 0.3f), Color.Transparent),
                    startY = padding,
                    endY = padding + chartHeight
                )
            )

            // Draw line
            drawPath(
                path = strokePath,
                color = NeonBlue,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Draw points
            points.forEachIndexed { index, offset ->
                if (index == 0 || index == points.size - 1 || index % (points.size / 5).coerceAtLeast(1) == 0) {
                    drawCircle(
                        color = NeonBlue,
                        radius = 4.dp.toPx(),
                        center = offset
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.dp.toPx(),
                        center = offset
                    )
                }
            }
        }
    }
}

@Composable
fun StatsBarChart(data: Map<String, Double>, title: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))

            if (data.isEmpty()) {
                Box(modifier = Modifier.height(150.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No comparative stats logged yet.", color = Color.Gray, fontSize = 12.sp)
                }
                return@Column
            }

            val maxVal = data.values.maxOrNull()?.coerceAtLeast(1.0) ?: 1.0

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.Bottom
            ) {
                data.forEach { (label, value) ->
                    val ratio = (value / maxVal).toFloat().coerceIn(0.05f, 1.0f)
                    val animatedRatio = remember { Animatable(0f) }
                    LaunchedEffect(value) {
                        animatedRatio.animateTo(ratio, animationSpec = tween(800))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxHeight(),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            String.format("%.2f", value),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = NeonBlue
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .fillMaxHeight(animatedRatio.value - 0.15f)
                                .background(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(NeonBlue, NeonBlue.copy(alpha = 0.4f))
                                    ),
                                    shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
                                )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.LightGray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TimeOfDayPieChart(data: Map<String, Int>, modifier: Modifier = Modifier) {
    val total = data.values.sum().coerceAtLeast(1)
    val sliceColors = listOf(NeonGreen, NeonBlue, NeonOrange, NeonRed)
    val categories = listOf("Morning", "Afternoon", "Evening", "Night")

    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardBackground),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Charging Habit Distribution", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))

            if (data.isEmpty() || total == 0) {
                Box(modifier = Modifier.height(120.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No habits logged yet.", color = Color.Gray, fontSize = 12.sp)
                }
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                Canvas(modifier = Modifier.size(100.dp)) {
                    var currentStartAngle = -90f
                    categories.forEachIndexed { index, cat ->
                        val count = data[cat] ?: 0
                        if (count > 0) {
                            val sweepAngle = (count.toFloat() / total) * 360f
                            drawArc(
                                color = sliceColors[index % sliceColors.size],
                                startAngle = currentStartAngle,
                                sweepAngle = sweepAngle,
                                useCenter = true
                            )
                            currentStartAngle += sweepAngle
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    categories.forEachIndexed { index, cat ->
                        val count = data[cat] ?: 0
                        val pct = (count.toFloat() / total * 100).roundToInt()
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(sliceColors[index % sliceColors.size], shape = CircleShape)
                            )
                            Text(
                                text = "$cat: $pct% ($count)",
                                fontSize = 11.sp,
                                color = Color.LightGray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}
