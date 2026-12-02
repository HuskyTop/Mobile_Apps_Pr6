package com.example.task122.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.task122.viewmodel.StationEnergyViewModel

// Adaptive screen uniting CSV/JSON persistence, period filtering, sorting, and interactive charts
@Composable
fun StationEnergyScreen(
    modifier: Modifier = Modifier,
    viewModel: StationEnergyViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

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
                    StationStorageHeader(
                        state = state,
                        onResetDataset = viewModel::resetDatasetToDefaults
                    )
                    StationRecordFormCard(
                        state = state,
                        onNameChange = viewModel::onStationNameChanged,
                        onTypeSelect = viewModel::onFormStationTypeSelected,
                        onDateChange = viewModel::onDateChanged,
                        onTimeChange = viewModel::onTimeChanged,
                        onPowerChange = viewModel::onPowerChanged,
                        onEnergyChange = viewModel::onEnergyChanged,
                        onVoltageChange = viewModel::onVoltageChanged,
                        onStatusSelect = viewModel::onFormStatusSelected,
                        onNotesChange = viewModel::onNotesChanged,
                        onSubmitRecord = viewModel::submitNewRecord
                    )
                    StorageAndFilterControlsCard(
                        state = state,
                        onFormatSelect = viewModel::onStorageFormatSelected,
                        onReloadClick = viewModel::reloadCurrentFormat,
                        onToggleRawPreview = viewModel::toggleRawFilePreview,
                        onPeriodSelect = viewModel::onPeriodFilterSelected,
                        onTypeFilterSelect = viewModel::onStationTypeFilterSelected,
                        onSortSelect = viewModel::onSortOptionSelected
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1.1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "analytics_wide") {
                        StationAnalyticsChartCard(
                            records = state.filteredRecords,
                            analytics = state.analytics,
                            selectedIndex = state.selectedChartIndex,
                            periodTitle = state.selectedPeriod.title,
                            onSelectIndex = viewModel::onChartBarSelected
                        )
                    }
                    item(key = "list_header_wide") {
                        Text(
                            text = "Журнал записів (${state.filteredRecords.size} із ${state.allLoadedRecordsCount})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(state.filteredRecords, key = { it.id }) { record ->
                        StationRecordItemCard(
                            record = record,
                            onDeleteClick = { viewModel.deleteRecord(record.id) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header_portrait") {
                    StationStorageHeader(
                        state = state,
                        onResetDataset = viewModel::resetDatasetToDefaults
                    )
                }
                item(key = "analytics_portrait") {
                    StationAnalyticsChartCard(
                        records = state.filteredRecords,
                        analytics = state.analytics,
                        selectedIndex = state.selectedChartIndex,
                        periodTitle = state.selectedPeriod.title,
                        onSelectIndex = viewModel::onChartBarSelected
                    )
                }
                item(key = "controls_portrait") {
                    StorageAndFilterControlsCard(
                        state = state,
                        onFormatSelect = viewModel::onStorageFormatSelected,
                        onReloadClick = viewModel::reloadCurrentFormat,
                        onToggleRawPreview = viewModel::toggleRawFilePreview,
                        onPeriodSelect = viewModel::onPeriodFilterSelected,
                        onTypeFilterSelect = viewModel::onStationTypeFilterSelected,
                        onSortSelect = viewModel::onSortOptionSelected
                    )
                }
                item(key = "form_portrait") {
                    StationRecordFormCard(
                        state = state,
                        onNameChange = viewModel::onStationNameChanged,
                        onTypeSelect = viewModel::onFormStationTypeSelected,
                        onDateChange = viewModel::onDateChanged,
                        onTimeChange = viewModel::onTimeChanged,
                        onPowerChange = viewModel::onPowerChanged,
                        onEnergyChange = viewModel::onEnergyChanged,
                        onVoltageChange = viewModel::onVoltageChanged,
                        onStatusSelect = viewModel::onFormStatusSelected,
                        onNotesChange = viewModel::onNotesChanged,
                        onSubmitRecord = viewModel::submitNewRecord
                    )
                }
                item(key = "list_header_portrait") {
                    Text(
                        text = "Журнал записів (${state.filteredRecords.size} із ${state.allLoadedRecordsCount})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(state.filteredRecords, key = { it.id }) { record ->
                    StationRecordItemCard(
                        record = record,
                        onDeleteClick = { viewModel.deleteRecord(record.id) }
                    )
                }
            }
        }
    }
}