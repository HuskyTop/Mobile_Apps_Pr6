package com.example.task125.data.repository

import com.example.task125.data.model.FeederTelemetry
import com.example.task125.data.model.SubstationAlert
import com.example.task125.data.model.TestSuiteReportItem
import com.example.task125.data.model.VoltageHealthStatus
import kotlinx.coroutines.delay

// Repository abstraction enabling isolated mocked/fake implementations in Unit, Integration, and UI tests
interface EnergyTelemetryRepository {
    suspend fun fetchFeeders(): List<FeederTelemetry>
    suspend fun addFeeder(feeder: FeederTelemetry): List<FeederTelemetry>
    suspend fun fetchAlerts(): List<SubstationAlert>
    suspend fun acknowledgeAlert(alertId: String): List<SubstationAlert>
    fun getQaCoverageReport(): List<TestSuiteReportItem>
}

// Production implementation simulating asynchronous SCADA telemetry polling
class DefaultEnergyTelemetryRepository : EnergyTelemetryRepository {

    private val feeders = mutableListOf(
        FeederTelemetry(
            id = "FDR-101",
            name = "Фідер 1 • Промзона Північ",
            voltageKv = 331.4,
            currentAmps = 420.0,
            powerFactor = 0.96,
            activePowerKw = 231438.1,
            status = VoltageHealthStatus.NORMAL
        ),
        FeederTelemetry(
            id = "FDR-102",
            name = "Фідер 2 • СЕС Південна",
            voltageKv = 349.8,
            currentAmps = 310.0,
            powerFactor = 0.98,
            activePowerKw = 184060.2,
            status = VoltageHealthStatus.WARNING
        ),
        FeederTelemetry(
            id = "FDR-103",
            name = "Фідер 3 • Центральний вузол",
            voltageKv = 328.9,
            currentAmps = 515.0,
            powerFactor = 0.95,
            activePowerKw = 278691.5,
            status = VoltageHealthStatus.NORMAL
        )
    )

    private val alerts = mutableListOf(
        SubstationAlert(
            id = "ALT-01",
            title = "Підвищення напруги на шині 330 кВ",
            description = "Зафіксовано 349.8 кВ (+6.0% від номіналу) на Фідері 2.",
            severity = VoltageHealthStatus.WARNING,
            isAcknowledged = false
        ),
        SubstationAlert(
            id = "ALT-02",
            title = "Пікове навантаження трансформатора АТ-1",
            description = "Струм досяг 515 А у вечірній максимум споживання.",
            severity = VoltageHealthStatus.NORMAL,
            isAcknowledged = false
        )
    )

    override suspend fun fetchFeeders(): List<FeederTelemetry> {
        delay(120L)
        return feeders.toList()
    }

    override suspend fun addFeeder(feeder: FeederTelemetry): List<FeederTelemetry> {
        delay(60L)
        feeders.add(0, feeder)
        return feeders.toList()
    }

    override suspend fun fetchAlerts(): List<SubstationAlert> {
        delay(80L)
        return alerts.toList()
    }

    override suspend fun acknowledgeAlert(alertId: String): List<SubstationAlert> {
        delay(50L)
        val idx = alerts.indexOfFirst { it.id == alertId }
        if (idx != -1) {
            alerts[idx] = alerts[idx].copy(isAcknowledged = true)
        }
        return alerts.toList()
    }

    override fun getQaCoverageReport(): List<TestSuiteReportItem> {
        return listOf(
            TestSuiteReportItem(
                suiteName = "EnergyCalculationsUnitTest",
                testLayer = "Unit (JVM / JUnit 4)",
                passedCount = 12,
                totalCount = 12,
                lineCoveragePercent = 98,
                branchCoveragePercent = 94
            ),
            TestSuiteReportItem(
                suiteName = "EnergyDiagnosticsIntegrationTest",
                testLayer = "Integration (Coroutines + FakeRepo)",
                passedCount = 6,
                totalCount = 6,
                lineCoveragePercent = 91,
                branchCoveragePercent = 86
            ),
            TestSuiteReportItem(
                suiteName = "EnergyAppMultiScreenUiTest",
                testLayer = "UI (Compose Test Rule)",
                passedCount = 5,
                totalCount = 5,
                lineCoveragePercent = 87,
                branchCoveragePercent = 82
            )
        )
    }
}