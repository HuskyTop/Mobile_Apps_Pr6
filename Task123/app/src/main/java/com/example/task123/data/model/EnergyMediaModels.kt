package com.example.task123.data.model

import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Supported media and document types for energy facilities
enum class EnergyMediaType(
    val title: String,
    val badgeLabel: String,
    val mimeTypes: Array<String>,
    val accentColor: Color
) {
    PHOTO(
        title = "Фото об'єкта",
        badgeLabel = "JPG",
        mimeTypes = arrayOf("image/*"),
        accentColor = Color(0xFF0277BD)
    ),
    PDF(
        title = "PDF-документ",
        badgeLabel = "PDF",
        mimeTypes = arrayOf("application/pdf"),
        accentColor = Color(0xFFD32F2F)
    ),
    DOCX(
        title = "DOCX-звіт",
        badgeLabel = "DOCX",
        mimeTypes = arrayOf(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        ),
        accentColor = Color(0xFF2E7D32)
    )
}

// Energy facilities to which photos and technical documents are attached
enum class EnergyFacility(
    val title: String,
    val shortTitle: String,
    val location: String
) {
    SOLAR_SOUTH(
        title = "СЕС «Південна-1»",
        shortTitle = "СЕС-1",
        location = "Одеська обл., секція А"
    ),
    WIND_COAST(
        title = "ВЕС «Приморська-2»",
        shortTitle = "ВЕС-2",
        location = "Миколаївська обл., вузол №4"
    ),
    SUBSTATION_KYIV(
        title = "ПС 330 кВ «Київська»",
        shortTitle = "ПС-330",
        location = "Київська обл., відкритий розподільчий пристрій"
    ),
    HYDRO_DNIPRO(
        title = "ГЕС «Дніпровська-4»",
        shortTitle = "ГЕС-4",
        location = "Запорізька обл., машинний зал №2"
    )
}

// Display layout modes: 2-column visual Gallery or detailed List
enum class MediaLayoutMode(val title: String) {
    GALLERY("Галерея"),
    LIST("Список")
}

// Sorting criteria by date added, file type, title, or size
enum class MediaSortOption(val title: String) {
    DATE_DESC("Дата додавання ↓"),
    DATE_ASC("Дата додавання ↑"),
    TYPE("Тип файлу"),
    NAME_ASC("Назва А–Я"),
    SIZE_DESC("Розмір ↓")
}

// Metadata model representing a stored photo or document attached to an energy facility
data class EnergyMediaItem(
    val id: String,
    val displayTitle: String,
    val storedFileName: String,
    val mediaType: EnergyMediaType,
    val facility: EnergyFacility,
    val addedTimestampMs: Long,
    val fileSizeBytes: Long,
    val dimensionsOrPagesInfo: String,
    val optimizationNote: String
) {
    val formattedDateTime: String
        get() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(addedTimestampMs))

    val formattedSize: String
        get() = when {
            fileSizeBytes >= 1024 * 1024 -> String.format(
                Locale.US,
                "%.2f МБ",
                fileSizeBytes / (1024.0 * 1024.0)
            )
            fileSizeBytes >= 1024 -> String.format(
                Locale.US,
                "%.1f КБ",
                fileSizeBytes / 1024.0
            )
            else -> "$fileSizeBytes Б"
        }
}

// State for the interactive in-app preview dialog (Photo zoom, PDF page navigation, DOCX text)
data class MediaPreviewState(
    val item: EnergyMediaItem,
    val currentPageIndex: Int = 0,
    val totalPages: Int = 1,
    val docxExtractedText: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)