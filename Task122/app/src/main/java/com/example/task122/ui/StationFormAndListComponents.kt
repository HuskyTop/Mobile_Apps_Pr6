package com.example.task122.ui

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.task122.data.model.PeriodFilterOption
import com.example.task122.data.model.RecordSortOption
import com.example.task122.data.model.StationEnergyRecord
import com.example.task122.data.model.StationOperationalStatus
import com.example.task122.data.model.StationType
import com.example.task122.data.model.StorageFormat
import com.example.task122.viewmodel.StationEnergyUiState
import java.util.Locale

// Header displaying title, active storage format badge, and reset button
@Composable
fun StationStorageHeader(
    state: StationEnergyUiState,
    onResetDataset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Моніторинг енергостанцій",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "CSV та JSON сховище • Аналітика за періодами",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        OutlinedButton(
            onClick = onResetDataset,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text("Скинути дані", style = MaterialTheme.typography.labelSmall)
        }
    }
}

// Input form card for adding new station telemetry records and saving them to CSV & JSON
@Composable
fun StationRecordFormCard(
    state: StationEnergyUiState,
    onNameChange: (String) -> Unit,
    onTypeSelect: (StationType) -> Unit,
    onDateChange: (String) -> Unit,
    onTimeChange: (String) -> Unit,
    onPowerChange: (String) -> Unit,
    onEnergyChange: (String) -> Unit,
    onVoltageChange: (String) -> Unit,
    onStatusSelect: (StationOperationalStatus) -> Unit,
    onNotesChange: (String) -> Unit,
    onSubmitRecord: () -> Unit,
    modifier: Modifier = Modifier
) {
    val form = state.form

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
                text = "Новий запис показників станції",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = form.stationName,
                onValueChange = onNameChange,
                label = { Text("Назва станції") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Station Type chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StationType.entries.forEach { type ->
                    FilterChip(
                        selected = form.stationType == type,
                        onClick = { onTypeSelect(type) },
                        label = { Text(type.title) }
                    )
                }
            }

            // Date & Time row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = form.dateIso,
                    onValueChange = onDateChange,
                    label = { Text("Дата (РРРР-ММ-ДД)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = form.timeLabel,
                    onValueChange = onTimeChange,
                    label = { Text("Час (ГГ:ХХ)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.8f)
                )
            }

            // Power, Energy, Voltage row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = form.powerKwInput,
                    onValueChange = onPowerChange,
                    label = { Text("Потужн. (кВт)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = form.energyKwhInput,
                    onValueChange = onEnergyChange,
                    label = { Text("Енергія (кВт·год)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = form.voltageVInput,
                    onValueChange = onVoltageChange,
                    label = { Text("Напр. (В)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.85f)
                )
            }

            // Operational status chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StationOperationalStatus.entries.forEach { st ->
                    FilterChip(
                        selected = form.status == st,
                        onClick = { onStatusSelect(st) },
                        label = { Text(st.title) }
                    )
                }
            }

            OutlinedTextField(
                value = form.notes,
                onValueChange = onNotesChange,
                label = { Text("Примітка диспетчера") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = onSubmitRecord,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
            ) {
                Text("Зберегти у CSV та JSON")
            }
        }
    }
}

// Card for selecting storage format (CSV/JSON), inspecting file content, and filtering/sorting records
@Composable
fun StorageAndFilterControlsCard(
    state: StationEnergyUiState,
    onFormatSelect: (StorageFormat) -> Unit,
    onReloadClick: () -> Unit,
    onToggleRawPreview: () -> Unit,
    onPeriodSelect: (PeriodFilterOption) -> Unit,
    onTypeFilterSelect: (StationType?) -> Unit,
    onSortSelect: (RecordSortOption) -> Unit,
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
                text = "Джерело файлів, фільтрація та сортування",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Status / Error feedback banner from file operations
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
                    fontWeight = FontWeight.Medium,
                    color = if (state.isErrorBanner) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            // Format switcher (JSON vs CSV)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StorageFormat.entries.forEach { format ->
                    FilterChip(
                        selected = state.activeFormat == format,
                        onClick = { onFormatSelect(format) },
                        label = { Text(format.title) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReloadClick,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Зчитати файл", style = MaterialTheme.typography.labelSmall)
                }
                OutlinedButton(
                    onClick = onToggleRawPreview,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (state.isRawPreviewVisible) "Сховати вміст" else "Переглянути файл",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            // Raw CSV or JSON file content preview
            if (state.isRawPreviewVisible) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = state.rawFilePreview.take(1800),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            HorizontalDivider()

            // Period filter chips
            Text(
                text = "Період вибірки:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PeriodFilterOption.entries.forEach { period ->
                    FilterChip(
                        selected = state.selectedPeriod == period,
                        onClick = { onPeriodSelect(period) },
                        label = { Text(period.title) }
                    )
                }
            }

            // Station Type filter chips
            Text(
                text = "Фільтр за типом станції:",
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
                    selected = state.selectedStationTypeFilter == null,
                    onClick = { onTypeFilterSelect(null) },
                    label = { Text("Усі станції") }
                )
                StationType.entries.forEach { type ->
                    FilterChip(
                        selected = state.selectedStationTypeFilter == type,
                        onClick = { onTypeFilterSelect(type) },
                        label = { Text(type.shortTitle) }
                    )
                }
            }

            // Sorting chips
            Text(
                text = "Сортування записів:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RecordSortOption.entries.forEach { sort ->
                    FilterChip(
                        selected = state.sortOption == sort,
                        onClick = { onSortSelect(sort) },
                        label = { Text(sort.title) }
                    )
                }
            }
        }
    }
}

// Card rendering a single deserialized station record from CSV/JSON
@Composable
fun StationRecordItemCard(
    record: StationEnergyRecord,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(record.stationType.color, CircleShape)
                    )
                    Text(
                        text = "${record.stationName} (${record.stationType.shortTitle})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = record.status.badgeColor.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = record.status.title,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = record.status.badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = String.format(
                    Locale.US,
                    "Потужність: %.1f кВт  •  Енергія: %.1f кВт·год  •  Напруга: %.1f В",
                    record.powerKw,
                    record.energyKwh,
                    record.voltageV
                ),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )

            Text(
                text = "Примітка: ${record.notes}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ID: ${record.id}  •  ${record.dateIso} о ${record.timeLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TextButton(onClick = onDeleteClick) {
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