package com.example.task124.ui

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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.task124.viewmodel.PdfReportViewModel

// Adaptive screen uniting user report form, dynamic table editor, PDF generator, and multi-page viewer
@Composable
fun PdfReportScreen(
    modifier: Modifier = Modifier,
    viewModel: PdfReportViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    // Multi-page PDF preview dialog rendered via PdfRenderer
    state.activePreviewReport?.let { report ->
        MultiPagePdfPreviewDialog(
            report = report,
            pageIndex = state.previewPageIndex,
            loadPageBitmap = viewModel::loadPreviewBitmap,
            onPageChange = viewModel::changePreviewPage,
            onDismiss = viewModel::closePreview
        )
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
                    PdfGeneratorHeader(onLoadPreset = viewModel::loadPresetForCategory)
                    ReportMetadataConfigCard(
                        state = state,
                        onTitleChange = viewModel::onReportTitleChanged,
                        onFacilityChange = viewModel::onFacilityNameChanged,
                        onCategorySelect = viewModel::onCategorySelected,
                        onEngineerChange = viewModel::onEngineerNameChanged,
                        onPeriodChange = viewModel::onPeriodChanged,
                        onNotesChange = viewModel::onNotesChanged,
                        onToggleCharts = viewModel::onToggleIncludeCharts,
                        onGeneratePdfClick = viewModel::generateMultiPagePdfReport
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SavedPdfReportsListCard(
                        reports = state.savedReports,
                        onOpenPreview = viewModel::openReportPreview,
                        onDeleteReport = viewModel::deleteSavedReport
                    )
                    DynamicTableDataEditorCard(
                        state = state,
                        onRowLabelChange = viewModel::onNewRowLabelChanged,
                        onRowPowerChange = viewModel::onNewRowPowerChanged,
                        onRowEnergyChange = viewModel::onNewRowEnergyChanged,
                        onRowVoltageChange = viewModel::onNewRowVoltageChanged,
                        onRowLoadChange = viewModel::onNewRowLoadChanged,
                        onRowStatusSelect = viewModel::onNewRowStatusSelected,
                        onAddRowClick = viewModel::addMeasurementRow,
                        onRemoveRowClick = viewModel::removeMeasurementRow
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header") {
                    PdfGeneratorHeader(onLoadPreset = viewModel::loadPresetForCategory)
                }
                item(key = "config_card") {
                    ReportMetadataConfigCard(
                        state = state,
                        onTitleChange = viewModel::onReportTitleChanged,
                        onFacilityChange = viewModel::onFacilityNameChanged,
                        onCategorySelect = viewModel::onCategorySelected,
                        onEngineerChange = viewModel::onEngineerNameChanged,
                        onPeriodChange = viewModel::onPeriodChanged,
                        onNotesChange = viewModel::onNotesChanged,
                        onToggleCharts = viewModel::onToggleIncludeCharts,
                        onGeneratePdfClick = viewModel::generateMultiPagePdfReport
                    )
                }
                item(key = "saved_reports") {
                    SavedPdfReportsListCard(
                        reports = state.savedReports,
                        onOpenPreview = viewModel::openReportPreview,
                        onDeleteReport = viewModel::deleteSavedReport
                    )
                }
                item(key = "dynamic_rows") {
                    DynamicTableDataEditorCard(
                        state = state,
                        onRowLabelChange = viewModel::onNewRowLabelChanged,
                        onRowPowerChange = viewModel::onNewRowPowerChanged,
                        onRowEnergyChange = viewModel::onNewRowEnergyChanged,
                        onRowVoltageChange = viewModel::onNewRowVoltageChanged,
                        onRowLoadChange = viewModel::onNewRowLoadChanged,
                        onRowStatusSelect = viewModel::onNewRowStatusSelected,
                        onAddRowClick = viewModel::addMeasurementRow,
                        onRemoveRowClick = viewModel::removeMeasurementRow
                    )
                }
            }
        }
    }
}