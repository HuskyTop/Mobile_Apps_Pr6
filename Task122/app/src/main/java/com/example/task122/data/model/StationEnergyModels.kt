package com.example.task122.data.model

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// Supported local file storage formats in internal storage (context.filesDir)
enum class StorageFormat(
    val title: String,
    val fileName: String,
    val description: String
) {
    JSON(
        title = "JSON (Складна структура)",
        fileName = "station_energy_history.json",
        description = "Ієрархічний JSON-документ із метаданими, агрегованою статистикою та вкладеними об'єктами станцій"
    ),
    CSV(
        title = "CSV (Табличний формат)",
        fileName = "station_energy_log.csv",
        description = "Текстовий CSV-журнал із розділювачем «;» та валідацією структури рядків"
    )
}

// Energy station categories for filtering, CSV/JSON serialization, and comparative analytics
enum class StationType(
    val title: String,
    val shortTitle: String,
    val color: Color
) {
    SOLAR("Сонячна СЕС", "СЕС", Color(0xFFEF6C00)),
    WIND("Вітрова ВЕС", "ВЕС", Color(0xFF0277BD)),
    HYDRO("Гідро ГЕС", "ГЕС", Color(0xFF00838F)),
    SUBSTATION("Підстанція ТП", "ТП", Color(0xFF6A1B9A))
}

// Operational status of the energy station at the moment of measurement
enum class StationOperationalStatus(
    val title: String,
    val badgeColor: Color
) {
    NORMAL("Норма", Color(0xFF2E7D32)),
    PEAK_LOAD("Пікове навантаження", Color(0xFFEF6C00)),
    MAINTENANCE("Обслуговування", Color(0xFF0288D1)),
    ALERT("Перевищення", Color(0xFFD32F2F))
}

// Time period filters applied dynamically upon loading from CSV/JSON
enum class PeriodFilterOption(
    val title: String,
    val maxDaysBack: Int?
) {
    ALL("Увесь період", null),
    TODAY("Сьогодні", 0),
    LAST_7_DAYS("Останні 7 днів", 7),
    LAST_30_DAYS("Останні 30 днів", 30)
}

// Sorting modes for records loaded from local storage
enum class RecordSortOption(val title: String) {
    DATE_DESC("Дата ↓"),
    DATE_ASC("Дата ↑"),
    POWER_DESC("Потужність ↓"),
    POWER_ASC("Потужність ↑"),
    STATION_NAME("Станція А–Я")
}

// Domain model representing a single station energy measurement record
data class StationEnergyRecord(
    val id: String,
    val stationName: String,
    val stationType: StationType,
    val dateIso: String,
    val timeLabel: String,
    val powerKw: Double,
    val energyKwh: Double,
    val voltageV: Double,
    val status: StationOperationalStatus,
    val notes: String
) {
    val dateTimeSortKey: String
        get() = "$dateIso $timeLabel"
}

// Aggregated metrics computed from filtered CSV/JSON records for charts and KPI cards
data class StationAnalyticsSummary(
    val recordCount: Int = 0,
    val totalEnergyKwh: Double = 0.0,
    val averagePowerKw: Double = 0.0,
    val peakPowerKw: Double = 0.0,
    val peakStationLabel: String = "—",
    val categoryTotals: List<CategoryEnergyBreakdown> = emptyList()
)

data class CategoryEnergyBreakdown(
    val stationType: StationType,
    val totalEnergyKwh: Double,
    val sharePercent: Float,
    val recordsCount: Int
)

// Helper generating initial realistic records relative to current device date
object SampleStationDataset {

    fun currentDateIso(daysOffset: Int = 0): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun currentTimeHm(): String {
        return SimpleDateFormat("HH:mm", Locale.US).format(Calendar.getInstance().time)
    }

    fun createInitialRecords(): List<StationEnergyRecord> {
        return listOf(
            StationEnergyRecord(
                id = "ST-101",
                stationName = "СЕС Південна-1",
                stationType = StationType.SOLAR,
                dateIso = currentDateIso(0),
                timeLabel = "09:30",
                powerKw = 148.5,
                energyKwh = 445.5,
                voltageV = 382.0,
                status = StationOperationalStatus.NORMAL,
                notes = "Ясна погода, номінальна генерація інверторів"
            ),
            StationEnergyRecord(
                id = "ST-102",
                stationName = "ВЕС Приморська-2",
                stationType = StationType.WIND,
                dateIso = currentDateIso(0),
                timeLabel = "13:15",
                powerKw = 235.0,
                energyKwh = 705.0,
                voltageV = 396.5,
                status = StationOperationalStatus.PEAK_LOAD,
                notes = "Пориви вітру 14 м/с, підвищена віддача в мережу"
            ),
            StationEnergyRecord(
                id = "ST-103",
                stationName = "ТП Центральна-7",
                stationType = StationType.SUBSTATION,
                dateIso = currentDateIso(-2),
                timeLabel = "18:45",
                powerKw = 312.4,
                energyKwh = 937.2,
                voltageV = 374.0,
                status = StationOperationalStatus.ALERT,
                notes = "Вечірній пік споживання промислового вузла"
            ),
            StationEnergyRecord(
                id = "ST-104",
                stationName = "ГЕС Дніпровська-4",
                stationType = StationType.HYDRO,
                dateIso = currentDateIso(-5),
                timeLabel = "11:00",
                powerKw = 280.0,
                energyKwh = 840.0,
                voltageV = 390.2,
                status = StationOperationalStatus.NORMAL,
                notes = "Стабільний гідроагрегат №2"
            ),
            StationEnergyRecord(
                id = "ST-105",
                stationName = "СЕС Сонячний Берег",
                stationType = StationType.SOLAR,
                dateIso = currentDateIso(-12),
                timeLabel = "14:20",
                powerKw = 118.0,
                energyKwh = 354.0,
                voltageV = 381.4,
                status = StationOperationalStatus.MAINTENANCE,
                notes = "Планова діагностика другої секції панелей"
            ),
            StationEnergyRecord(
                id = "ST-106",
                stationName = "ВЕС Степова-3",
                stationType = StationType.WIND,
                dateIso = currentDateIso(-21),
                timeLabel = "16:10",
                powerKw = 194.6,
                energyKwh = 583.8,
                voltageV = 388.0,
                status = StationOperationalStatus.NORMAL,
                notes = "Штатний режим роботи турбін"
            )
        )
    }
}