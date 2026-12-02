package com.example.task125.domain

import com.example.task125.data.model.VoltageHealthStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Comprehensive unit tests covering normal branches, boundary thresholds, and edge cases
class EnergyCalculationsUnitTest {

    @Test
    fun calculateActivePowerKw_standardNominalInputs_returnsAccurateThreePhasePower() {
        // P = sqrt(3) * 330 * 100 * 0.95 = 54299.79 kW
        val result = EnergyCalculations.calculateActivePowerKw(
            voltageKv = 330.0,
            currentAmps = 100.0,
            powerFactor = 0.95
        )
        assertEquals(54299.79, result, 0.05)
    }

    @Test
    fun calculateActivePowerKw_zeroOrNegativeInputs_returnsZeroSafely() {
        assertEquals(0.0, EnergyCalculations.calculateActivePowerKw(0.0, 250.0, 0.95), 0.001)
        assertEquals(0.0, EnergyCalculations.calculateActivePowerKw(330.0, -50.0, 0.95), 0.001)
        assertEquals(0.0, EnergyCalculations.calculateActivePowerKw(330.0, 200.0, 0.0), 0.001)
    }

    @Test
    fun calculateActivePowerKw_nonFiniteEdgeValues_doesNotCrashAndReturnsZero() {
        assertEquals(0.0, EnergyCalculations.calculateActivePowerKw(Double.NaN, 100.0, 0.9), 0.001)
        assertEquals(
            0.0,
            EnergyCalculations.calculateActivePowerKw(330.0, Double.POSITIVE_INFINITY, 0.9),
            0.001
        )
    }

    @Test
    fun calculateLineLossesPercent_validInputAndOutput_returnsExpectedLossPercentage() {
        // (1000 - 945) / 1000 * 100 = 5.5%
        val loss = EnergyCalculations.calculateLineLossesPercent(1000.0, 945.0)
        assertEquals(5.5, loss, 0.01)
    }

    @Test
    fun calculateLineLossesPercent_zeroInputOrOutputExceedsInput_handlesEdgeCases() {
        assertEquals(0.0, EnergyCalculations.calculateLineLossesPercent(0.0, 0.0), 0.001)
        assertEquals(0.0, EnergyCalculations.calculateLineLossesPercent(500.0, 520.0), 0.001)
        assertEquals(0.0, EnergyCalculations.calculateLineLossesPercent(-100.0, 50.0), 0.001)
    }

    @Test
    fun evaluateVoltageStatus_boundaryThresholds_classifiesCorrectly() {
        // Exact nominal (0% deviation) -> NORMAL
        assertEquals(VoltageHealthStatus.NORMAL, EnergyCalculations.evaluateVoltageStatus(330.0))
        // +5% upper boundary (346.5 kV) -> NORMAL
        assertEquals(VoltageHealthStatus.NORMAL, EnergyCalculations.evaluateVoltageStatus(346.5))
        // +7% deviation (353.1 kV) -> WARNING
        assertEquals(VoltageHealthStatus.WARNING, EnergyCalculations.evaluateVoltageStatus(353.1))
        // +12% deviation (369.6 kV) -> CRITICAL
        assertEquals(VoltageHealthStatus.CRITICAL, EnergyCalculations.evaluateVoltageStatus(369.6))
        // Invalid negative voltage -> CRITICAL
        assertEquals(VoltageHealthStatus.CRITICAL, EnergyCalculations.evaluateVoltageStatus(-10.0))
    }

    @Test
    fun calculateEnergyCostUah_dayAndNightZones_appliesTariffCorrectly() {
        val dayCost = EnergyCalculations.calculateEnergyCostUah(
            energyKwh = 200.0,
            tariffUahPerKwh = 4.32,
            isNightZone = false
        )
        val nightCost = EnergyCalculations.calculateEnergyCostUah(
            energyKwh = 200.0,
            tariffUahPerKwh = 4.32,
            isNightZone = true
        )
        assertEquals(864.0, dayCost, 0.01)
        assertEquals(432.0, nightCost, 0.01)
    }

    @Test
    fun validateTelemetryInput_commaDecimalSeparator_parsesAsValid() {
        val result = EnergyCalculations.validateTelemetryInput(
            name = "Фідер Захід-1",
            voltageText = "331,5",
            currentText = "410,2",
            powerFactorText = "0,96"
        )
        assertTrue(result is TelemetryValidationResult.Valid)
        val valid = result as TelemetryValidationResult.Valid
        assertEquals(331.5, valid.voltageKv, 0.001)
        assertEquals(410.2, valid.currentAmps, 0.001)
        assertEquals(0.96, valid.powerFactor, 0.001)
    }

    @Test
    fun validateTelemetryInput_blankNameOrOutOfRangeValues_returnsInvalidWithMessage() {
        val blankName = EnergyCalculations.validateTelemetryInput(" ", "330", "200", "0.95")
        assertTrue(blankName is TelemetryValidationResult.Invalid)

        val hugeVoltage = EnergyCalculations.validateTelemetryInput("Фідер 1", "1500", "200", "0.95")
        assertTrue(hugeVoltage is TelemetryValidationResult.Invalid)

        val invalidPf = EnergyCalculations.validateTelemetryInput("Фідер 1", "330", "200", "1.45")
        assertTrue(invalidPf is TelemetryValidationResult.Invalid)
    }
}