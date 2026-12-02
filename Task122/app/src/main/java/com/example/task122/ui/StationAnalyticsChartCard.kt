package com.example.task122.ui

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.task122.data.model.StationAnalyticsSummary
import com.example.task122.data.model.StationEnergyRecord
import java.util.Locale
import kotlin.math.roundToInt

// Interactive analytics card visualizing filtered CSV/JSON station records via Line+Bar & Category charts
@Composable
fun StationAnalyticsChartCard(
    records: List<StationEnergyRecord>,
    analytics: StationAnalyticsSummary,
    selectedIndex: Int?,
    periodTitle: String,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Plot chronological slice of filtered records (up to 12 points for crisp bar spacing)
    val plottedRecords = records.sortedBy { it.dateTimeSortKey }.takeLast(12)
    val latestCount by rememberUpdatedState(plottedRecords.size)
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Аналітика за період: $periodTitle",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Графік енергії (стовпчики) та потужності (лінія) зі сховища",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // KPI summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KpiMiniBox(
                    label = "Енергія",
                    value = String.format(Locale.US, "%.1f кВт·год", analytics.totalEnergyKwh),
                    modifier = Modifier.weight(1f)
                )
                KpiMiniBox(
                    label = "Сер. потужн.",
                    value = String.format(Locale.US, "%.1f кВт", analytics.averagePowerKw),
                    modifier = Modifier.weight(1f)
                )
                KpiMiniBox(
                    label = "Пік потужн.",
                    value = String.format(Locale.US, "%.1f кВт", analytics.peakPowerKw),
                    modifier = Modifier.weight(1f)
                )
            }

            if (plottedRecords.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "За обраний період або тип станції записів у файлі не знайдено.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                // Combined Bar (Energy kWh) + Line (Power kW) Canvas Chart
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .pointerInput(Unit) {
                                detectTapGestures { tap ->
                                    val count = latestCount
                                    if (count > 0) {
                                        val slotW = size.width.toFloat() / count
                                        val idx = (tap.x / slotW).toInt().coerceIn(0, count - 1)
                                        latestOnSelect(idx)
                                    }
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val topPad = 16.dp.toPx()
                        val bottomPad = 24.dp.toPx()
                        val chartH = (h - topPad - bottomPad).coerceAtLeast(10f)

                        // Horizontal reference gridlines
                        val gridColor = Color.Gray.copy(alpha = 0.2f)
                        for (i in 0..3) {
                            val y = topPad + chartH * (1f - i / 3f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(w, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val maxEnergy = (plottedRecords.maxOf { it.energyKwh } * 1.18).toFloat().coerceAtLeast(10f)
                        val maxPower = (plottedRecords.maxOf { it.powerKw } * 1.18).toFloat().coerceAtLeast(10f)

                        val count = plottedRecords.size
                        val slotW = w / count
                        val barW = (slotW * 0.54f).coerceIn(10.dp.toPx(), 42.dp.toPx())

                        val labelPaint = android.graphics.Paint().apply {
                            color = android.graphics.Color.DKGRAY
                            textSize = 9.dp.toPx()
                            textAlign = android.graphics.Paint.Align.CENTER
                            isAntiAlias = true
                        }

                        val effectiveSelectedIdx = selectedIndex?.takeIf { it in plottedRecords.indices }
                            ?: plottedRecords.indices.maxByOrNull { plottedRecords[it].energyKwh }

                        // Draw Energy Bars colored by StationType
                        plottedRecords.forEachIndexed { idx, rec ->
                            val cx = slotW * idx + slotW / 2f
                            val normE = (rec.energyKwh.toFloat() / maxEnergy).coerceIn(0f, 1f)
                            val barH = chartH * normE
                            val barTop = topPad + (chartH - barH)
                            val isSelected = idx == effectiveSelectedIdx

                            drawRoundRect(
                                color = if (isSelected) rec.stationType.color else rec.stationType.color.copy(alpha = 0.65f),
                                topLeft = Offset(cx - barW / 2f, barTop),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )

                            val shortDate = rec.dateIso.takeLast(5)
                            drawContext.canvas.nativeCanvas.drawText(
                                shortDate,
                                cx,
                                h - 6.dp.toPx(),
                                labelPaint
                            )
                        }

                        // Draw Power Trend Line overlay
                        val linePath = Path()
                        plottedRecords.forEachIndexed { idx, rec ->
                            val cx = slotW * idx + slotW / 2f
                            val normP = (rec.powerKw.toFloat() / maxPower).coerceIn(0f, 1f)
                            val y = topPad + (chartH - chartH * normP)
                            if (idx == 0) linePath.moveTo(cx, y) else linePath.lineTo(cx, y)
                        }
                        drawPath(
                            path = linePath,
                            color = Color(0xFFD32F2F),
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // Average power dashed line
                        val avgRatio = (analytics.averagePowerKw.toFloat() / maxPower).coerceIn(0f, 1f)
                        val avgY = topPad + chartH * (1f - avgRatio)
                        drawLine(
                            color = Color(0xFF2E7D32),
                            start = Offset(0f, avgY),
                            end = Offset(w, avgY),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )

                        plottedRecords.forEachIndexed { idx, rec ->
                            val cx = slotW * idx + slotW / 2f
                            val normP = (rec.powerKw.toFloat() / maxPower).coerceIn(0f, 1f)
                            val y = topPad + (chartH - chartH * normP)
                            val isSelected = idx == effectiveSelectedIdx
                            drawCircle(
                                color = Color.White,
                                radius = if (isSelected) 5.5.dp.toPx() else 3.8.dp.toPx(),
                                center = Offset(cx, y)
                            )
                            drawCircle(
                                color = Color(0xFFD32F2F),
                                radius = if (isSelected) 3.8.dp.toPx() else 2.5.dp.toPx(),
                                center = Offset(cx, y)
                            )
                        }
                    }
                }

                // Tooltip for tapped bar/point
                val activeIdx = selectedIndex?.takeIf { it in plottedRecords.indices }
                    ?: plottedRecords.indices.maxByOrNull { plottedRecords[it].energyKwh }
                if (activeIdx != null) {
                    val rec = plottedRecords[activeIdx]
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${rec.stationName} (${rec.stationType.title}) • ${rec.dateIso} ${rec.timeLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "Енергія: %.1f кВт·год  |  Потужність: %.1f кВт  |  Статус: %s",
                                    rec.energyKwh,
                                    rec.powerKw,
                                    rec.status.title
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Category breakdown horizontal comparison bars
                Text(
                    text = "Розподіл енергоспоживання за типом станцій:",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    analytics.categoryTotals.forEach { cat ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(cat.stationType.color, CircleShape)
                            )
                            Text(
                                text = cat.stationType.shortTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(0.22f)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(0.48f)
                                    .height(10.dp)
                                    .background(
                                        cat.stationType.color.copy(alpha = 0.16f),
                                        RoundedCornerShape(5.dp)
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((cat.sharePercent / 100f).coerceIn(0f, 1f))
                                        .height(10.dp)
                                        .background(cat.stationType.color, RoundedCornerShape(5.dp))
                                )
                            }
                            Text(
                                text = "${cat.totalEnergyKwh.roundToInt()} кВт·год (${cat.sharePercent}%)",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(0.30f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KpiMiniBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}