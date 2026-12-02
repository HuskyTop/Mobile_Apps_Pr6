package com.example.task123.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.task123.data.model.EnergyFacility
import com.example.task123.data.model.EnergyMediaItem
import com.example.task123.data.model.EnergyMediaType
import com.example.task123.data.model.MediaLayoutMode
import com.example.task123.data.model.MediaSortOption
import com.example.task123.viewmodel.EnergyMediaUiState

// Header displaying title, active LRU cache metrics, and Gallery/List layout toggle
@Composable
fun MediaManagerHeader(
    state: EnergyMediaUiState,
    onLayoutSelect: (MediaLayoutMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Медіатека енергооб'єктів",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = state.cacheStatsText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MediaLayoutMode.entries.forEach { mode ->
                    FilterChip(
                        selected = state.layoutMode == mode,
                        onClick = { onLayoutSelect(mode) },
                        label = { Text(mode.title) }
                    )
                }
            }
        }
    }
}

// Card for selecting target Energy Facility, uploading device files, or generating sample Photo/PDF/DOCX
@Composable
fun MediaUploadControlsCard(
    state: EnergyMediaUiState,
    onUploadFacilitySelect: (EnergyFacility) -> Unit,
    onOpenDevicePickerClick: () -> Unit,
    onGenerateSampleClick: (EnergyMediaType) -> Unit,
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
                text = "Завантаження фото та документів об'єкта",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Text(
                text = "Цільовий енергетичний об'єкт для завантаження:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EnergyFacility.entries.forEach { facility ->
                    FilterChip(
                        selected = state.selectedUploadFacility == facility,
                        onClick = { onUploadFacilitySelect(facility) },
                        label = { Text(facility.title) }
                    )
                }
            }

            Button(
                onClick = onOpenDevicePickerClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text("Обрати файл із пристрою (Фото / PDF / DOCX)")
            }

            Text(
                text = "Швидке створення тестового файлу для ${state.selectedUploadFacility.shortTitle}:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EnergyMediaType.entries.forEach { type ->
                    OutlinedButton(
                        onClick = { onGenerateSampleClick(type) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+ ${type.badgeLabel}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

// Card for filtering by Energy Facility or File Type and sorting media items
@Composable
fun MediaFilterAndSortCard(
    state: EnergyMediaUiState,
    onFacilityFilterSelect: (EnergyFacility?) -> Unit,
    onTypeFilterSelect: (EnergyMediaType?) -> Unit,
    onSortSelect: (MediaSortOption) -> Unit,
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
                text = "Фільтрація та сортування (${state.visibleItems.size} із ${state.totalCount})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Facility filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.filterFacility == null,
                    onClick = { onFacilityFilterSelect(null) },
                    label = { Text("Усі об'єкти") }
                )
                EnergyFacility.entries.forEach { facility ->
                    FilterChip(
                        selected = state.filterFacility == facility,
                        onClick = { onFacilityFilterSelect(facility) },
                        label = { Text(facility.shortTitle) }
                    )
                }
            }

            // Media type filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.filterMediaType == null,
                    onClick = { onTypeFilterSelect(null) },
                    label = { Text("Усі типи") }
                )
                EnergyMediaType.entries.forEach { type ->
                    FilterChip(
                        selected = state.filterMediaType == type,
                        onClick = { onTypeFilterSelect(type) },
                        label = { Text(type.title) }
                    )
                }
            }

            HorizontalDivider()

            // Sort options
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MediaSortOption.entries.forEach { option ->
                    FilterChip(
                        selected = state.sortOption == option,
                        onClick = { onSortSelect(option) },
                        label = { Text(option.title) }
                    )
                }
            }
        }
    }
}

// Compact visual Gallery Card (used in 2-column grid) with cached thumbnail, rename, and preview
@Composable
fun MediaGalleryTileCard(
    item: EnergyMediaItem,
    loadThumbnail: suspend (EnergyMediaItem) -> Bitmap?,
    onPreviewClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var thumbnail by remember(item.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.id) {
        thumbnail = loadThumbnail(item)
    }

    Card(
        modifier = modifier.clickable { onPreviewClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.mediaType.accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = item.mediaType.badgeLabel,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = item.mediaType.accentColor
                        )
                        Text(
                            text = item.dimensionsOrPagesInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = item.mediaType.accentColor
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = item.mediaType.accentColor,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = item.mediaType.badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = item.displayTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${item.facility.shortTitle} • ${item.formattedSize}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TextButton(onClick = onRenameClick) {
                    Text("Назва", style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = onDeleteClick) {
                    Text(
                        text = "Видал.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

// Detailed horizontal List Row Card with thumbnail preview, metadata, rename, and delete actions
@Composable
fun MediaListRowCard(
    item: EnergyMediaItem,
    loadThumbnail: suspend (EnergyMediaItem) -> Bitmap?,
    onPreviewClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var thumbnail by remember(item.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(item.id) {
        thumbnail = loadThumbnail(item)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onPreviewClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.mediaType.accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                val bmp = thumbnail
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = item.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = item.mediaType.badgeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = item.mediaType.accentColor
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.facility.title} • ${item.dimensionsOrPagesInfo} • ${item.formattedSize}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Додано: ${item.formattedDateTime}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onPreviewClick) {
                        Text("Відкрити", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = onRenameClick) {
                        Text("Перейменувати", style = MaterialTheme.typography.labelSmall)
                    }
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
}