package com.example.task126.data.model

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// User-selectable theme modes persisted across app launches
enum class AppThemeMode(val title: String) {
    SYSTEM("Системна"),
    LIGHT("Світла"),
    DARK("Темна")
}

// Configurable real-time telemetry polling intervals
enum class SamplingIntervalOption(
    val title: String,
    val delayMs: Long
) {
    FAST("500 мс", 500L),
    NORMAL("1 сек", 1000L),
    ECO("2 сек", 2000L)
}

// Dynamic color scale helper adapting gauge & bar colors to resource load severity
object ResourceColorScale {
    val OptimalGreen = Color(0xFF2E7D32)
    val ModerateAmber = Color(0xFFEF6C00)
    val CriticalRed = Color(0xFFD32F2F)
    val NetworkBlue = Color(0xFF0277BD)
    val StoragePurple = Color(0xFF6A1B9A)

    fun colorForLoadPercent(percent: Float): Color {
        return when {
            percent < 55f -> OptimalGreen
            percent < 80f -> ModerateAmber
            else -> CriticalRed
        }
    }

    fun colorForBatteryPercent(percent: Float, isCharging: Boolean): Color {
        return when {
            isCharging -> NetworkBlue
            percent > 45f -> OptimalGreen
            percent > 20f -> ModerateAmber
            else -> CriticalRed
        }
    }

    fun statusLabelForLoad(percent: Float): String {
        return when {
            percent < 55f -> "Оптимально"
            percent < 80f -> "Підвищене"
            else -> "Високе навантаження"
        }
    }
}

// Real-time snapshot of CPU, RAM, Battery, Network, and Internal Storage metrics
data class DeviceResourceSnapshot(
    val timestampMs: Long = System.currentTimeMillis(),
    val cpuLoadPercent: Float = 0f,
    val cpuCoresCount: Int = 4,
    val cpuSourceNote: String = "Процесор",
    val ramUsedMb: Long = 0L,
    val ramTotalMb: Long = 1024L,
    val ramUsagePercent: Float = 0f,
    val isLowMemory: Boolean = false,
    val batteryPercent: Float = 100f,
    val isCharging: Boolean = false,
    val batteryStatusText: String = "Від батареї",
    val batteryTempCelsius: Float = 28.0f,
    val batteryVoltageMv: Int = 4150,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 1f,
    val storageUsagePercent: Float = 0f,
    val networkRxKbps: Float = 0f,
    val networkTxKbps: Float = 0f,
    val networkActivityPercent: Float = 0f
) {
    val formattedTime: String
        get() = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(timestampMs))

    val totalNetworkKbps: Float
        get() = networkRxKbps + networkTxKbps
}

// Compact historical point stored in circular buffer for live interactive charts
data class ResourceHistoryPoint(
    val timeLabel: String,
    val cpuPercent: Float,
    val ramPercent: Float,
    val networkPercent: Float,
    val networkKbps: Float
)