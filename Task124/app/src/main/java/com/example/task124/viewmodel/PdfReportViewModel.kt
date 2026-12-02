package com.example.task124.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.task124.data.model.FacilityCategory
import com.example.task124.data.model.FacilityMeasurementRow
import com.example.task124.data.model.GeneratedPdfReportInfo
import com.example.task124.data.model.MeasurementStatus
import com.example.task124.data.model.PdfReportPresets
import com.example.task124.data.model.PdfReportUserConfig
import com.example.task124.data.pdf.MultiPagePdfReportGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

// Input state for adding a custom telemetry row into the dynamic PDF table
data class NewMeasurementRowForm(
    val labelInput: String = "20:00 • Вечірній пік",
    val powerKwInput: String = "265.0",
    val energyKwhInput: String = "530.0",
    val voltageKvInput: String = "35.4",
    val loadPercentInput: String = "84",
    val status: MeasurementStatus = MeasurementStatus.HIGH_LOAD
)

// Complete reactive state for Multi-Page PDF Report Builder & In-App Previewer
data class PdfReportUiState(
    val config: PdfReportUserConfig = PdfReportUserConfig(),
    val measurementRows: List<FacilityMeasurementRow> = emptyList(),
    val rowForm: NewMeasurementRowForm = NewMeasurementRowForm(),
    val totalEnergyKwh: Double = 0.0,
    val averagePowerKw: Double = 0.0,
    val peakPowerKw: Double = 0.0,
    val savedReports: List<GeneratedPdfReportInfo> = emptyList(),
    val activePreviewReport: GeneratedPdfReportInfo? = null,
    val previewPageIndex: Int = 0,
    val isGenerating: Boolean = false,
    val statusBanner: String = "Заповніть параметри або додайте рядки та натисніть «Створити PDF-звіт»",
    val isErrorBanner: Boolean = false
)

// ViewModel coordinating user input, dynamic table rows, asynchronous PDF generation, and preview
class PdfReportViewModel(application: Application) : AndroidViewModel(application) {

    private val pdfGenerator = MultiPagePdfReportGenerator(application)

    private val initialPreset = PdfReportPresets.presetForCategory(FacilityCategory.SOLAR)
    private val _config = MutableStateFlow(initialPreset.first)
    private val _rows = MutableStateFlow(initialPreset.second)
    private val _rowForm = MutableStateFlow(NewMeasurementRowForm())
    private val _savedReports = MutableStateFlow<List<GeneratedPdfReportInfo>>(emptyList())
    private val _activePreview = MutableStateFlow<GeneratedPdfReportInfo?>(null)
    private val _previewPageIdx = MutableStateFlow(0)
    private val _isGenerating = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow("Готово до генерації багатосторінкового PDF-звіту")
    private val _isErrorBanner = MutableStateFlow(false)

    init {
        viewModelScope.launch {
            val existing = pdfGenerator.loadSavedReports()
            if (existing.isEmpty()) {
                // Generate an initial sample report on first launch so user can immediately preview it
                val result = pdfGenerator.generateAndSaveReport(_config.value, _rows.value)
                result.onSuccess { created ->
                    _savedReports.value = listOf(created)
                    _statusBanner.value = "Створено демонстраційний звіт (${created.pageCount} стор.)"
                }
            } else {
                _savedReports.value = existing
                _statusBanner.value = "Знайдено ${existing.size} збережених PDF-звітів у сховищі"
            }
        }
    }

