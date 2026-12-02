package com.example.task121.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.task121.data.model.AnimatedSensorDashboardState
import com.example.task121.data.model.AnimationResponseMode
import com.example.task121.data.model.DashboardColorTheme
import com.example.task121.data.model.FocusedSensorChannel
import java.util.Locale

// Header with calibration actions
@Composable
fun AnimatedDashboardHeader(
    state: AnimatedSensorDashboardState,
    onCalibrateZero: () -> Unit,
    onResetCalibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Реактивний дашборд сенсорів",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Синхронізовані анімації, StateFlow та кастомні шкали",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onCalibrateZero,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Нуль", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onResetCalibration,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Скид", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// Synchronized circular gauges for Accelerometer & Gyroscope with interactive focus & color transitions
@Composable
fun SynchronizedSensorGaugesRow(
    state: AnimatedSensorDashboardState,
    onSelectFocus: (FocusedSensorChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = state.settings.theme
    val raw = state.sample

    val accelProgress = (state.accelMagnitude / 20f).coerceIn(0f, 1f)
    val gyroProgress = (state.gyroMagnitude / 6f).coerceIn(0f, 1f)

    val accelColor by animateColorAsState(
        targetValue = if (state.accelMagnitude > 14.5f) theme.criticalColor else theme.primaryColor,
        animationSpec = tween(250),
        label = "accelCardColor"
    )
    val gyroColor by animateColorAsState(
        targetValue = if (state.gyroMagnitude > 2.8f) theme.warningColor else theme.secondaryColor,
        animationSpec = tween(250),
        label = "gyroCardColor"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AnimatedCircularGaugeCard(
            title = "Акселерометр",
            valueText = String.format(Locale.US, "%.2f м/с²", state.accelMagnitude),
            axesText = String.format(Locale.US, "X:%.1f Y:%.1f Z:%.1f", raw.accelX, raw.accelY, raw.accelZ),
            progress = accelProgress,
            accentColor = accelColor,
            isFocused = state.focusedChannel == FocusedSensorChannel.ACCELEROMETER,
            onClick = { onSelectFocus(FocusedSensorChannel.ACCELEROMETER) },
            modifier = Modifier.weight(1f)
        )

        AnimatedCircularGaugeCard(
            title = "Гіроскоп",
            valueText = String.format(Locale.US, "%.2f рад/с", state.gyroMagnitude),
            axesText = String.format(Locale.US, "X:%.1f Y:%.1f Z:%.1f", raw.gyroX, raw.gyroY, raw.gyroZ),
            progress = gyroProgress,
            accentColor = gyroColor,
            isFocused = state.focusedChannel == FocusedSensorChannel.GYROSCOPE,
            onClick = { onSelectFocus(FocusedSensorChannel.GYROSCOPE) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun AnimatedCircularGaugeCard(
    title: String,
    valueText: String,
    axesText: String,
    progress: Float,
    accentColor: Color,
    isFocused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "gaugeProgress"
    )
    val animBorderDp by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 0.dp,
        animationSpec = tween(200),
        label = "borderDp"
    )
    val animDialDp by animateDpAsState(
        targetValue = if (isFocused) 72.dp else 64.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 350f),
        label = "dialDp"
    )

    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        border = if (isFocused) BorderStroke(animBorderDp, accentColor) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) {
                accentColor.copy(alpha = 0.14f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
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
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )

            Box(
                modifier = Modifier.size(animDialDp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(animDialDp)) {
                    val stroke = 7.dp.toPx()
                    val diameter = size.minDimension - stroke
                    val topLeft = Offset(stroke / 2f, stroke / 2f)

                    drawArc(
                        color = accentColor.copy(alpha = 0.18f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = 135f,
                        sweepAngle = 270f * animProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }

                Text(
                    text = "${(animProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
            }

            Text(
                text = valueText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = axesText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Synchronized dual-sensor real-time waveform graph reacting to scale, theme, and focus
@Composable
fun DualVectorGraphCard(
    state: AnimatedSensorDashboardState,
    modifier: Modifier = Modifier
) {
    val theme = state.settings.theme
    val focus = state.focusedChannel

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
                Text(
                    text = "Графік векторів у реальному часі",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Фокус: ${focus.title}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = theme.primaryColor
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(94.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    val w = size.width
                    val h = size.height

                    drawLine(
                        color = Color.Gray.copy(alpha = 0.22f),
                        start = Offset(0f, h / 2f),
                        end = Offset(w, h / 2f),
                        strokeWidth = 1.dp.toPx()
                    )

                    val scale = state.settings.scaleMultiplier
                    val stepX = w / 35f

                    if (state.settings.showAccelerometerVector && state.accelHistory.size >= 2) {
                        val alpha = if (focus == FocusedSensorChannel.GYROSCOPE) 0.30f else 1f
                        val width = if (focus == FocusedSensorChannel.ACCELEROMETER) 3.2.dp.toPx() else 2.2.dp.toPx()
                        val path = Path()
                        state.accelHistory.forEachIndexed { idx, value ->
                            val norm = ((value / 22f) * (scale * 0.85f)).coerceIn(0f, 1f)
                            val x = idx * stepX
                            val y = h * (1f - norm)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = theme.primaryColor.copy(alpha = alpha),
                            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    if (state.settings.showGyroscopeVector && state.gyroHistory.size >= 2) {
                        val alpha = if (focus == FocusedSensorChannel.ACCELEROMETER) 0.30f else 1f
                        val width = if (focus == FocusedSensorChannel.GYROSCOPE) 3.2.dp.toPx() else 2.2.dp.toPx()
                        val path = Path()
                        state.gyroHistory.forEachIndexed { idx, value ->
                            val norm = ((value / 6f) * (scale * 0.85f)).coerceIn(0f, 1f)
                            val x = idx * stepX
                            val y = h * (1f - norm)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        drawPath(
                            path = path,
                            color = theme.secondaryColor.copy(alpha = alpha),
                            style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }
    }
}

// Interactive customization panel for colors, vector scale, animation physics, and simulation
@Composable
fun AnimatedCustomizationCard(
    state: AnimatedSensorDashboardState,
    onThemeSelect: (DashboardColorTheme) -> Unit,
    onScaleChange: (Float) -> Unit,
    onAnimationModeSelect: (AnimationResponseMode) -> Unit,
    onToggleAccel: () -> Unit,
    onToggleGyro: () -> Unit,
    onToggleCompass: () -> Unit,
    onToggleSimulation: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = state.settings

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
            Text(
                text = "Налаштування відображення та анімації",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Колірна схема:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DashboardColorTheme.entries.forEach { item ->
                    FilterChip(
                        selected = settings.theme == item,
                        onClick = { onThemeSelect(item) },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .background(item.primaryColor, CircleShape)
                                )
                                Text(item.title)
                            }
                        }
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Масштаб векторів:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", settings.scaleMultiplier),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = settings.theme.primaryColor
                    )
                }
                Slider(
                    value = settings.scaleMultiplier,
                    onValueChange = onScaleChange,
                    valueRange = 0.5f..2.5f
                )
            }

            Text(
                text = "Фізика пружинної анімації:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimationResponseMode.entries.forEach { mode ->
                    FilterChip(
                        selected = settings.animationMode == mode,
                        onClick = { onAnimationModeSelect(mode) },
                        label = { Text(mode.title) }
                    )
                }
            }

            Text(
                text = "Відображувані сенсори:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = settings.showAccelerometerVector,
                    onClick = onToggleAccel,
                    label = { Text("Акселерометр") }
                )
                FilterChip(
                    selected = settings.showGyroscopeVector,
                    onClick = onToggleGyro,
                    label = { Text("Гіроскоп") }
                )
                FilterChip(
                    selected = settings.showCompassRing,
                    onClick = onToggleCompass,
                    label = { Text("Компас") }
                )
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Автоматичний генератор руху",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Імітує нахил та обертання для перевірки на емуляторі",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.isSimulationActive,
                    onCheckedChange = onToggleSimulation
                )
            }
        }
    }
}