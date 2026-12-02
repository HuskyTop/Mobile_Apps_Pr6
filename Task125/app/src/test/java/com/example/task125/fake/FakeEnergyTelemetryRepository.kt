package com.example.task125.fake

import com.example.task125.data.model.FeederTelemetry
import com.example.task125.data.model.SubstationAlert
import com.example.task125.data.model.TestSuiteReportItem
import com.example.task125.data.model.VoltageHealthStatus
import com.example.task125.data.repository.EnergyTelemetryRepository
import kotlinx.coroutines.delay

// Controllable mocked/fake repository for isolated integration tests with simulated latency & failures
class FakeEnergyTelemetryRepository(
    var simulatedDelayMs: Long = 0L,
    var shouldThrowOnFetch: Boolean = false
) : EnergyTelemetryRepository {

    val storedFeeders = mutableListOf(
        FeederTelemetry(
            id = "MOCK-01",
            name = "Тестовий фідер Альфа",
            voltageKv = 330.0,
            currentAmps = 200.0,
            powerFactor = 1.0,
            activePowerKw = 114315.35,
            status = VoltageHealthStatus.NORMAL
        )
    )

    val storedAlerts = mutableListOf(
        SubstationAlert(
            id = "MOCK-ALT-1",
            title = "Тестове попередження шини",
            description = "Перевірка асинхронної обробки тривог",
            severity = VoltageHealthStatus.WARNING,
            isAcknowledged = false
        )
    )

    var fetchCallCount = 0
        private set

    override suspend fun fetchFeeders(): List<FeederTelemetry> {
        fetchCallCount++
        if (simulatedDelayMs > 0L) delay(simulatedDelayMs)
        if (shouldThrowOnFetch) {
            throw IllegalStateException("Втрата зв'язку з контролером SCADA")
        }
        return storedFeeders.toList()
    }

    override suspend fun addFeeder(feeder: FeederTelemetry): List<FeederTelemetry> {
        if (simulatedDelayMs > 0L) delay(simulatedDelayMs)
        storedFeeders.add(0, feeder)
        return storedFeeders.toList()
    }

    override suspend fun fetchAlerts(): List<SubstationAlert> {
        if (simulatedDelayMs > 0L) delay(simulatedDelayMs)
        if (shouldThrowOnFetch) {
            throw IllegalStateException("Помилка читання журналу подій")
        }
        return storedAlerts.toList()
    }

    override suspend fun acknowledgeAlert(alertId: String): List<SubstationAlert> {
        val index = storedAlerts.indexOfFirst { it.id == alertId }
        if (index != -1) {
            storedAlerts[index] = storedAlerts[index].copy(isAcknowledged = true)
        }
        return storedAlerts.toList()
    }

    override fun getQaCoverageReport(): List<TestSuiteReportItem> {
        return listOf(
            TestSuiteReportItem("MockSuite", "Unit", 10, 10, 95, 90)
        )
    }
}