package com.example.task125.viewmodel

import com.example.task125.data.model.AppScreenTab
import com.example.task125.data.model.VoltageHealthStatus
import com.example.task125.fake.FakeEnergyTelemetryRepository
import com.example.task125.util.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// Integration tests verifying ViewModel + FakeRepository interaction, async coroutines, and error recovery
@OptIn(ExperimentalCoroutinesApi::class)
class EnergyDiagnosticsIntegrationTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initialLoad_fetchesMockedFeedersAndAlertsAsynchronously() = runTest {
        val fakeRepo = FakeEnergyTelemetryRepository(simulatedDelayMs = 100L)
        val viewModel = EnergyDiagnosticsViewModel(fakeRepo)

        // Перевіряємо проміжний стан завантаження під час виконання корутини
        assertTrue(viewModel.uiState.value.isLoading)

        // Прокручуємо спільний віртуальний час до завершення обох асинхронних запитів
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertFalse(state.isError)
        assertEquals(1, state.feeders.size)
        assertEquals("Тестовий фідер Альфа", state.feeders.first().name)
        assertEquals(1, state.unacknowledgedAlertsCount)
    }

    @Test
    fun calculateAndAddFeeder_validUserInput_updatesRepositoryAndUiState() = runTest {
        val fakeRepo = FakeEnergyTelemetryRepository()
        val viewModel = EnergyDiagnosticsViewModel(fakeRepo)

        viewModel.onFeederNameChanged("Фідер Експорт-7")
        viewModel.onVoltageChanged("355.0") // >5% deviation -> WARNING
        viewModel.onCurrentChanged("300.0")
        viewModel.onPowerFactorChanged("0.98")
        viewModel.calculateAndAddFeeder()

        val state = viewModel.uiState.value
        assertFalse(state.isError)
        assertEquals(2, state.feeders.size)
        assertEquals("Фідер Експорт-7", state.feeders.first().name)
        assertEquals(VoltageHealthStatus.WARNING, state.feeders.first().status)
    }

    @Test
    fun calculateAndAddFeeder_invalidEdgeInput_setsErrorWithoutMutatingRepository() = runTest {
        val fakeRepo = FakeEnergyTelemetryRepository()
        val viewModel = EnergyDiagnosticsViewModel(fakeRepo)

        viewModel.onFeederNameChanged("A") // Too short
        viewModel.onVoltageChanged("-120.0") // Negative voltage
        viewModel.calculateAndAddFeeder()

        val state = viewModel.uiState.value
        assertTrue(state.isError)
        assertEquals(1, fakeRepo.storedFeeders.size)
    }

    @Test
    fun asyncFailureAndRecovery_handlesScadaDisconnectGracefully() = runTest {
        val fakeRepo = FakeEnergyTelemetryRepository(shouldThrowOnFetch = true)
        val viewModel = EnergyDiagnosticsViewModel(fakeRepo)

        val errorState = viewModel.uiState.value
        assertTrue(errorState.isError)
        assertTrue(errorState.statusMessage.contains("Втрата зв'язку"))

        // Restore connection and trigger retry
        fakeRepo.shouldThrowOnFetch = false
        viewModel.refreshAllDataAsync()

        val recoveredState = viewModel.uiState.value
        assertFalse(recoveredState.isError)
        assertEquals(1, recoveredState.feeders.size)
    }

    @Test
    fun navigationAndAlertAcknowledgment_updatesTabAndDecrementsUnreadCounter() = runTest {
        val fakeRepo = FakeEnergyTelemetryRepository()
        val viewModel = EnergyDiagnosticsViewModel(fakeRepo)

        viewModel.selectTab(AppScreenTab.ALERTS)
        assertEquals(AppScreenTab.ALERTS, viewModel.uiState.value.selectedTab)
        assertEquals(1, viewModel.uiState.value.unacknowledgedAlertsCount)

        viewModel.acknowledgeAlert("MOCK-ALT-1")
        assertEquals(0, viewModel.uiState.value.unacknowledgedAlertsCount)
        assertTrue(viewModel.uiState.value.alerts.first().isAcknowledged)
    }
}