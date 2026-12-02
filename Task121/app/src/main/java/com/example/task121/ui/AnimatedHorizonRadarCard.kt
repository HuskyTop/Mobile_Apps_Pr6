package com.example.task121.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.task121.data.model.AnimatedSensorDashboardState
import com.example.task121.data.model.FocusedSensorChannel
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Multi-API Animated Canvas instrument combining Compass, Tilt Bubble Level, and Circular Arc Gauge
@Composable
fun AnimatedHorizonRadarCard(
    state: AnimatedSensorDashboardState,
    onManualDrag: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = state.settings.theme
    val animSpec = spring<Float>(
        dampingRatio = state.settings.animationMode.dampingRatio,
        stiffness = state.settings.animationMode.stiffness
    )

    // API 1: animateFloatAsState with configurable spring physics for vector coordinates & angles
    val animBubbleX by animateFloatAsState(state.bubbleNormX, animSpec, label = "bubbleX")
    val animBubbleY by animateFloatAsState(state.bubbleNormY, animSpec, label = "bubbleY")
    val animGyroX by animateFloatAsState(state.gyroNormX, animSpec, label = "gyroX")
    val animGyroY by animateFloatAsState(state.gyroNormY, animSpec, label = "gyroY")
    val animTiltDeg by animateFloatAsState(state.tiltAngleDeg, animSpec, label = "tiltDeg")
    val animHeading by animateFloatAsState(
        targetValue = state.headingDeg,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "heading"
    )

    // API 2: animateColorAsState smoothly shifting color from calm -> warning -> critical with tilt angle
    val targetIntensityColor = when {
        state.tiltAngleDeg >= 35f -> theme.criticalColor
        state.tiltAngleDeg >= 16f -> theme.warningColor
        else -> theme.calmColor
    }
    val animIntensityColor by animateColorAsState(
        targetValue = targetIntensityColor,
        animationSpec = tween(durationMillis = 280),
        label = "intensityColor"
    )

    // API 3: animateDpAsState scaling bubble halo radius proportionally to acceleration & tilt intensity
    val targetHaloDp = (14f + state.tiltIntensityRatio * 14f).dp
    val animHaloDp by animateDpAsState(
        targetValue = targetHaloDp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 320f),
        label = "haloDp"
    )

    // API 4: rememberInfiniteTransition creating a continuous radar pulse ring
    val infiniteTransition = rememberInfiniteTransition(label = "radarPulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.82f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseFraction"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.32f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    val latestDrag by rememberUpdatedState(onManualDrag)
    val focus = state.focusedChannel

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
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
                        text = "Анімований компас та рівень нахилу",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Потягніть індикатор пальцем або нахиляйте пристрій",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = animIntensityColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.0f° %s", state.headingDeg, state.cardinalLabel),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = animIntensityColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.06f)
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val maxR = minOf(cx, cy).coerceAtLeast(1f)
                                val nx = ((change.position.x - cx) / maxR).coerceIn(-1f, 1f)
                                val ny = ((change.position.y - cy) / maxR).coerceIn(-1f, 1f)
                                latestDrag(nx, ny)
                            }
                        }
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = minOf(size.width, size.height) / 2f - 10.dp.toPx()
                    val innerDialRadius = outerRadius * 0.80f

                    // 1. Infinite pulsing radar wave synchronized with intensity color
                    drawCircle(
                        color = animIntensityColor.copy(alpha = pulseAlpha),
                        radius = innerDialRadius * pulseFraction,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // 2. Outer Circular Tilt Arc Gauge with animated color & sweep angle
                    val arcStroke = 10.dp.toPx()
                    drawArc(
                        color = animIntensityColor.copy(alpha = 0.15f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                        size = Size(outerRadius * 2f, outerRadius * 2f),
                        style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                    )
                    val sweep = (animTiltDeg / 90f).coerceIn(0f, 1f) * 270f
                    drawArc(
                        color = animIntensityColor,
                        startAngle = 135f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                        size = Size(outerRadius * 2f, outerRadius * 2f),
                        style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                    )

                    // 3. Target concentric rings & crosshairs
                    listOf(0.28f, 0.55f, 0.80f).forEach { r ->
                        drawCircle(
                            color = Color.Gray.copy(alpha = 0.24f),
                            radius = outerRadius * r,
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.25f),
                        start = Offset(center.x - innerDialRadius, center.y),
                        end = Offset(center.x + innerDialRadius, center.y),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = Color.Gray.copy(alpha = 0.25f),
                        start = Offset(center.x, center.y - innerDialRadius),
                        end = Offset(center.x, center.y + innerDialRadius),
                        strokeWidth = 1.dp.toPx()
                    )

                    // 4. Rotating Compass Dial (N, E, S, W)
                    if (state.settings.showCompassRing) {
                        rotate(degrees = -animHeading, pivot = center) {
                            for (deg in 0 until 360 step 15) {
                                val rad = Math.toRadians(deg.toDouble() - 90.0)
                                val major = deg % 90 == 0
                                val tickLen = if (major) 10.dp.toPx() else 5.dp.toPx()
                                val p1 = Offset(
                                    x = center.x + ((innerDialRadius - tickLen) * cos(rad)).toFloat(),
                                    y = center.y + ((innerDialRadius - tickLen) * sin(rad)).toFloat()
                                )
                                val p2 = Offset(
                                    x = center.x + (innerDialRadius * cos(rad)).toFloat(),
                                    y = center.y + (innerDialRadius * sin(rad)).toFloat()
                                )
                                drawLine(
                                    color = if (deg == 0) theme.criticalColor else Color.Gray.copy(alpha = 0.55f),
                                    start = p1,
                                    end = p2,
                                    strokeWidth = if (major) 2.2.dp.toPx() else 1.1.dp.toPx()
                                )
                            }

                            val cardinals = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
                            val labelRadius = innerDialRadius - 20.dp.toPx()
                            cardinals.forEach { (deg, letter) ->
                                val rad = Math.toRadians(deg.toDouble() - 90.0)
                                val tx = center.x + (labelRadius * cos(rad)).toFloat()
                                val ty = center.y + (labelRadius * sin(rad)).toFloat() + 4.dp.toPx()
                                val paint = android.graphics.Paint().apply {
                                    color = if (deg == 0) {
                                        android.graphics.Color.rgb(211, 47, 47)
                                    } else {
                                        android.graphics.Color.DKGRAY
                                    }
                                    textSize = 11.dp.toPx()
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    isFakeBoldText = true
                                    isAntiAlias = true
                                }
                                drawContext.canvas.nativeCanvas.drawText(letter, tx, ty, paint)
                            }
                        }
                    }

                    // 5. Gyroscope Vector Arrow (synchronized emphasis when focused)
                    if (state.settings.showGyroscopeVector) {
                        val gyroAlpha = if (focus == FocusedSensorChannel.ACCELEROMETER) 0.32f else 1f
                        val gyroWidth = if (focus == FocusedSensorChannel.GYROSCOPE) 4.2.dp.toPx() else 2.8.dp.toPx()
                        val gyroEnd = Offset(
                            x = center.x + animGyroX * innerDialRadius * 0.88f,
                            y = center.y + animGyroY * innerDialRadius * 0.88f
                        )
                        drawVectorArrow(
                            start = center,
                            end = gyroEnd,
                            color = theme.secondaryColor.copy(alpha = gyroAlpha),
                            strokeWidth = gyroWidth
                        )
                    }

                    // 6. Accelerometer Vector & Dynamic Scaled Bubble Element
                    if (state.settings.showAccelerometerVector) {
                        val accelAlpha = if (focus == FocusedSensorChannel.GYROSCOPE) 0.35f else 1f
                        val accelWidth = if (focus == FocusedSensorChannel.ACCELEROMETER) 4.5.dp.toPx() else 3.2.dp.toPx()
                        val bubblePos = Offset(
                            x = center.x + animBubbleX * innerDialRadius * 0.88f,
                            y = center.y + animBubbleY * innerDialRadius * 0.88f
                        )

                        drawVectorArrow(
                            start = center,
                            end = bubblePos,
                            color = animIntensityColor.copy(alpha = accelAlpha),
                            strokeWidth = accelWidth
                        )

                        drawCircle(
                            color = animIntensityColor.copy(alpha = 0.24f * accelAlpha),
                            radius = animHaloDp.toPx(),
                            center = bubblePos
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = accelAlpha),
                            radius = 10.dp.toPx(),
                            center = bubblePos
                        )
                        drawCircle(
                            color = animIntensityColor.copy(alpha = accelAlpha),
                            radius = 7.5.dp.toPx(),
                            center = bubblePos
                        )
                    }

                    drawCircle(
                        color = Color.DarkGray,
                        radius = 3.5.dp.toPx(),
                        center = center
                    )
                }
            }

            // Synchronized numeric metrics row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = String.format(Locale.US, "Крен: %.1f°", state.rollDeg),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = String.format(Locale.US, "Тангаж: %.1f°", state.pitchDeg),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = String.format(Locale.US, "Заг. нахил: %.1f°", state.tiltAngleDeg),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = animIntensityColor
                )
            }
        }
    }
}

private fun DrawScope.drawVectorArrow(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    if (hypot(dx.toDouble(), dy.toDouble()).toFloat() < 6.dp.toPx()) return

    drawLine(
        color = color,
        start = start,
        end = end,
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round
    )

    val angle = atan2(dy.toDouble(), dx.toDouble())
    val headLen = 10.dp.toPx()
    val spread = Math.toRadians(28.0)

    val p1 = Offset(
        x = end.x - (headLen * cos(angle - spread)).toFloat(),
        y = end.y - (headLen * sin(angle - spread)).toFloat()
    )
    val p2 = Offset(
        x = end.x - (headLen * cos(angle + spread)).toFloat(),
        y = end.y - (headLen * sin(angle + spread)).toFloat()
    )

    val headPath = Path().apply {
        moveTo(end.x, end.y)
        lineTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        close()
    }
    drawPath(path = headPath, color = color)
}