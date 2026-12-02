package com.example.task121.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.task121.viewmodel.AnimatedSensorViewModel

// Adaptive dashboard synchronizing multi-sensor streams with multiple Compose animation APIs
@Composable
fun AnimatedSensorDashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: AnimatedSensorViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    DisposableEffect(viewModel) {
        viewModel.startSensors()
        onDispose {
            viewModel.stopSensors()
        }
    }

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
                    AnimatedDashboardHeader(
                        state = state,
                        onCalibrateZero = viewModel::calibrateZero,
                        onResetCalibration = viewModel::resetCalibration
                    )
                    AnimatedHorizonRadarCard(
                        state = state,
                        onManualDrag = viewModel::onManualHorizonDrag
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1.05f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SynchronizedSensorGaugesRow(
                        state = state,
                        onSelectFocus = viewModel::onFocusChannelSelected
                    )
                    DualVectorGraphCard(state = state)
                    AnimatedCustomizationCard(
                        state = state,
                        onThemeSelect = viewModel::onThemeSelected,
                        onScaleChange = viewModel::onScaleChanged,
                        onAnimationModeSelect = viewModel::onAnimationModeSelected,
                        onToggleAccel = viewModel::toggleAccelVector,
                        onToggleGyro = viewModel::toggleGyroVector,
                        onToggleCompass = viewModel::toggleCompassRing,
                        onToggleSimulation = viewModel::toggleSimulation
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
                    AnimatedDashboardHeader(
                        state = state,
                        onCalibrateZero = viewModel::calibrateZero,
                        onResetCalibration = viewModel::resetCalibration
                    )
                }
                item(key = "radar_card") {
                    AnimatedHorizonRadarCard(
                        state = state,
                        onManualDrag = viewModel::onManualHorizonDrag
                    )
                }
                item(key = "kpi_row") {
                    SynchronizedSensorGaugesRow(
                        state = state,
                        onSelectFocus = viewModel::onFocusChannelSelected
                    )
                }
                item(key = "waveform_card") {
                    DualVectorGraphCard(state = state)
                }
                item(key = "controls_card") {
                    AnimatedCustomizationCard(
                        state = state,
                        onThemeSelect = viewModel::onThemeSelected,
                        onScaleChange = viewModel::onScaleChanged,
                        onAnimationModeSelect = viewModel::onAnimationModeSelected,
                        onToggleAccel = viewModel::toggleAccelVector,
                        onToggleGyro = viewModel::toggleGyroVector,
                        onToggleCompass = viewModel::toggleCompassRing,
                        onToggleSimulation = viewModel::toggleSimulation
                    )
                }
            }
        }
    }
}