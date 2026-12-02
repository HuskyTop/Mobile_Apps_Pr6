package com.example.task126.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.task126.data.model.ResourceColorScale
import com.example.task126.data.model.ResourceHistoryPoint
import java.util.Locale
import kotlin.math.roundToInt

// Custom animated radial arc gauge changing sweep angle and color dynamically with resource load
@Composable
fun AnimatedResourceArcGauge(
    title: String,
    percent: Float,
    primaryValueText: String,
    secondaryValueText: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val clampedPercent = percent.coerceIn(0f, 100f)

    val animatedSweep by animateFloatAsState(
        targetValue = (clampedPercent / 100f) * 240f,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "gauge_sweep"
    )
    val animatedColor by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 450),
        label = "gauge_color"
    )

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(106.dp)) {
                    val strokePx = 11.dp.toPx()
                    val diameter = size.minDimension - strokePx
                    val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                    val arcSize = Size(diameter, diameter)

                    // Background track arc (240 degrees)
                    drawArc(
                        color = animatedColor.copy(alpha = 0.18f),
                        startAngle = 150f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )

                    // Animated active value arc
                    drawArc(
                        color = animatedColor,
                        startAngle = 150f,
                        sweepAngle = animatedSweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${clampedPercent.roundToInt()}%",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = animatedColor
                    )
                    Text(
                        text = ResourceColorScale.statusLabelForLoad(clampedPercent),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = primaryValueText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = secondaryValueText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Interactive multi-series live line chart visualizing CPU, RAM, and Network history
@Composable
fun LiveResourceHistoryChart(
    history: List<ResourceHistoryPoint>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestCount by rememberUpdatedState(history.size)
    val latestOnSelect by rememberUpdatedState(onSelectIndex)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Динаміка навантаження у реальному часі",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Торкніться графіка для інспекції моменту часу",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(onClick = onClearHistory) {
                    Text("Очистити", style = MaterialTheme.typography.labelSmall)
                }
            }

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ChartLegendItem(color = ResourceColorScale.CriticalRed, label = "CPU %")
                ChartLegendItem(color = ResourceColorScale.OptimalGreen, label = "RAM %")
                ChartLegendItem(color = ResourceColorScale.NetworkBlue, label = "Мережа %")
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
            ) {
                if (history.size < 2) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "Збір точок телеметрії...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val activeIdx = selectedIndex?.takeIf { it in history.indices } ?: history.lastIndex

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { tap ->
                                    val count = latestCount
                                    if (count > 1) {
                                        val stepX = size.width.toFloat() / (count - 1)
                                        val idx = ((tap.x + stepX / 2f) / stepX)
                                            .toInt()
                                            .coerceIn(0, count - 1)
                                        latestOnSelect(idx)
                                    }
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val gridColor = Color.Gray.copy(alpha = 0.22f)

                        // Horizontal 0%, 50%, 100% reference lines
                        for (i in 0..2) {
                            val y = h * (i / 2f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val stepX = w / (history.size - 1).coerceAtLeast(1)

                        // CPU filled area + curve
                        val cpuPath = Path()
                        val cpuFill = Path()
                        history.forEachIndexed { idx, pt ->
                            val x = idx * stepX
                            val y = h * (1f - (pt.cpuPercent.coerceIn(0f, 100f) / 100f))
                            if (idx == 0) {
                                cpuPath.moveTo(x, y)
                                cpuFill.moveTo(x, h)
                                cpuFill.lineTo(x, y)
                            } else {
                                cpuPath.lineTo(x, y)
                                cpuFill.lineTo(x, y)
                            }
                        }
                        cpuFill.lineTo((history.size - 1) * stepX, h)
                        cpuFill.close()

                        drawPath(
                            path = cpuFill,
                            brush = Brush.verticalGradient(
                                listOf(
                                    ResourceColorScale.CriticalRed.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        drawPath(
                            path = cpuPath,
                            color = ResourceColorScale.CriticalRed,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // RAM curve
                        val ramPath = Path()
                        history.forEachIndexed { idx, pt ->
                            val x = idx * stepX
                            val y = h * (1f - (pt.ramPercent.coerceIn(0f, 100f) / 100f))
                            if (idx == 0) ramPath.moveTo(x, y) else ramPath.lineTo(x, y)
                        }
                        drawPath(
                            path = ramPath,
                            color = ResourceColorScale.OptimalGreen,
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Network curve
                        val netPath = Path()
                        history.forEachIndexed { idx, pt ->
                            val x = idx * stepX
                            val y = h * (1f - (pt.networkPercent.coerceIn(0f, 100f) / 100f))
                            if (idx == 0) netPath.moveTo(x, y) else netPath.lineTo(x, y)
                        }
                        drawPath(
                            path = netPath,
                            color = ResourceColorScale.NetworkBlue,
                            style = Stroke(
                                width = 2.0.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Selected cursor line & highlight dots
                        val cursorX = activeIdx * stepX
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.55f),
                            start = Offset(cursorX, 0f),
                            end = Offset(cursorX, h),
                            strokeWidth = 1.4.dp.toPx()
                        )

                        val sel = history[activeIdx]
                        val cpuY = h * (1f - (sel.cpuPercent.coerceIn(0f, 100f) / 100f))
                        val ramY = h * (1f - (sel.ramPercent.coerceIn(0f, 100f) / 100f))
                        drawCircle(
                            color = ResourceColorScale.CriticalRed,
                            radius = 4.5.dp.toPx(),
                            center = Offset(cursorX, cpuY)
                        )
                        drawCircle(
                            color = ResourceColorScale.OptimalGreen,
                            radius = 4.5.dp.toPx(),
                            center = Offset(cursorX, ramY)
                        )
                    }
                }
            }

            // Tooltip showing exact telemetry values for selected timestamp
            if (history.isNotEmpty()) {
                val activeIdx = selectedIndex?.takeIf { it in history.indices } ?: history.lastIndex
                val point = history[activeIdx]
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = String.format(
                            Locale.US,
                            "Час: %s  •  CPU: %.1f%%  •  RAM: %.1f%%  •  Мережа: %.1f КБ/с",
                            point.timeLabel,
                            point.cpuPercent,
                            point.ramPercent,
                            point.networkKbps
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}