package com.example.task126.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.task126.data.model.AppThemeMode
import com.example.task126.data.model.DeviceResourceSnapshot
import com.example.task126.data.model.ResourceColorScale
import com.example.task126.data.model.SamplingIntervalOption
import com.example.task126.viewmodel.ResourceMonitorUiState
import java.util.Locale
import kotlin.math.roundToInt

// Header with title and persistent Light / Dark / System theme switcher
@Composable
fun ResourceMonitorHeader(
    state: ResourceMonitorUiState,
    onThemeSelect: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Монітор ресурсів пристрою",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "CPU, RAM, Батарея, Сховище та Мережа у реальному часі",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Тема:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            AppThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.themeMode == mode,
                    onClick = { onThemeSelect(mode) },
                    label = { Text(mode.title) }
                )
            }
        }
    }
}

// Interactive monitoring controls: sampling rate, pause/resume, manual refresh, and stress-load simulation
@Composable
fun MonitoringControlsCard(
    state: ResourceMonitorUiState,
    onIntervalSelect: (SamplingIntervalOption) -> Unit,
    onToggleActive: () -> Unit,
    onManualRefresh: () -> Unit,
    onToggleStressLoad: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = "Керування опитуванням датчиків",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (state.isMonitoringActive) {
                        ResourceColorScale.OptimalGreen.copy(alpha = 0.16f)
                    } else {
                        ResourceColorScale.ModerateAmber.copy(alpha = 0.16f)
                    }
                ) {
                    Text(
                        text = if (state.isMonitoringActive) "АКТИВНО" else "ПАУЗА",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isMonitoringActive) {
                            ResourceColorScale.OptimalGreen
                        } else {
                            ResourceColorScale.ModerateAmber
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Частота:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                SamplingIntervalOption.entries.forEach { option ->
                    FilterChip(
                        selected = state.samplingInterval == option,
                        onClick = { onIntervalSelect(option) },
                        label = { Text(option.title) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onToggleActive,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (state.isMonitoringActive) "Пауза" else "Відновити",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                OutlinedButton(
                    onClick = onManualRefresh,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Оновити зараз", style = MaterialTheme.typography.labelSmall)
                }
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Стрес-тест навантаження CPU / Мережі",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Імітація пікового навантаження для перевірки шкал",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = state.isStressLoadEnabled,
                    onCheckedChange = { onToggleStressLoad() }
                )
            }
        }
    }
}

// Detailed animated subsystem card for Battery, Internal Storage, and Network Throughput
@Composable
fun SubsystemsTelemetryCard(
    snapshot: DeviceResourceSnapshot,
    modifier: Modifier = Modifier
) {
    val batteryColor = ResourceColorScale.colorForBatteryPercent(
        percent = snapshot.batteryPercent,
        isCharging = snapshot.isCharging
    )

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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Батарея, сховище та мережева активність",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // 1. Battery status bar
            AnimatedResourceProgressRow(
                title = "Батарея (${snapshot.batteryStatusText})",
                rightBadge = "${snapshot.batteryPercent.roundToInt()}%",
                subtitle = String.format(
                    Locale.US,
                    "Температура: %.1f °C  •  Напруга: %d мВ",
                    snapshot.batteryTempCelsius,
                    snapshot.batteryVoltageMv
                ),
                percent = snapshot.batteryPercent,
                targetColor = batteryColor
            )

            // 2. Internal Storage bar
            AnimatedResourceProgressRow(
                title = "Внутрішнє сховище (/data)",
                rightBadge = String.format(
                    Locale.US,
                    "%.1f / %.1f ГБ",
                    snapshot.storageUsedGb,
                    snapshot.storageTotalGb
                ),
                subtitle = "Зайнято ${snapshot.storageUsagePercent.roundToInt()}% простору накопичувача",
                percent = snapshot.storageUsagePercent,
                targetColor = ResourceColorScale.StoragePurple
            )

            // 3. Network Rx / Tx throughput bar
            AnimatedResourceProgressRow(
                title = "Мережевий трафік (Rx / Tx)",
                rightBadge = String.format(Locale.US, "%.1f КБ/с", snapshot.totalNetworkKbps),
                subtitle = String.format(
                    Locale.US,
                    "Завантаження (Rx): %.1f КБ/с  •  Віддача (Tx): %.1f КБ/с",
                    snapshot.networkRxKbps,
                    snapshot.networkTxKbps
                ),
                percent = snapshot.networkActivityPercent,
                targetColor = ResourceColorScale.NetworkBlue
            )
        }
    }
}

@Composable
private fun AnimatedResourceProgressRow(
    title: String,
    rightBadge: String,
    subtitle: String,
    percent: Float,
    targetColor: Color
) {
    val animatedFraction by animateFloatAsState(
        targetValue = (percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500),
        label = "bar_fraction"
    )
    val animatedBarColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 450),
        label = "bar_color"
    )

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = animatedBarColor.copy(alpha = 0.16f)
            ) {
                Text(
                    text = rightBadge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = animatedBarColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(animatedBarColor.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(animatedBarColor)
            )
        }

        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}