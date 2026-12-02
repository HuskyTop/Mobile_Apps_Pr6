package com.example.task125.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.task125.data.model.FeederTelemetry
import com.example.task125.viewmodel.EnergyDiagnosticsUiState
import java.util.Locale

// Screen 1: Active power calculator form + live substation feeders telemetry list
@Composable
fun MonitoringScreenContent(
    state: EnergyDiagnosticsUiState,
    onFeederNameChange: (String) -> Unit,
    onVoltageChange: (String) -> Unit,
    onCurrentChange: (String) -> Unit,
    onPowerFactorChange: (String) -> Unit,
    onCalculateAndAddClick: () -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Calculator & New Feeder Form Card
        Card(
            modifier = Modifier.fillMaxWidth(),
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
                        text = "Розрахунок потужності фідера",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(
                        onClick = onRefreshClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("btn_refresh_telemetry")
                    ) {
                        Text("Оновити SCADA", style = MaterialTheme.typography.labelSmall)
                    }
                }

                OutlinedTextField(
                    value = state.feederNameInput,
                    onValueChange = onFeederNameChange,
                    label = { Text("Назва фідера") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_feeder_name")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = state.voltageInput,
                        onValueChange = onVoltageChange,
                        label = { Text("U, кВ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_voltage")
                    )
                    OutlinedTextField(
                        value = state.currentInput,
                        onValueChange = onCurrentChange,
                        label = { Text("I, А") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_current")
                    )
                    OutlinedTextField(
                        value = state.powerFactorInput,
                        onValueChange = onPowerFactorChange,
                        label = { Text("cos(φ)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("input_power_factor")
                    )
                }

                Button(
                    onClick = onCalculateAndAddClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("btn_calculate_add")
                ) {
                    Text("Розрахувати та додати фідер")
                }
            }
        }

        // Feeders Telemetry List
        Text(
            text = "Активні фідери підстанції (${state.feeders.size})",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        state.feeders.forEach { feeder ->
            FeederTelemetryCard(feeder = feeder)
        }
    }
}

@Composable
private fun FeederTelemetryCard(feeder: FeederTelemetry) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("feeder_card_${feeder.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = feeder.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = feeder.status.accentColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = feeder.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = feeder.status.accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "U = %.1f кВ • I = %.1f А • cos(φ) = %.2f • P = %.2f кВт",
                    feeder.voltageKv,
                    feeder.currentAmps,
                    feeder.powerFactor,
                    feeder.activePowerKw
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}