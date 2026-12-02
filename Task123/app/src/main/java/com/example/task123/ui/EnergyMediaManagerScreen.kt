package com.example.task123.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.task123.data.model.MediaLayoutMode
import com.example.task123.viewmodel.EnergyMediaViewModel

// Adaptive screen for uploading, caching, previewing, renaming, filtering, and sorting facility media
@Composable
fun EnergyMediaManagerScreen(
    modifier: Modifier = Modifier,
    viewModel: EnergyMediaViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    // System document & image picker supporting JPG/PNG, PDF, and DOCX files
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.onFilePickedFromDevice(uri)
    }

    val launchPicker = {
        documentPickerLauncher.launch(
            arrayOf(
                "image/*",
                "application/pdf",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            )
        )
    }

    // Rename dialog
    state.renamingItem?.let { itemToRename ->
        RenameMediaItemDialog(
            item = itemToRename,
            onDismiss = viewModel::dismissRenameDialog,
            onConfirm = viewModel::confirmRename
        )
    }

    // Interactive in-app preview dialog (Photo zoom / PDF pages / DOCX text)
    state.previewState?.let { activePreview ->
        MediaInteractivePreviewDialog(
            previewState = activePreview,
            loadFullPhoto = viewModel::loadFullPhotoBitmap,
            loadPdfPage = viewModel::loadPdfPageBitmap,
            onPageChange = viewModel::changePdfPreviewPage,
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
                    MediaManagerHeader(
                        state = state,
                        onLayoutSelect = viewModel::onLayoutModeSelected
                    )
                    MediaUploadControlsCard(
                        state = state,
                        onUploadFacilitySelect = viewModel::onUploadFacilitySelected,
                        onOpenDevicePickerClick = launchPicker,
                        onGenerateSampleClick = viewModel::onGenerateSampleFile
                    )
                    MediaFilterAndSortCard(
                        state = state,
                        onFacilityFilterSelect = viewModel::onFacilityFilterSelected,
                        onTypeFilterSelect = viewModel::onMediaTypeFilterSelected,
                        onSortSelect = viewModel::onSortOptionSelected
                    )
                }

                LazyColumn(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.visibleItems.isEmpty()) {
                        item(key = "empty_wide") {
                            EmptyMediaPlaceholder()
                        }
                    } else if (state.layoutMode == MediaLayoutMode.GALLERY) {
                        val rows = state.visibleItems.chunked(2)
                        items(rows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { item ->
                                    MediaGalleryTileCard(
                                        item = item,
                                        loadThumbnail = viewModel::loadThumbnailBitmap,
                                        onPreviewClick = { viewModel.openPreview(item) },
                                        onRenameClick = { viewModel.openRenameDialog(item) },
                                        onDeleteClick = { viewModel.deleteItem(item.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(state.visibleItems, key = { it.id }) { item ->
                            MediaListRowCard(
                                item = item,
                                loadThumbnail = viewModel::loadThumbnailBitmap,
                                onPreviewClick = { viewModel.openPreview(item) },
                                onRenameClick = { viewModel.openRenameDialog(item) },
                                onDeleteClick = { viewModel.deleteItem(item.id) }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "header_portrait") {
                    MediaManagerHeader(
                        state = state,
                        onLayoutSelect = viewModel::onLayoutModeSelected
                    )
                }
                item(key = "upload_portrait") {
                    MediaUploadControlsCard(
                        state = state,
                        onUploadFacilitySelect = viewModel::onUploadFacilitySelected,
                        onOpenDevicePickerClick = launchPicker,
                        onGenerateSampleClick = viewModel::onGenerateSampleFile
                    )
                }
                item(key = "filter_portrait") {
                    MediaFilterAndSortCard(
                        state = state,
                        onFacilityFilterSelect = viewModel::onFacilityFilterSelected,
                        onTypeFilterSelect = viewModel::onMediaTypeFilterSelected,
                        onSortSelect = viewModel::onSortOptionSelected
                    )
                }

                if (state.visibleItems.isEmpty()) {
                    item(key = "empty_portrait") {
                        EmptyMediaPlaceholder()
                    }
                } else if (state.layoutMode == MediaLayoutMode.GALLERY) {
                    val rows = state.visibleItems.chunked(2)
                    items(rows, key = { pair -> pair.joinToString("_") { it.id } }) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { item ->
                                MediaGalleryTileCard(
                                    item = item,
                                    loadThumbnail = viewModel::loadThumbnailBitmap,
                                    onPreviewClick = { viewModel.openPreview(item) },
                                    onRenameClick = { viewModel.openRenameDialog(item) },
                                    onDeleteClick = { viewModel.deleteItem(item.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(state.visibleItems, key = { it.id }) { item ->
                        MediaListRowCard(
                            item = item,
                            loadThumbnail = viewModel::loadThumbnailBitmap,
                            onPreviewClick = { viewModel.openPreview(item) },
                            onRenameClick = { viewModel.openRenameDialog(item) },
                            onDeleteClick = { viewModel.deleteItem(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMediaPlaceholder() {
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "За обраними фільтрами фотографій або документів не знайдено.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}