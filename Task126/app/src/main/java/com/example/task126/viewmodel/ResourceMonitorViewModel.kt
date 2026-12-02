package com.example.task126.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.task126.data.model.AppThemeMode
import com.example.task126.data.model.DeviceResourceSnapshot
import com.example.task126.data.model.ResourceHistoryPoint
import com.example.task126.data.model.SamplingIntervalOption
import com.example.task126.data.monitor.SystemResourceCollector
import com.example.task126.data.preferences.ThemePreferencesRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

// Complete reactive UI state for real-time resource monitoring, charts, and theme persistence
data class ResourceMonitorUiState(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val samplingInterval: SamplingIntervalOption = SamplingIntervalOption.NORMAL,
    val isMonitoringActive: Boolean = true,
    val isStressLoadEnabled: Boolean = false,
    val currentSnapshot: DeviceResourceSnapshot = DeviceResourceSnapshot(),
    val history: List<ResourceHistoryPoint> = emptyList(),
    val selectedHistoryIndex: Int? = null
)

// ViewModel orchestrating background polling coroutines, history buffer, and theme persistence
class ResourceMonitorViewModel(application: Application) : AndroidViewModel(application) {

    private val collector = SystemResourceCollector(application)
    private val themePrefs = ThemePreferencesRepository(application)

    private val _uiState = MutableStateFlow(
        ResourceMonitorUiState(
            themeMode = themePrefs.loadThemeMode(),
            samplingInterval = themePrefs.loadSamplingInterval()
        )
    )
    val uiState: StateFlow<ResourceMonitorUiState> = _uiState.asStateFlow()

    init {
        startMonitoringLoop()
    }

    // Continuous non-blocking coroutine loop sampling device resources on background dispatcher
    private fun startMonitoringLoop() {
        viewModelScope.launch {
            // Immediate initial sample so UI renders real metrics without waiting for first delay
            sampleOnceInternal()

            while (isActive) {
                val intervalMs = _uiState.value.samplingInterval.delayMs
                delay(intervalMs)
                if (_uiState.value.isMonitoringActive) {
                    sampleOnceInternal()
                }
            }
        }
    }

    private suspend fun sampleOnceInternal() {
        val stress = _uiState.value.isStressLoadEnabled
        val snapshot = collector.collectSnapshot(isStressBoostEnabled = stress)

        val newPoint = ResourceHistoryPoint(
            timeLabel = snapshot.formattedTime,
            cpuPercent = snapshot.cpuLoadPercent,
            ramPercent = snapshot.ramUsagePercent,
            networkPercent = snapshot.networkActivityPercent,
            networkKbps = snapshot.totalNetworkKbps
        )

        _uiState.update { state ->
            val updatedHistory = (state.history + newPoint).takeLast(20)
            val validSelection = state.selectedHistoryIndex?.takeIf { it in updatedHistory.indices }
            state.copy(
                currentSnapshot = snapshot,
                history = updatedHistory,
                selectedHistoryIndex = validSelection
            )
        }
    }

    // Updates theme mode dynamically and persists user choice in SharedPreferences
    fun onThemeModeSelected(mode: AppThemeMode) {
        themePrefs.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    // Updates polling frequency and saves preference
    fun onSamplingIntervalSelected(option: SamplingIntervalOption) {
        themePrefs.saveSamplingInterval(option)
        _uiState.update { it.copy(samplingInterval = option) }
    }

    fun onToggleMonitoringActive() {
        _uiState.update { it.copy(isMonitoringActive = !it.isMonitoringActive) }
    }

    fun onToggleStressLoad() {
        _uiState.update { it.copy(isStressLoadEnabled = !it.isStressLoadEnabled) }
        viewModelScope.launch {
            sampleOnceInternal()
        }
    }

    fun onManualRefreshNow() {
        viewModelScope.launch {
            sampleOnceInternal()
        }
    }

    fun onHistoryPointSelected(index: Int) {
        _uiState.update { it.copy(selectedHistoryIndex = index) }
    }

    fun onClearHistory() {
        _uiState.update { it.copy(history = emptyList(), selectedHistoryIndex = null) }
    }
}