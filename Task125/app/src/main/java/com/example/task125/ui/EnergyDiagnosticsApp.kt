package com.example.task125.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.task125.data.model.AppScreenTab
import com.example.task125.viewmodel.EnergyDiagnosticsViewModel

// Root multi-screen composable accepting injected ViewModel for isolated Compose UI testing
@Composable
fun EnergyDiagnosticsApp(
    modifier: Modifier = Modifier,
    viewModel: EnergyDiagnosticsViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "app_header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SCADA Діагностика ПС-330",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Комплексне юніт-, інтеграційне та UI-тестування",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (state.isLoading) {
                        CircularProgressIndicator()
                    }
                }

                // Multi-screen navigation bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppScreenTab.entries.forEach { tab ->
                        FilterChip(
                            selected = state.selectedTab == tab,
                            onClick = { viewModel.selectTab(tab) },
                            label = { Text(tab.title) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }

                // Status & Error Feedback Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (state.isError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_banner")
                ) {
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.isError) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        item(key = "active_screen_body") {
            when (state.selectedTab) {
                AppScreenTab.MONITORING -> MonitoringScreenContent(
                    state = state,
                    onFeederNameChange = viewModel::onFeederNameChanged,
                    onVoltageChange = viewModel::onVoltageChanged,
                    onCurrentChange = viewModel::onCurrentChanged,
                    onPowerFactorChange = viewModel::onPowerFactorChanged,
                    onCalculateAndAddClick = viewModel::calculateAndAddFeeder,
                    onRefreshClick = viewModel::refreshAllDataAsync
                )

                AppScreenTab.ALERTS -> AlertsScreenContent(
                    state = state,
                    onAcknowledgeClick = viewModel::acknowledgeAlert
                )

                AppScreenTab.QA_REPORT -> QaCoverageScreenContent(
                    state = state
                )
            }
        }
    }
}