package com.example.task124.data.model

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Energy facility categories with coordinated PDF and Compose accent colors
enum class FacilityCategory(
    val title: String,
    val shortTitle: String,
    val pdfColorInt: Int,
    val composeColor: Color
) {
    SOLAR(
        title = "Сонячна електростанція (СЕС)",
        shortTitle = "СЕС",
        pdfColorInt = android.graphics.Color.rgb(239, 108, 0),
        composeColor = Color(0xFFEF6C00)
    ),
    WIND(
        title = "Вітрова електростанція (ВЕС)",
        shortTitle = "ВЕС",
        pdfColorInt = android.graphics.Color.rgb(2, 119, 189),
        composeColor = Color(0xFF0277BD)
    ),
    SUBSTATION(
        title = "Підстанція 330 кВ (ПС)",
        shortTitle = "ПС-330",
        pdfColorInt = android.graphics.Color.rgb(106, 27, 154),
        composeColor = Color(0xFF6A1B9A)
    ),
    HYDRO(
        title = "Гідроелектростанція (ГЕС)",
        shortTitle = "ГЕС",
        pdfColorInt = android.graphics.Color.rgb(0, 131, 143),
        composeColor = Color(0xFF00838F)
    )
}

// Operational status of each telemetry row included in the PDF table and status diagram
enum class MeasurementStatus(
    val title: String,
    val pdfColorInt: Int,
    val composeColor: Color
) {
    OPTIMAL(
        title = "Штатний режим",
        pdfColorInt = android.graphics.Color.rgb(46, 125, 50),
        composeColor = Color(0xFF2E7D32)
    ),
    HIGH_LOAD(
        title = "Пікове навантаження",
        pdfColorInt = android.graphics.Color.rgb(239, 108, 0),
        composeColor = Color(0xFFEF6C00)
    ),
    RESERVE(
        title = "Резерв / Очікування",
        pdfColorInt = android.graphics.Color.rgb(2, 136, 209),
        composeColor = Color(0xFF0288D1)
    ),
    WARNING(
        title = "Відхилення параметрів",
        pdfColorInt = android.graphics.Color.rgb(211, 47, 47),
        composeColor = Color(0xFFD32F2F)
    )
}

// Dynamic telemetry row entered by the user and rendered into PDF charts and tables
data class FacilityMeasurementRow(
    val id: String,
    val zoneOrTimeLabel: String,
    val powerKw: Double,
    val energyKwh: Double,
    val voltageKv: Double,
    val loadPercent: Int,
    val status: MeasurementStatus
)

// User-configured report metadata and explanatory sections for multi-page PDF generation
data class PdfReportUserConfig(
    val reportTitle: String = "Технічний звіт енергоефективності об'єкта",
    val facilityName: String = "СЕС «Південна-1» (Блок А)",
    val category: FacilityCategory = FacilityCategory.SOLAR,
    val engineerName: String = "Інженер-енергетик Коваленко О.В.",
    val reportingPeriod: String = "Грудень 2026 (Добовий зріз)",
    val explanatoryNotes: String = "За результатами моніторингу енергетичного об'єкта зафіксовано стабільну генерацію та передачу потужності в об'єднану енергосистему. Пікові значення навантаження спостерігалися у денні та вечірні години без перевищення гранично допустимих температур трансформаторного обладнання. Рекомендовано зберегти поточний графік балансування навантажень.",
    val includeChartsSection: Boolean = true
)

// Metadata describing a generated multi-page PDF file stored in internal storage
data class GeneratedPdfReportInfo(
    val id: String,
    val fileName: String,
    val reportTitle: String,
    val facilityName: String,
    val category: FacilityCategory,
    val createdAtMs: Long,
    val fileSizeBytes: Long,
    val pageCount: Int,
    val rowsCount: Int
) {
    val formattedDate: String
        get() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(createdAtMs))

    val formattedSize: String
        get() = String.format(Locale.US, "%.1f КБ", fileSizeBytes / 1024.0)
}

// Provides realistic preset datasets for different facility types to verify multi-dataset stability
object PdfReportPresets {

