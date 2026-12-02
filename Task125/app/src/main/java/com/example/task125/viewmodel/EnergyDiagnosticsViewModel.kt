package com.example.task125.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.task125.data.model.AppScreenTab
import com.example.task125.data.model.FeederTelemetry
import com.example.task125.data.model.SubstationAlert
import com.example.task125.data.model.TestSuiteReportItem
import com.example.task125.data.repository.DefaultEnergyTelemetryRepository
import com.example.task125.data.repository.EnergyTelemetryRepository
import com.example.task125.domain.EnergyCalculations
import com.example.task125.domain.TelemetryValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

// Complete reactive state across all three screens of the Energy Diagnostics app
data class EnergyDiagnosticsUiState(
    val selectedTab: AppScreenTab = AppScreenTab.MONITORING,
    val feeders: List<FeederTelemetry> = emptyList(),
    val alerts: List<SubstationAlert> = emptyList(),
    val qaSuites: List<TestSuiteReportItem> = emptyList(),
    val feederNameInput: String = "Фідер 4 • ВЕС Приморська",
    val voltageInput: String = "332.0",
    val currentInput: String = "380.0",
    val powerFactorInput: String = "0.97",
    val lastCalculatedPowerKw: Double = 211938.28,
    val isLoading: Boolean = false,
    val statusMessage: String = "Ініціалізація телеметрії підстанції...",
    val isError: Boolean = false
) {
    val unacknowledgedAlertsCount: Int
        get() = alerts.count { !it.isAcknowledged }

    val overallLineCoveragePercent: Int
        get() = if (qaSuites.isEmpty()) 0 else qaSuites.map { it.lineCoveragePercent }.average().toInt()
}

// ViewModel supporting constructor injection of mocked/fake repositories for isolated testing
class EnergyDiagnosticsViewModel @JvmOverloads constructor(
    private val repository: EnergyTelemetryRepository = DefaultEnergyTelemetryRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        EnergyDiagnosticsUiState(qaSuites = repository.getQaCoverageReport())
    )
    val uiState: StateFlow<EnergyDiagnosticsUiState> = _uiState.asStateFlow()

    init {
        refreshAllDataAsync()
    }

    fun selectTab(tab: AppScreenTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onFeederNameChanged(value: String) {
        _uiState.update { it.copy(feederNameInput = value) }
    }

    fun onVoltageChanged(value: String) {
        _uiState.update { it.copy(voltageInput = value) }
    }

    fun onCurrentChanged(value: String) {
        _uiState.update { it.copy(currentInput = value) }
    }

    fun onPowerFactorChanged(value: String) {
        _uiState.update { it.copy(powerFactorInput = value) }
    }

    // Asynchronously loads feeders and diagnostic alerts from the repository
    fun refreshAllDataAsync() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    isError = false,
                    statusMessage = "Асинхронне опитування датчиків SCADA..."
                )
            }
            try {
                val loadedFeeders = repository.fetchFeeders()
                val loadedAlerts = repository.fetchAlerts()
                _uiState.update {
                    it.copy(
                        feeders = loadedFeeders,
                        alerts = loadedAlerts,
                        isLoading = false,
                        isError = false,
                        statusMessage = "Оновлено: ${loadedFeeders.size} фідерів, ${loadedAlerts.size} подій"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isError = true,
                        statusMessage = "Помилка синхронізації: ${e.message ?: "Невідомий збій"}"
                    )
                }
            }
        }
    }

    // Validates form input, computes active power & voltage status, and adds feeder asynchronously
    fun calculateAndAddFeeder() {
        val current = _uiState.value
        val validation = EnergyCalculations.validateTelemetryInput(
            name = current.feederNameInput,
            voltageText = current.voltageInput,
            currentText = current.currentInput,
            powerFactorText = current.powerFactorInput
        )

        when (validation) {
            is TelemetryValidationResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        isError = true,
                        statusMessage = validation.errorMessage
                    )
                }
            }

            is TelemetryValidationResult.Valid -> {
                val powerKw = EnergyCalculations.calculateActivePowerKw(
                    voltageKv = validation.voltageKv,
                    currentAmps = validation.currentAmps,
                    powerFactor = validation.powerFactor
                )
                val status = EnergyCalculations.evaluateVoltageStatus(validation.voltageKv)
                val newFeeder = FeederTelemetry(
                    id = "FDR-${UUID.randomUUID().toString().take(4).uppercase()}",
                    name = validation.feederName,
                    voltageKv = validation.voltageKv,
                    currentAmps = validation.currentAmps,
                    powerFactor = validation.powerFactor,
                    activePowerKw = powerKw,
                    status = status
                )

                viewModelScope.launch {
                    try {
                        val updatedList = repository.addFeeder(newFeeder)
                        _uiState.update {
                            it.copy(
                                feeders = updatedList,
                                lastCalculatedPowerKw = powerKw,
                                isError = false,
                                statusMessage = String.format(
                                    Locale.US,
                                    "Додано «%s»: P = %.2f кВт (%s)",
                                    newFeeder.name,
                                    powerKw,
                                    status.label
                                )
                            )
                        }
                    } catch (e: Exception) {
                        _uiState.update {
                            it.copy(
                                isError = true,
                                statusMessage = "Не вдалося зберегти фідер: ${e.message}"
                            )
                        }
                    }
                }
            }
        }
    }

    fun acknowledgeAlert(alertId: String) {
        viewModelScope.launch {
            try {
                val updatedAlerts = repository.acknowledgeAlert(alertId)
                _uiState.update {
                    it.copy(
                        alerts = updatedAlerts,
                        isError = false,
                        statusMessage = "Подію $alertId підтверджено оператором"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isError = true,
                        statusMessage = "Помилка підтвердження події: ${e.message}"
                    )
                }
            }
        }
    }
}