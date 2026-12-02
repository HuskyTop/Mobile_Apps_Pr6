package com.example.task125.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.task125.data.model.FeederTelemetry
import com.example.task125.data.model.SubstationAlert
import com.example.task125.data.model.TestSuiteReportItem
import com.example.task125.data.model.VoltageHealthStatus
import com.example.task125.data.repository.EnergyTelemetryRepository
import com.example.task125.viewmodel.EnergyDiagnosticsViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

// Multi-screen Compose UI tests verifying text input, button clicks, screen navigation, and mocked isolation
@RunWith(AndroidJUnit4::class)
class EnergyAppMultiScreenUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // Isolated mocked data source for deterministic Compose UI testing
    private class MockedUiTelemetryRepository : EnergyTelemetryRepository {
        private val feeders = mutableListOf(
            FeederTelemetry(
                id = "UI-01",
                name = "Мок-Фідер Південь",
                voltageKv = 330.0,
                currentAmps = 250.0,
                powerFactor = 0.95,
                activePowerKw = 135749.48,
                status = VoltageHealthStatus.NORMAL
            )
        )

        private val alerts = mutableListOf(
            SubstationAlert(
                id = "UI-ALT-1",
                title = "Тривога мок-підстанції",
                description = "Тестовий запис для UI-перевірки",
                severity = VoltageHealthStatus.WARNING,
                isAcknowledged = false
            )
        )

        override suspend fun fetchFeeders(): List<FeederTelemetry> = feeders.toList()

        override suspend fun addFeeder(feeder: FeederTelemetry): List<FeederTelemetry> {
            feeders.add(0, feeder)
            return feeders.toList()
        }

        override suspend fun fetchAlerts(): List<SubstationAlert> = alerts.toList()

        override suspend fun acknowledgeAlert(alertId: String): List<SubstationAlert> {
            val idx = alerts.indexOfFirst { it.id == alertId }
            if (idx != -1) {
                alerts[idx] = alerts[idx].copy(isAcknowledged = true)
            }
            return alerts.toList()
        }

        override fun getQaCoverageReport(): List<TestSuiteReportItem> {
            return listOf(
                TestSuiteReportItem("EnergyCalculationsUnitTest", "Unit", 9, 9, 98, 94)
            )
        }
    }

    @Test
    fun monitoringScreen_enterValidDataAndClickAdd_displaysNewFeederCard() {
        val viewModel = EnergyDiagnosticsViewModel(MockedUiTelemetryRepository())
        composeTestRule.setContent {
            MaterialTheme {
                EnergyDiagnosticsApp(viewModel = viewModel)
            }
        }

        // Verify initial mocked feeder is displayed
        composeTestRule.onNodeWithText("Мок-Фідер Південь").assertIsDisplayed()

        // Interact with text fields
        composeTestRule.onNodeWithTag("input_feeder_name").performTextClearance()
        composeTestRule.onNodeWithTag("input_feeder_name").performTextInput("Новий Фідер UI-9")

        composeTestRule.onNodeWithTag("input_voltage").performTextClearance()
        composeTestRule.onNodeWithTag("input_voltage").performTextInput("334.0")

        // Click calculate & add button
        composeTestRule.onNodeWithTag("btn_calculate_add").performClick()

        // Assert newly created feeder appears on screen
        composeTestRule.onNodeWithText("Новий Фідер UI-9").assertIsDisplayed()
    }

    @Test
    fun monitoringScreen_invalidEdgeInput_displaysValidationErrorBanner() {
        val viewModel = EnergyDiagnosticsViewModel(MockedUiTelemetryRepository())
        composeTestRule.setContent {
            MaterialTheme {
                EnergyDiagnosticsApp(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("input_voltage").performTextClearance()
        composeTestRule.onNodeWithTag("input_voltage").performTextInput("-99")
        composeTestRule.onNodeWithTag("btn_calculate_add").performClick()

        composeTestRule.onNodeWithText("Напруга має бути в межах від 0.4 до 750 кВ.")
            .assertIsDisplayed()
    }

    @Test
    fun multiScreenNavigation_switchToAlertsAndQaTabs_interactsWithControls() {
        val viewModel = EnergyDiagnosticsViewModel(MockedUiTelemetryRepository())
        composeTestRule.setContent {
            MaterialTheme {
                EnergyDiagnosticsApp(viewModel = viewModel)
            }
        }

        // Navigate to Screen 2: Alerts
        composeTestRule.onNodeWithTag("tab_alerts").performClick()
        composeTestRule.onNodeWithTag("screen_alerts").assertIsDisplayed()
        composeTestRule.onNodeWithText("Тривога мок-підстанції").assertIsDisplayed()

        // Acknowledge alert
        composeTestRule.onNodeWithTag("btn_ack_UI-ALT-1").performClick()
        composeTestRule.onNodeWithText("Підтверджено").assertIsDisplayed()

        // Navigate to Screen 3: QA & Coverage Report
        composeTestRule.onNodeWithTag("tab_qa").performClick()
        composeTestRule.onNodeWithTag("screen_qa_report").assertIsDisplayed()
        composeTestRule.onNodeWithText("EnergyCalculationsUnitTest").assertIsDisplayed()
    }
}