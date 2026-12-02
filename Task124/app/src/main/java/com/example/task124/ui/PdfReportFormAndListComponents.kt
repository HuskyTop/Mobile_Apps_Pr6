package com.example.task124.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.task124.data.model.FacilityCategory
import com.example.task124.data.model.FacilityMeasurementRow
import com.example.task124.data.model.GeneratedPdfReportInfo
import com.example.task124.data.model.MeasurementStatus
import com.example.task124.viewmodel.PdfReportUiState
import java.util.Locale

// Header with quick dataset preset loader to test stability across different energy facilities
@Composable
fun PdfGeneratorHeader(
    onLoadPreset: (FacilityCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Генератор PDF-звітів",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Багатосторінкові звіти з графіками, діаграмами та таблицями",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FacilityCategory.entries.forEach { cat ->
                OutlinedButton(
                    onClick = { onLoadPreset(cat) },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Шаблон: ${cat.shortTitle}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

// Form card collecting report sections, facility metadata, explanatory notes, and chart toggle
@Composable
fun ReportMetadataConfigCard(
    state: PdfReportUiState,
    onTitleChange: (String) -> Unit,
    onFacilityChange: (String) -> Unit,
    onCategorySelect: (FacilityCategory) -> Unit,
    onEngineerChange: (String) -> Unit,
    onPeriodChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onToggleCharts: (Boolean) -> Unit,
    onGeneratePdfClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cfg = state.config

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
                text = "Параметри та розділи PDF-документа",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Status / Feedback Banner
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (state.isErrorBanner) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.statusBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.isErrorBanner) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            OutlinedTextField(
                value = cfg.reportTitle,
                onValueChange = onTitleChange,
                label = { Text("Заголовок звіту") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = cfg.facilityName,
                onValueChange = onFacilityChange,
                label = { Text("Найменування енергооб'єкта") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FacilityCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = cfg.category == cat,
                        onClick = { onCategorySelect(cat) },
                        label = { Text(cat.shortTitle) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = cfg.engineerName,
                    onValueChange = onEngineerChange,
                    label = { Text("Виконавець") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = cfg.reportingPeriod,
                    onValueChange = onPeriodChange,
                    label = { Text("Звітний період") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = cfg.explanatoryNotes,
                onValueChange = onNotesChange,
                label = { Text("Пояснювальні матеріали та висновки (Розділ 2)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Включити графік та діаграму у PDF (Розділ 1)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
                Switch(
                    checked = cfg.includeChartsSection,
                    onCheckedChange = onToggleCharts
                )
            }

            Button(
                onClick = onGeneratePdfClick,
                enabled = !state.isGenerating,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (state.isGenerating) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text("Створити багатосторінковий PDF-звіт")
                }
            }
        }
    }
}

// Card allowing user to inspect and add dynamic measurement rows that populate the PDF table & charts
@Composable
fun DynamicTableDataEditorCard(
    state: PdfReportUiState,
    onRowLabelChange: (String) -> Unit,
    onRowPowerChange: (String) -> Unit,
    onRowEnergyChange: (String) -> Unit,
    onRowVoltageChange: (String) -> Unit,
    onRowLoadChange: (String) -> Unit,
    onRowStatusSelect: (MeasurementStatus) -> Unit,
    onAddRowClick: () -> Unit,
    onRemoveRowClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val form = state.rowForm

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
                text = "Динамічні дані для таблиці та графіків (${state.measurementRows.size} рядків)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Live aggregated KPI strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryChipBox(
                    label = "Сума енергії",
                    value = String.format(Locale.US, "%.1f кВт·год", state.totalEnergyKwh),
                    modifier = Modifier.weight(1f)
                )
                SummaryChipBox(
                    label = "Сер. потужн.",
                    value = String.format(Locale.US, "%.1f кВт", state.averagePowerKw),
                    modifier = Modifier.weight(1f)
                )
                SummaryChipBox(
                    label = "Пік потужн.",
                    value = String.format(Locale.US, "%.1f кВт", state.peakPowerKw),
                    modifier = Modifier.weight(1f)
                )
            }

            // Form inputs to append a new measurement row
            OutlinedTextField(
                value = form.labelInput,
                onValueChange = onRowLabelChange,
                label = { Text("Зона / Часова мітка") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = form.powerKwInput,
                    onValueChange = onRowPowerChange,
                    label = { Text("кВт") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = form.energyKwhInput,
                    onValueChange = onRowEnergyChange,
                    label = { Text("кВт·год") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = form.voltageKvInput,
                    onValueChange = onRowVoltageChange,
                    label = { Text("кВ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f)
                )
                OutlinedTextField(
                    value = form.loadPercentInput,
                    onValueChange = onRowLoadChange,
                    label = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.75f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MeasurementStatus.entries.forEach { st ->
                    FilterChip(
                        selected = form.status == st,
                        onClick = { onRowStatusSelect(st) },
                        label = { Text(st.title) }
                    )
                }
            }

            OutlinedButton(
                onClick = onAddRowClick,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("+ Додати рядок у таблицю звіту")
            }

            HorizontalDivider()

            // List of dynamic rows currently included in the PDF
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                state.measurementRows.forEachIndexed { index, row ->
                    MeasurementRowItem(
                        index = index + 1,
                        row = row,
                        onRemove = { onRemoveRowClick(row.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MeasurementRowItem(
    index: Int,
    row: FacilityMeasurementRow,
    onRemove: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(row.status.composeColor, CircleShape)
                    )
                    Text(
                        text = "$index. ${row.zoneOrTimeLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = String.format(
                        Locale.US,
                        "%.1f кВт • %.1f кВт·год • %.2f кВ • %d%%",
                        row.powerKw,
                        row.energyKwh,
                        row.voltageKv,
                        row.loadPercent
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            TextButton(onClick = onRemove) {
                Text(
                    text = "×",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

// Card displaying generated PDF files stored in internal storage with Preview and Delete actions
@Composable
fun SavedPdfReportsListCard(
    reports: List<GeneratedPdfReportInfo>,
    onOpenPreview: (GeneratedPdfReportInfo) -> Unit,
    onDeleteReport: (String) -> Unit,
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
            Text(
                text = "Збережені PDF-звіти у сховищі (${reports.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (reports.isEmpty()) {
                Text(
                    text = "Звітів ще немає. Натисніть «Створити багатосторінковий PDF-звіт».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                reports.forEach { report ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = report.reportTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = report.category.composeColor.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "${report.pageCount} стор.",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = report.category.composeColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = "${report.facilityName} • ${report.rowsCount} рядків • ${report.formattedSize}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Файл: ${report.fileName} (${report.formattedDate})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onOpenPreview(report) }) {
                                    Text("Переглянути PDF", style = MaterialTheme.typography.labelSmall)
                                }
                                TextButton(onClick = { onDeleteReport(report.id) }) {
                                    Text(
                                        text = "Видалити",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryChipBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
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
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}