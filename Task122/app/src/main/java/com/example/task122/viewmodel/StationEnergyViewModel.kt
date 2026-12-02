package com.example.task122.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.task122.data.model.CategoryEnergyBreakdown
import com.example.task122.data.model.PeriodFilterOption
import com.example.task122.data.model.RecordSortOption
import com.example.task122.data.model.SampleStationDataset
import com.example.task122.data.model.StationAnalyticsSummary
import com.example.task122.data.model.StationEnergyRecord
import com.example.task122.data.model.StationOperationalStatus
import com.example.task122.data.model.StationType
import com.example.task122.data.model.StorageFormat
import com.example.task122.data.storage.StationFileRepository
import com.example.task122.data.storage.StorageLoadResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlin.random.Random

// Form state for entering new station energy measurements
data class StationInputFormState(
    val stationName: String = "СЕС Східна-5",
    val stationType: StationType = StationType.SOLAR,
    val dateIso: String = SampleStationDataset.currentDateIso(0),
    val timeLabel: String = SampleStationDataset.currentTimeHm(),
    val powerKwInput: String = "175.5",
    val energyKwhInput: String = "526.5",
    val voltageVInput: String = "384.0",
    val status: StationOperationalStatus = StationOperationalStatus.NORMAL,
    val notes: String = "Плановий замір телеметрії"
)

// Complete reactive UI state synchronized with CSV/JSON storage, period filters, sorting, and charts
data class StationEnergyUiState(
    val activeFormat: StorageFormat = StorageFormat.JSON,
    val form: StationInputFormState = StationInputFormState(),
    val selectedPeriod: PeriodFilterOption = PeriodFilterOption.ALL,
    val selectedStationTypeFilter: StationType? = null,
    val sortOption: RecordSortOption = RecordSortOption.DATE_DESC,
    val allLoadedRecordsCount: Int = 0,
    val filteredRecords: List<StationEnergyRecord> = emptyList(),
    val analytics: StationAnalyticsSummary = StationAnalyticsSummary(),
    val selectedChartIndex: Int? = null,
    val rawFilePreview: String = "",
    val isRawPreviewVisible: Boolean = false,
    val statusBanner: String = "Завантаження даних...",
    val isErrorBanner: Boolean = false
)

