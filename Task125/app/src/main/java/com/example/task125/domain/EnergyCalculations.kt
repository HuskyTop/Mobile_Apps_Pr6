package com.example.task125.domain

import com.example.task125.data.model.VoltageHealthStatus
import kotlin.math.abs
import kotlin.math.roundToInt

// Result of validating user-entered telemetry parameters before calculation
sealed class TelemetryValidationResult {
    data class Valid(
        val feederName: String,
        val voltageKv: Double,
        val currentAmps: Double,
        val powerFactor: Double
    ) : TelemetryValidationResult()

    data class Invalid(val errorMessage: String) : TelemetryValidationResult()
}

// Pure domain helper functions for electrical calculations, boundary checks, and validation
object EnergyCalculations {

    /**
     * Calculates three-phase active power in kW: P = sqrt(3) * U(kV) * I(A) * cos(phi).
     * Returns 0.0 for non-positive or non-finite inputs.
     */
    fun calculateActivePowerKw(
        voltageKv: Double,
        currentAmps: Double,
        powerFactor: Double
    ): Double {
        if (!voltageKv.isFinite() || !currentAmps.isFinite() || !powerFactor.isFinite()) {
            return 0.0
        }
        if (voltageKv <= 0.0 || currentAmps <= 0.0 || powerFactor <= 0.0) {
            return 0.0
        }
        val clampedPf = powerFactor.coerceIn(0.0, 1.0)
        val rawKw = 1.7320508 * voltageKv * currentAmps * clampedPf
        return (rawKw * 100.0).roundToInt() / 100.0
    }

    /**
     * Calculates relative transmission power loss percentage between input and output power.
     * Safely guards against division by zero, negative values, and impossible output > input.
     */
    fun calculateLineLossesPercent(
        inputPowerKw: Double,
        outputPowerKw: Double
    ): Double {
        if (!inputPowerKw.isFinite() || !outputPowerKw.isFinite()) return 0.0
        if (inputPowerKw <= 0.0 || outputPowerKw < 0.0) return 0.0
        if (outputPowerKw >= inputPowerKw) return 0.0

        val lossPct = ((inputPowerKw - outputPowerKw) / inputPowerKw) * 100.0
        return (lossPct * 100.0).roundToInt() / 100.0
    }

    /**
     * Evaluates busbar voltage deviation relative to nominal voltage (default 330 kV):
     * <= 5% -> NORMAL, <= 10% -> WARNING, > 10% or invalid -> CRITICAL.
     */
    fun evaluateVoltageStatus(
        voltageKv: Double,
        nominalKv: Double = 330.0
    ): VoltageHealthStatus {
        if (!voltageKv.isFinite() || !nominalKv.isFinite() || nominalKv <= 0.0 || voltageKv <= 0.0) {
            return VoltageHealthStatus.CRITICAL
        }
        val deviationPct = (abs(voltageKv - nominalKv) / nominalKv) * 100.0
        return when {
            deviationPct <= 5.0 -> VoltageHealthStatus.NORMAL
            deviationPct <= 10.0 -> VoltageHealthStatus.WARNING
            else -> VoltageHealthStatus.CRITICAL
        }
    }

    /**
     * Calculates electricity cost in UAH with a 50% night-zone discount (0.5x multiplier).
     */
    fun calculateEnergyCostUah(
        energyKwh: Double,
        tariffUahPerKwh: Double,
        isNightZone: Boolean
    ): Double {
        if (!energyKwh.isFinite() || !tariffUahPerKwh.isFinite()) return 0.0
        if (energyKwh <= 0.0 || tariffUahPerKwh <= 0.0) return 0.0

        val multiplier = if (isNightZone) 0.5 else 1.0
        val total = energyKwh * tariffUahPerKwh * multiplier
        return (total * 100.0).roundToInt() / 100.0
    }

    /**
     * Validates raw string inputs from the UI form and handles locale commas or boundary errors.
     */
    fun validateTelemetryInput(
        name: String,
        voltageText: String,
        currentText: String,
        powerFactorText: String
    ): TelemetryValidationResult {
        val cleanName = name.trim()
        if (cleanName.length < 2) {
            return TelemetryValidationResult.Invalid("Назва фідера має містити щонайменше 2 символи.")
        }

        val voltage = voltageText.trim().replace(',', '.').toDoubleOrNull()
        val current = currentText.trim().replace(',', '.').toDoubleOrNull()
        val pf = powerFactorText.trim().replace(',', '.').toDoubleOrNull()

        if (voltage == null || !voltage.isFinite() || voltage !in 0.4..750.0) {
            return TelemetryValidationResult.Invalid("Напруга має бути в межах від 0.4 до 750 кВ.")
        }
        if (current == null || !current.isFinite() || current !in 1.0..5000.0) {
            return TelemetryValidationResult.Invalid("Струм навантаження має бути від 1 до 5000 А.")
        }
        if (pf == null || !pf.isFinite() || pf !in 0.1..1.0) {
            return TelemetryValidationResult.Invalid("Коефіцієнт потужності cos(φ) має бути від 0.1 до 1.0.")
        }

        return TelemetryValidationResult.Valid(
            feederName = cleanName,
            voltageKv = voltage,
            currentAmps = current,
            powerFactor = pf
        )
    }
}