    fun presetForCategory(category: FacilityCategory): Pair<PdfReportUserConfig, List<FacilityMeasurementRow>> {
        return when (category) {
            FacilityCategory.SOLAR -> {
                val config = PdfReportUserConfig(
                    reportTitle = "Звіт генерації та інверторних груп СЕС",
                    facilityName = "СЕС «Південна-1» (35 МВт)",
                    category = FacilityCategory.SOLAR,
                    engineerName = "Інженер Коваленко О.В.",
                    reportingPeriod = "02.12.2026 • Зміна 06:00–20:00",
                    explanatoryNotes = "Сонячні фотоелектричні модулі працювали у штатному режимі. Максимальний ККД інверторних станцій досягнуто в інтервалі 11:00–14:00 при сонячній інсоляції 780 Вт/м². Втрати на перетворення не перевищують 1.8%.",
                    includeChartsSection = true
                )
                val rows = listOf(
                    FacilityMeasurementRow("R1", "08:00 • Секція 1", 112.5, 225.0, 35.1, 45, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("R2", "10:00 • Секція 2", 248.0, 496.0, 35.4, 78, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("R3", "12:00 • Секція 3", 318.4, 636.8, 35.6, 94, MeasurementStatus.HIGH_LOAD),
                    FacilityMeasurementRow("R4", "14:00 • Секція 4", 295.0, 590.0, 35.5, 88, MeasurementStatus.HIGH_LOAD),
                    FacilityMeasurementRow("R5", "16:00 • Секція 5", 174.2, 348.4, 35.2, 56, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("R6", "18:00 • Акум. вузол", 64.0, 128.0, 34.9, 25, MeasurementStatus.RESERVE)
                )
                config to rows
            }

            FacilityCategory.WIND -> {
                val config = PdfReportUserConfig(
                    reportTitle = "Аналітичний звіт вітротурбінного парку",
                    facilityName = "ВЕС «Приморська-2» (60 МВт)",
                    category = FacilityCategory.WIND,
                    engineerName = "Провідний інженер Бондаренко І.С.",
                    reportingPeriod = "01.12.2026 – 02.12.2026",
                    explanatoryNotes = "Середня швидкість вітру на висоті гондоли становила 11.4 м/с. Вітроенергетичні установки №1–№4 забезпечили 82% планового виробітку. На турбіні №5 зафіксовано короткочасне підвищення вібрації редуктора, переведено у щадний режим.",
                    includeChartsSection = true
                )
                val rows = listOf(
                    FacilityMeasurementRow("W1", "ВЕУ-01 Північ", 410.0, 1230.0, 110.2, 85, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("W2", "ВЕУ-02 Північ", 435.5, 1306.5, 110.5, 91, MeasurementStatus.HIGH_LOAD),
                    FacilityMeasurementRow("W3", "ВЕУ-03 Центр", 390.0, 1170.0, 110.0, 80, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("W4", "ВЕУ-04 Берег", 462.0, 1386.0, 110.8, 96, MeasurementStatus.HIGH_LOAD),
                    FacilityMeasurementRow("W5", "ВЕУ-05 Південь", 185.0, 555.0, 109.4, 42, MeasurementStatus.WARNING),
                    FacilityMeasurementRow("W6", "ВЕУ-06 Резерв", 95.0, 285.0, 109.8, 22, MeasurementStatus.RESERVE)
                )
                config to rows
            }

            FacilityCategory.SUBSTATION -> {
                val config = PdfReportUserConfig(
                    reportTitle = "Протокол навантаження трансформаторів ПС-330",
                    facilityName = "ПС 330/110 кВ «Київська»",
                    category = FacilityCategory.SUBSTATION,
                    engineerName = "Диспетчер Мельник Т.Р.",
                    reportingPeriod = "Добовий моніторинг фідерів",
                    explanatoryNotes = "Автотрансформатори АТ-1 та АТ-2 працюють паралельно. У вечірній максимум навантаження на фідері промислової зони досягло 93% номіналу, напруга на шинах 330 кВ утримувалась у межах допустимого діапазону за допомогою РПН.",
                    includeChartsSection = true
                )
                val rows = listOf(
                    FacilityMeasurementRow("S1", "Фідер 1 • Промзона", 520.0, 1560.0, 331.2, 93, MeasurementStatus.HIGH_LOAD),
                    FacilityMeasurementRow("S2", "Фідер 2 • Житловий", 340.5, 1021.5, 330.8, 68, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("S3", "Фідер 3 • Транспорт", 275.0, 825.0, 330.5, 55, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("S4", "Фідер 4 • Центр", 488.0, 1464.0, 329.4, 89, MeasurementStatus.WARNING),
                    FacilityMeasurementRow("S5", "Фідер 5 • Лікарня", 190.0, 570.0, 331.0, 41, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("S6", "Секція АТ-3 Резерв", 80.0, 240.0, 331.5, 18, MeasurementStatus.RESERVE)
                )
                config to rows
            }

            FacilityCategory.HYDRO -> {
                val config = PdfReportUserConfig(
                    reportTitle = "Звіт режиму роботи гідроагрегатів ГЕС",
                    facilityName = "ГЕС «Дніпровська-4»",
                    category = FacilityCategory.HYDRO,
                    engineerName = "Начальник зміни Савченко В.М.",
                    reportingPeriod = "Покриття пікових годин ОЕС",
                    explanatoryNotes = "Гідроагрегати залучалися для оперативного регулювання частоти та покриття ранкового і вечірнього піків споживання. Рівень верхнього б'єфа стабільний, система охолодження підп'ятників працює без зауважень.",
                    includeChartsSection = true
                )
                val rows = listOf(
                    FacilityMeasurementRow("H1", "Гідроагрегат №1", 610.0, 1830.0, 15.75, 86, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("H2", "Гідроагрегат №2", 645.0, 1935.0, 15.80, 92, MeasurementStatus.HIGH_LOAD),
                    FacilityMeasurementRow("H3", "Гідроагрегат №3", 580.0, 1740.0, 15.72, 81, MeasurementStatus.OPTIMAL),
                    FacilityMeasurementRow("H4", "Гідроагрегат №4", 310.0, 930.0, 15.70, 44, MeasurementStatus.RESERVE),
                    FacilityMeasurementRow("H5", "Власні потреби", 48.5, 145.5, 6.30, 30, MeasurementStatus.OPTIMAL)
                )
                config to rows
            }
        }
    }
}