// ViewModel coordinating asynchronous CSV/JSON persistence, period/type filtering, sorting, and charts
class StationEnergyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = StationFileRepository(application)

    private val _activeFormat = MutableStateFlow(StorageFormat.JSON)
    private val _form = MutableStateFlow(StationInputFormState())
    private val _selectedPeriod = MutableStateFlow(PeriodFilterOption.ALL)
    private val _selectedTypeFilter = MutableStateFlow<StationType?>(null)
    private val _sortOption = MutableStateFlow(RecordSortOption.DATE_DESC)
    private val _allRecords = MutableStateFlow<List<StationEnergyRecord>>(emptyList())
    private val _selectedChartIndex = MutableStateFlow<Int?>(null)
    private val _rawPreview = MutableStateFlow("")
    private val _isRawPreviewVisible = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow("Ініціалізація сховища...")
    private val _isErrorBanner = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            reloadFromStorage(_activeFormat.value)
        }
    }

    val uiState: StateFlow<StationEnergyUiState> = combine(
        _activeFormat,
        _form,
        _selectedPeriod,
        _selectedTypeFilter,
        _sortOption,
        _allRecords,
        _selectedChartIndex,
        _rawPreview,
        _isRawPreviewVisible,
        _statusBanner,
        _isErrorBanner
    ) { values ->
        val format = values[0] as StorageFormat
        val form = values[1] as StationInputFormState
        val period = values[2] as PeriodFilterOption
        val typeFilter = values[3] as StationType?
        val sort = values[4] as RecordSortOption
        @Suppress("UNCHECKED_CAST")
        val all = values[5] as List<StationEnergyRecord>
        val chartIdx = values[6] as Int?
        val rawText = values[7] as String
        val showRaw = values[8] as Boolean
        val banner = values[9] as String
        val isError = values[10] as Boolean

        // 1. Filter records by chosen time period and station category
        val filtered = all.filter { rec ->
            val matchesType = typeFilter == null || rec.stationType == typeFilter
            val matchesPeriod = isWithinPeriod(rec.dateIso, period)
            matchesType && matchesPeriod
        }

        // 2. Sort filtered records according to selected criteria
        val sorted = when (sort) {
            RecordSortOption.DATE_DESC -> filtered.sortedByDescending { it.dateTimeSortKey }
            RecordSortOption.DATE_ASC -> filtered.sortedBy { it.dateTimeSortKey }
            RecordSortOption.POWER_DESC -> filtered.sortedByDescending { it.powerKw }
            RecordSortOption.POWER_ASC -> filtered.sortedBy { it.powerKw }
            RecordSortOption.STATION_NAME -> filtered.sortedBy { it.stationName.lowercase(Locale.getDefault()) }
        }

        // 3. Compute analytics summary and category breakdown for charts
        val analytics = computeAnalytics(sorted)
        val validChartIndex = chartIdx?.takeIf { it in sorted.indices }
            ?: sorted.indices.maxByOrNull { sorted[it].energyKwh }

        StationEnergyUiState(
            activeFormat = format,
            form = form,
            selectedPeriod = period,
            selectedStationTypeFilter = typeFilter,
            sortOption = sort,
            allLoadedRecordsCount = all.size,
            filteredRecords = sorted,
            analytics = analytics,
            selectedChartIndex = validChartIndex,
            rawFilePreview = rawText,
            isRawPreviewVisible = showRaw,
            statusBanner = banner,
            isErrorBanner = isError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = StationEnergyUiState()
    )

    // Form field updaters
    fun onStationNameChanged(v: String) {
        _form.value = _form.value.copy(stationName = v)
    }

    fun onFormStationTypeSelected(type: StationType) {
        _form.value = _form.value.copy(stationType = type)
    }

    fun onDateChanged(v: String) {
        _form.value = _form.value.copy(dateIso = v)
    }

    fun onTimeChanged(v: String) {
        _form.value = _form.value.copy(timeLabel = v)
    }

    fun onPowerChanged(v: String) {
        _form.value = _form.value.copy(powerKwInput = v)
    }

    fun onEnergyChanged(v: String) {
        _form.value = _form.value.copy(energyKwhInput = v)
    }

    fun onVoltageChanged(v: String) {
        _form.value = _form.value.copy(voltageVInput = v)
    }

    fun onFormStatusSelected(status: StationOperationalStatus) {
        _form.value = _form.value.copy(status = status)
    }

    fun onNotesChanged(v: String) {
        _form.value = _form.value.copy(notes = v)
    }

    // Filter, sort, and file format actions
    fun onStorageFormatSelected(format: StorageFormat) {
        _activeFormat.value = format
        reloadFromStorage(format)
    }

    fun onPeriodFilterSelected(period: PeriodFilterOption) {
        _selectedPeriod.value = period
        _selectedChartIndex.value = null
    }

    fun onStationTypeFilterSelected(type: StationType?) {
        _selectedTypeFilter.value = type
        _selectedChartIndex.value = null
    }

    fun onSortOptionSelected(option: RecordSortOption) {
        _sortOption.value = option
    }

    fun onChartBarSelected(index: Int) {
        _selectedChartIndex.value = index
    }

    fun toggleRawFilePreview() {
        val next = !_isRawPreviewVisible.value
        _isRawPreviewVisible.value = next
        if (next) {
            viewModelScope.launch {
                _rawPreview.value = repository.readRawFileText(_activeFormat.value)
            }
        }
    }

    fun reloadCurrentFormat() {
        reloadFromStorage(_activeFormat.value)
    }

    // Validates form input, appends record, serializes to CSV & JSON, and updates StateFlow UI
    fun submitNewRecord() {
        val f = _form.value
        val cleanName = f.stationName.trim()
        if (cleanName.isEmpty()) {
            setBanner("Помилка валідації: введіть назву енергетичної станції.", isError = true)
            return
        }

        val cleanDate = f.dateIso.trim()
        if (!Regex("""^\d{4}-\d{2}-\d{2}$""").matches(cleanDate)) {
            setBanner("Помилка формату дати: використовуйте РРРР-ММ-ДД (напр. 2026-12-01).", isError = true)
            return
        }

        val cleanTime = f.timeLabel.trim()
        if (!Regex("""^\d{2}:\d{2}$""").matches(cleanTime)) {
            setBanner("Помилка формату часу: використовуйте ГГ:ХХ (напр. 14:30).", isError = true)
            return
        }

        val power = f.powerKwInput.replace(',', '.').toDoubleOrNull()
        val energy = f.energyKwhInput.replace(',', '.').toDoubleOrNull()
        val voltage = f.voltageVInput.replace(',', '.').toDoubleOrNull()

        if (power == null || power <= 0.0 || energy == null || energy <= 0.0 || voltage == null || voltage <= 0.0) {
            setBanner("Помилка чисел: потужність, енергія та напруга мають бути > 0.", isError = true)
            return
        }

        val newRecord = StationEnergyRecord(
            id = "ST-${Random.nextInt(200, 999)}",
            stationName = cleanName,
            stationType = f.stationType,
            dateIso = cleanDate,
            timeLabel = cleanTime,
            powerKw = (power * 100.0).roundToInt() / 100.0,
            energyKwh = (energy * 100.0).roundToInt() / 100.0,
            voltageV = (voltage * 10.0).roundToInt() / 10.0,
            status = f.status,
            notes = f.notes.trim().ifEmpty { "Без приміток" }
        )

        val updatedList = listOf(newRecord) + _allRecords.value
        persistAndRefresh(
            updatedRecords = updatedList,
            successPrefix = "Запис ${newRecord.id} (${newRecord.stationName}) збережено у CSV та JSON."
        )
    }

    fun deleteRecord(id: String) {
        val updatedList = _allRecords.value.filterNot { it.id == id }
        persistAndRefresh(
            updatedRecords = updatedList,
            successPrefix = "Запис $id видалено, файли CSV та JSON оновлено."
        )
    }

    fun resetDatasetToDefaults() {
        viewModelScope.launch {
            when (val res = repository.resetToDefaultDataset()) {
                is StorageLoadResult.Success -> {
                    _allRecords.value = res.records
                    _rawPreview.value = res.rawFileContent
                    setBanner(res.infoMessage, isError = false)
                }

                is StorageLoadResult.Failure -> {
                    setBanner(res.errorMessage, isError = true)
                }
            }
        }
    }

    private fun persistAndRefresh(updatedRecords: List<StationEnergyRecord>, successPrefix: String) {
        viewModelScope.launch {
            val saveResult = repository.saveAllToBothFormats(updatedRecords)
            saveResult.fold(
                onSuccess = {
                    reloadFromStorage(_activeFormat.value, overrideBanner = successPrefix)
                },
                onFailure = { err ->
                    setBanner(err.message ?: "Помилка збереження у файл.", isError = true)
                }
            )
        }
    }

    private fun reloadFromStorage(format: StorageFormat, overrideBanner: String? = null) {
        viewModelScope.launch {
            when (val result = repository.loadRecords(format)) {
                is StorageLoadResult.Success -> {
                    _allRecords.value = result.records
                    _rawPreview.value = result.rawFileContent
                    setBanner(overrideBanner ?: result.infoMessage, isError = false)
                }

                is StorageLoadResult.Failure -> {
                    _rawPreview.value = result.rawFileContent
                    setBanner(result.errorMessage, isError = true)
                }
            }
        }
    }

    private fun setBanner(message: String, isError: Boolean) {
        _statusBanner.value = message
        _isErrorBanner.value = isError
    }

    private fun isWithinPeriod(dateIso: String, period: PeriodFilterOption): Boolean {
        val maxDays = period.maxDaysBack ?: return true
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val recordDate = sdf.parse(dateIso) ?: return true
            val todayStr = SampleStationDataset.currentDateIso(0)
            val todayDate = sdf.parse(todayStr) ?: return true
            val diffMs = todayDate.time - recordDate.time
            val diffDays = TimeUnit.MILLISECONDS.toDays(diffMs)
            diffDays in 0..maxDays.toLong()
        } catch (_: Exception) {
            true
        }
    }

    private fun computeAnalytics(records: List<StationEnergyRecord>): StationAnalyticsSummary {
        if (records.isEmpty()) {
            return StationAnalyticsSummary()
        }

        val totalEnergy = records.sumOf { it.energyKwh }
        val avgPower = records.map { it.powerKw }.average()
        val peakRecord = records.maxByOrNull { it.powerKw }

        val breakdown = StationType.entries.map { type ->
            val matching = records.filter { it.stationType == type }
            val sumType = matching.sumOf { it.energyKwh }
            val share = if (totalEnergy > 0.0) ((sumType / totalEnergy) * 1000.0).roundToInt() / 10f else 0f
            CategoryEnergyBreakdown(
                stationType = type,
                totalEnergyKwh = (sumType * 10.0).roundToInt() / 10.0,
                sharePercent = share,
                recordsCount = matching.size
            )
        }

        return StationAnalyticsSummary(
            recordCount = records.size,
            totalEnergyKwh = (totalEnergy * 10.0).roundToInt() / 10.0,
            averagePowerKw = (avgPower * 10.0).roundToInt() / 10.0,
            peakPowerKw = peakRecord?.powerKw ?: 0.0,
            peakStationLabel = peakRecord?.stationName ?: "—",
            categoryTotals = breakdown
        )
    }
}