    val uiState: StateFlow<PdfReportUiState> = combine(
        _config,
        _rows,
        _rowForm,
        _savedReports,
        _activePreview,
        _previewPageIdx,
        _isGenerating,
        _statusBanner,
        _isErrorBanner
    ) { values ->
        val cfg = values[0] as PdfReportUserConfig
        @Suppress("UNCHECKED_CAST")
        val rowsList = values[1] as List<FacilityMeasurementRow>
        val form = values[2] as NewMeasurementRowForm
        @Suppress("UNCHECKED_CAST")
        val reports = values[3] as List<GeneratedPdfReportInfo>
        val preview = values[4] as GeneratedPdfReportInfo?
        val pageIdx = values[5] as Int
        val generating = values[6] as Boolean
        val banner = values[7] as String
        val isError = values[8] as Boolean

        val totalEnergy = ((rowsList.sumOf { it.energyKwh }) * 10.0).roundToInt() / 10.0
        val avgPower = if (rowsList.isEmpty()) 0.0 else ((rowsList.map { it.powerKw }.average()) * 10.0).roundToInt() / 10.0
        val peakPower = rowsList.maxOfOrNull { it.powerKw } ?: 0.0

        PdfReportUiState(
            config = cfg,
            measurementRows = rowsList,
            rowForm = form,
            totalEnergyKwh = totalEnergy,
            averagePowerKw = avgPower,
            peakPowerKw = peakPower,
            savedReports = reports,
            activePreviewReport = preview,
            previewPageIndex = pageIdx,
            isGenerating = generating,
            statusBanner = banner,
            isErrorBanner = isError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PdfReportUiState()
    )

    // Metadata configuration updates
    fun onReportTitleChanged(v: String) {
        _config.value = _config.value.copy(reportTitle = v)
    }

    fun onFacilityNameChanged(v: String) {
        _config.value = _config.value.copy(facilityName = v)
    }

    fun onCategorySelected(category: FacilityCategory) {
        _config.value = _config.value.copy(category = category)
    }

    fun onEngineerNameChanged(v: String) {
        _config.value = _config.value.copy(engineerName = v)
    }

    fun onPeriodChanged(v: String) {
        _config.value = _config.value.copy(reportingPeriod = v)
    }

    fun onNotesChanged(v: String) {
        _config.value = _config.value.copy(explanatoryNotes = v)
    }

    fun onToggleIncludeCharts(include: Boolean) {
        _config.value = _config.value.copy(includeChartsSection = include)
    }

    // Loads preset configuration and dynamic rows for a selected facility category
    fun loadPresetForCategory(category: FacilityCategory) {
        val (presetConfig, presetRows) = PdfReportPresets.presetForCategory(category)
        _config.value = presetConfig
        _rows.value = presetRows
        setBanner("Завантажено шаблон даних для: ${category.title}", isError = false)
    }

    // New telemetry row form updates
    fun onNewRowLabelChanged(v: String) {
        _rowForm.value = _rowForm.value.copy(labelInput = v)
    }

    fun onNewRowPowerChanged(v: String) {
        _rowForm.value = _rowForm.value.copy(powerKwInput = v)
    }

    fun onNewRowEnergyChanged(v: String) {
        _rowForm.value = _rowForm.value.copy(energyKwhInput = v)
    }

    fun onNewRowVoltageChanged(v: String) {
        _rowForm.value = _rowForm.value.copy(voltageKvInput = v)
    }

    fun onNewRowLoadChanged(v: String) {
        _rowForm.value = _rowForm.value.copy(loadPercentInput = v)
    }

    fun onNewRowStatusSelected(status: MeasurementStatus) {
        _rowForm.value = _rowForm.value.copy(status = status)
    }

    fun addMeasurementRow() {
        val f = _rowForm.value
        val label = f.labelInput.trim()
        if (label.isEmpty()) {
            setBanner("Введіть назву зони або часову мітку для нового рядка.", isError = true)
            return
        }
        val power = f.powerKwInput.replace(',', '.').toDoubleOrNull()
        val energy = f.energyKwhInput.replace(',', '.').toDoubleOrNull()
        val voltage = f.voltageKvInput.replace(',', '.').toDoubleOrNull()
        val load = f.loadPercentInput.toIntOrNull()

        if (power == null || power <= 0.0 || energy == null || energy <= 0.0 || voltage == null || voltage <= 0.0) {
            setBanner("Потужність, енергія та напруга мають бути додатними числами.", isError = true)
            return
        }
        if (load == null || load !in 0..150) {
            setBanner("Завантаження має бути цілим числом від 0 до 150%.", isError = true)
            return
        }

        val newItem = FacilityMeasurementRow(
            id = UUID.randomUUID().toString().take(8),
            zoneOrTimeLabel = label,
            powerKw = (power * 10.0).roundToInt() / 10.0,
            energyKwh = (energy * 10.0).roundToInt() / 10.0,
            voltageKv = (voltage * 100.0).roundToInt() / 100.0,
            loadPercent = load,
            status = f.status
        )
        _rows.value = _rows.value + newItem
        setBanner("Додано рядок «$label» до таблиці звіту (усього: ${_rows.value.size}).", isError = false)
    }

    fun removeMeasurementRow(rowId: String) {
        if (_rows.value.size <= 1) {
            setBanner("У таблиці звіту має залишатися щонайменше один рядок даних.", isError = true)
            return
        }
        _rows.value = _rows.value.filterNot { it.id == rowId }
    }

    // Triggers asynchronous multi-page PDF generation and opens interactive preview on completion
    fun generateMultiPagePdfReport() {
        val cfg = _config.value
        val currentRows = _rows.value

        if (cfg.reportTitle.trim().isEmpty() || cfg.facilityName.trim().isEmpty()) {
            setBanner("Заповніть назву звіту та найменування енергетичного об'єкта.", isError = true)
            return
        }
        if (currentRows.isEmpty()) {
            setBanner("Додайте хоча б один рядок вимірювань для формування таблиці.", isError = true)
            return
        }

        viewModelScope.launch {
            _isGenerating.value = true
            setBanner("Асинхронне формування багатосторінкового PDF...", isError = false)

            val result = pdfGenerator.generateAndSaveReport(cfg, currentRows)
            _isGenerating.value = false

            result.fold(
                onSuccess = { created ->
                    _savedReports.value = listOf(created) + _savedReports.value.filterNot { it.id == created.id }
                    _previewPageIdx.value = 0
                    _activePreview.value = created
                    setBanner(
                        String.format(
                            Locale.US,
                            "Звіт збережено: %s (%d стор., %s)",
                            created.fileName,
                            created.pageCount,
                            created.formattedSize
                        ),
                        isError = false
                    )
                },
                onFailure = { err ->
                    setBanner(err.message ?: "Помилка генерації PDF-документа.", isError = true)
                }
            )
        }
    }

    fun openReportPreview(report: GeneratedPdfReportInfo) {
        _previewPageIdx.value = 0
        _activePreview.value = report
    }

    fun changePreviewPage(newPageIndex: Int) {
        val active = _activePreview.value ?: return
        val clamped = newPageIndex.coerceIn(0, (active.pageCount - 1).coerceAtLeast(0))
        _previewPageIdx.value = clamped
    }

    fun closePreview() {
        _activePreview.value = null
    }

    fun deleteSavedReport(reportId: String) {
        viewModelScope.launch {
            val remaining = pdfGenerator.deleteReport(reportId)
            _savedReports.value = remaining
            if (_activePreview.value?.id == reportId) {
                _activePreview.value = null
            }
            setBanner("PDF-звіт видалено зі внутрішнього сховища.", isError = false)
        }
    }

    suspend fun loadPreviewBitmap(fileName: String, pageIndex: Int): Bitmap? {
        return pdfGenerator.renderPageForPreview(fileName, pageIndex).first
    }

    private fun setBanner(msg: String, isError: Boolean) {
        _statusBanner.value = msg
        _isErrorBanner.value = isError
    }
}