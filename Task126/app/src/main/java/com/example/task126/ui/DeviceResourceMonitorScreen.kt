package com.example.task126.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.task126.data.model.AppThemeMode
import com.example.task126.data.model.ResourceColorScale
import com.example.task126.data.model.SamplingIntervalOption
import com.example.task126.viewmodel.ResourceMonitorUiState

// Adaptive screen uniting custom radial gauges, live multi-series charts, subsystem bars, and controls
@Composable
fun DeviceResourceMonitorScreen(
    state: ResourceMonitorUiState,
    onThemeSelect: (AppThemeMode) -> Unit,
    onIntervalSelect: (SamplingIntervalOption) -> Unit,
    onToggleActive: () -> Unit,
    onManualRefresh: () -> Unit,
    onToggleStressLoad: () -> Unit,
    onHistoryPointSelect: (Int) -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snap = state.currentSnapshot
    val cpuColor = ResourceColorScale.colorForLoadPercent(snap.cpuLoadPercent)
    val ramColor = ResourceColorScale.colorForLoadPercent(snap.ramUsagePercent)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp)
    ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ResourceMonitorHeader(
                        state = state,
                        onThemeSelect = onThemeSelect
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedResourceArcGauge(
                            title = "Процесор (CPU)",
                            percent = snap.cpuLoadPercent,
                            primaryValueText = "${snap.cpuCoresCount} ядер активні",
                            secondaryValueText = snap.cpuSourceNote,
                            accentColor = cpuColor,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedResourceArcGauge(
                            title = "Пам'ять (RAM)",
                            percent = snap.ramUsagePercent,
                            primaryValueText = "${snap.ramUsedMb} / ${snap.ramTotalMb} МБ",
                            secondaryValueText = if (snap.isLowMemory) "Низький залишок" else "Стабільний пул",
                            accentColor = ramColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    MonitoringControlsCard(
                        state = state,
                        onIntervalSelect = onIntervalSelect,
                        onToggleActive = onToggleActive,
                        onManualRefresh = onManualRefresh,
                        onToggleStressLoad = onToggleStressLoad
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiveResourceHistoryChart(
                        history = state.history,
                        selectedIndex = state.selectedHistoryIndex,
                        onSelectIndex = onHistoryPointSelect,
                        onClearHistory = onClearHistory
                    )
                    SubsystemsTelemetryCard(snapshot = snap)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
                    ResourceMonitorHeader(
                        state = state,
                        onThemeSelect = onThemeSelect
                    )
                }
                item(key = "gauges") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedResourceArcGauge(
                            title = "Процесор (CPU)",
                            percent = snap.cpuLoadPercent,
                            primaryValueText = "${snap.cpuCoresCount} ядер активні",
                            secondaryValueText = snap.cpuSourceNote,
                            accentColor = cpuColor,
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedResourceArcGauge(
                            title = "Пам'ять (RAM)",
                            percent = snap.ramUsagePercent,
                            primaryValueText = "${snap.ramUsedMb} / ${snap.ramTotalMb} МБ",
                            secondaryValueText = if (snap.isLowMemory) "Низький залишок" else "Стабільний пул",
                            accentColor = ramColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item(key = "live_chart") {
                    LiveResourceHistoryChart(
                        history = state.history,
                        selectedIndex = state.selectedHistoryIndex,
                        onSelectIndex = onHistoryPointSelect,
                        onClearHistory = onClearHistory
                    )
                }
                item(key = "subsystems") {
                    SubsystemsTelemetryCard(snapshot = snap)
                }
                item(key = "controls") {
                    MonitoringControlsCard(
                        state = state,
                        onIntervalSelect = onIntervalSelect,
                        onToggleActive = onToggleActive,
                        onManualRefresh = onManualRefresh,
                        onToggleStressLoad = onToggleStressLoad
                    )
                }
            }
        }
    }
}