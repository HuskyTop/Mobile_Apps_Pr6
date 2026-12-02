package com.example.task123.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.task123.data.model.EnergyFacility
import com.example.task123.data.model.EnergyMediaItem
import com.example.task123.data.model.EnergyMediaType
import com.example.task123.data.model.MediaLayoutMode
import com.example.task123.data.model.MediaPreviewState
import com.example.task123.data.model.MediaSortOption
import com.example.task123.data.repository.EnergyMediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale

// Complete reactive UI state for Energy Facility Photo & Document Gallery/List Manager
data class EnergyMediaUiState(
    val selectedUploadFacility: EnergyFacility = EnergyFacility.SOLAR_SOUTH,
    val filterFacility: EnergyFacility? = null,
    val filterMediaType: EnergyMediaType? = null,
    val sortOption: MediaSortOption = MediaSortOption.DATE_DESC,
    val layoutMode: MediaLayoutMode = MediaLayoutMode.GALLERY,
    val totalCount: Int = 0,
    val visibleItems: List<EnergyMediaItem> = emptyList(),
    val previewState: MediaPreviewState? = null,
    val renamingItem: EnergyMediaItem? = null,
    val cacheStatsText: String = "",
    val statusMessage: String = "Готово до завантаження фото та документів"
)

// ViewModel managing media uploads, LRU caching, renaming, filtering, sorting, and in-app previews
class EnergyMediaViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = EnergyMediaRepository(application)

    private val _selectedUploadFacility = MutableStateFlow(EnergyFacility.SOLAR_SOUTH)
    private val _filterFacility = MutableStateFlow<EnergyFacility?>(null)
    private val _filterMediaType = MutableStateFlow<EnergyMediaType?>(null)
    private val _sortOption = MutableStateFlow(MediaSortOption.DATE_DESC)
    private val _layoutMode = MutableStateFlow(MediaLayoutMode.GALLERY)
    private val _allItems = MutableStateFlow<List<EnergyMediaItem>>(emptyList())
    private val _previewState = MutableStateFlow<MediaPreviewState?>(null)
    private val _renamingItem = MutableStateFlow<EnergyMediaItem?>(null)
    private val _statusMessage = MutableStateFlow("Завантаження медіатеки...")
    private val _cacheTick = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            val loaded = repository.ensureInitialized()
            _allItems.value = loaded
            _statusMessage.value = "Завантажено ${loaded.size} файлів енергетичних об'єктів"
        }
    }

    val uiState: StateFlow<EnergyMediaUiState> = combine(
        _selectedUploadFacility,
        _filterFacility,
        _filterMediaType,
        _sortOption,
        _layoutMode,
        _allItems,
        _previewState,
        _renamingItem,
        _statusMessage,
        _cacheTick
    ) { values ->
        val uploadFacility = values[0] as EnergyFacility
        val facilityFilter = values[1] as EnergyFacility?
        val typeFilter = values[2] as EnergyMediaType?
        val sort = values[3] as MediaSortOption
        val layout = values[4] as MediaLayoutMode
        @Suppress("UNCHECKED_CAST")
        val all = values[5] as List<EnergyMediaItem>
        val preview = values[6] as MediaPreviewState?
        val renaming = values[7] as EnergyMediaItem?
        val status = values[8] as String

        val filtered = all.filter { item ->
            val matchesFacility = facilityFilter == null || item.facility == facilityFilter
            val matchesType = typeFilter == null || item.mediaType == typeFilter
            matchesFacility && matchesType
        }

        val sorted = when (sort) {
            MediaSortOption.DATE_DESC -> filtered.sortedByDescending { it.addedTimestampMs }
            MediaSortOption.DATE_ASC -> filtered.sortedBy { it.addedTimestampMs }
            MediaSortOption.TYPE -> filtered.sortedWith(
                compareBy<EnergyMediaItem> { it.mediaType.ordinal }
                    .thenByDescending { it.addedTimestampMs }
            )
            MediaSortOption.NAME_ASC -> filtered.sortedBy {
                it.displayTitle.lowercase(Locale.getDefault())
            }
            MediaSortOption.SIZE_DESC -> filtered.sortedByDescending { it.fileSizeBytes }
        }

        EnergyMediaUiState(
            selectedUploadFacility = uploadFacility,
            filterFacility = facilityFilter,
            filterMediaType = typeFilter,
            sortOption = sort,
            layoutMode = layout,
            totalCount = all.size,
            visibleItems = sorted,
            previewState = preview,
            renamingItem = renaming,
            cacheStatsText = repository.cache.getCacheStatsSummary(),
            statusMessage = status
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = EnergyMediaUiState()
    )

    fun onUploadFacilitySelected(facility: EnergyFacility) {
        _selectedUploadFacility.value = facility
    }

    fun onFacilityFilterSelected(facility: EnergyFacility?) {
        _filterFacility.value = facility
    }

    fun onMediaTypeFilterSelected(type: EnergyMediaType?) {
        _filterMediaType.value = type
    }

    fun onSortOptionSelected(option: MediaSortOption) {
        _sortOption.value = option
    }

    fun onLayoutModeSelected(mode: MediaLayoutMode) {
        _layoutMode.value = mode
    }

    // Handles file URI returned by system OpenDocument picker (Photo, PDF, DOCX)
    fun onFilePickedFromDevice(uri: Uri?) {
        if (uri == null) return
        val facility = _selectedUploadFacility.value
        viewModelScope.launch {
            _statusMessage.value = "Оптимізація та збереження файлу..."
            val result = repository.importFromUri(uri, facility)
            result.fold(
                onSuccess = { item ->
                    _allItems.value = listOf(item) + _allItems.value
                    _cacheTick.value++
                    _statusMessage.value = "Додано «${item.displayTitle}» до ${facility.shortTitle}"
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Помилка завантаження файлу"
                }
            )
        }
    }

    // Generates a sample Photo, PDF, or DOCX for quick testing on emulator
    fun onGenerateSampleFile(type: EnergyMediaType) {
        val facility = _selectedUploadFacility.value
        viewModelScope.launch {
            val result = repository.generateSampleAsset(type, facility)
            result.fold(
                onSuccess = { item ->
                    _allItems.value = listOf(item) + _allItems.value
                    _cacheTick.value++
                    _statusMessage.value = "Створено ${type.badgeLabel} для ${facility.shortTitle}"
                },
                onFailure = { err ->
                    _statusMessage.value = err.message ?: "Помилка створення файлу"
                }
            )
        }
    }

    // Rename dialog lifecycle
    fun openRenameDialog(item: EnergyMediaItem) {
        _renamingItem.value = item
    }

    fun dismissRenameDialog() {
        _renamingItem.value = null
    }

    fun confirmRename(itemId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val updated = repository.renameMediaItem(itemId, trimmed)
            _allItems.value = updated
            _renamingItem.value = null
            _statusMessage.value = "Назву файлу змінено на «$trimmed»"
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            val remaining = repository.deleteMediaItem(itemId)
            _allItems.value = remaining
            _cacheTick.value++
            _statusMessage.value = "Файл видалено зі сховища та кешу"
        }
    }

    // Opens interactive in-app preview for Photo, PDF, or DOCX
    fun openPreview(item: EnergyMediaItem) {
        viewModelScope.launch {
            _previewState.value = MediaPreviewState(item = item, isLoading = true)
            when (item.mediaType) {
                EnergyMediaType.PHOTO -> {
                    _previewState.value = MediaPreviewState(item = item, isLoading = false)
                }

                EnergyMediaType.PDF -> {
                    val (_, totalPages) = repository.loadPdfPage(item, pageIndex = 0)
                    _cacheTick.value++
                    _previewState.value = MediaPreviewState(
                        item = item,
                        currentPageIndex = 0,
                        totalPages = totalPages.coerceAtLeast(1),
                        isLoading = false
                    )
                }

                EnergyMediaType.DOCX -> {
                    val text = repository.loadDocxContent(item)
                    _cacheTick.value++
                    _previewState.value = MediaPreviewState(
                        item = item,
                        docxExtractedText = text,
                        isLoading = false
                    )
                }
            }
        }
    }

    fun changePdfPreviewPage(newPageIndex: Int) {
        val current = _previewState.value ?: return
        if (current.item.mediaType != EnergyMediaType.PDF) return
        val clamped = newPageIndex.coerceIn(0, (current.totalPages - 1).coerceAtLeast(0))
        _previewState.value = current.copy(currentPageIndex = clamped)
        _cacheTick.value++
    }

    fun closePreview() {
        _previewState.value = null
    }

    suspend fun loadThumbnailBitmap(item: EnergyMediaItem): Bitmap? {
        val bmp = repository.loadOptimizedBitmap(item, isThumbnail = true)
        _cacheTick.value++
        return bmp
    }

    suspend fun loadFullPhotoBitmap(item: EnergyMediaItem): Bitmap? {
        val bmp = repository.loadOptimizedBitmap(item, isThumbnail = false)
        _cacheTick.value++
        return bmp
    }

    suspend fun loadPdfPageBitmap(item: EnergyMediaItem, pageIndex: Int): Bitmap? {
        val (bmp, _) = repository.loadPdfPage(item, pageIndex)
        _cacheTick.value++
        return bmp
    }
}