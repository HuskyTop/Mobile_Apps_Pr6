package com.example.task124.data.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.task124.data.model.FacilityCategory
import com.example.task124.data.model.FacilityMeasurementRow
import com.example.task124.data.model.GeneratedPdfReportInfo
import com.example.task124.data.model.MeasurementStatus
import com.example.task124.data.model.PdfReportUserConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

// Asynchronous multi-page PDF generator with styled sections, embedded charts, dynamic tables, and PdfRenderer preview
class MultiPagePdfReportGenerator(context: Context) {

    private val appContext = context.applicationContext
    private val reportsDir = File(appContext.filesDir, "energy_pdf_reports").apply { mkdirs() }
    private val metadataIndexFile = File(reportsDir, "reports_index.json")

    companion object {
        // Standard A4 page dimensions in PostScript points (72 dpi)
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val MARGIN = 36f
        private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2f
    }

    // Loads metadata list of previously generated PDF reports in internal storage
    suspend fun loadSavedReports(): List<GeneratedPdfReportInfo> = withContext(Dispatchers.IO) {
        if (!metadataIndexFile.exists()) return@withContext emptyList()
        try {
            val arr = JSONArray(metadataIndexFile.readText(Charsets.UTF_8))
            val result = mutableListOf<GeneratedPdfReportInfo>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val fName = obj.getString("fileName")
                if (!File(reportsDir, fName).exists()) continue
                result.add(
                    GeneratedPdfReportInfo(
                        id = obj.getString("id"),
                        fileName = fName,
                        reportTitle = obj.getString("reportTitle"),
                        facilityName = obj.getString("facilityName"),
                        category = FacilityCategory.valueOf(obj.getString("category")),
                        createdAtMs = obj.getLong("createdAtMs"),
                        fileSizeBytes = obj.getLong("fileSizeBytes"),
                        pageCount = obj.getInt("pageCount"),
                        rowsCount = obj.getInt("rowsCount")
                    )
                )
            }
            result.sortedByDescending { it.createdAtMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    // Asynchronously generates a multi-page PDF document with charts, tables, and explanatory blocks
    suspend fun generateAndSaveReport(
        config: PdfReportUserConfig,
        rows: List<FacilityMeasurementRow>
    ): Result<GeneratedPdfReportInfo> = withContext(Dispatchers.IO) {
        val pdfDocument = PdfDocument()
        try {
            val reportId = "REP-${UUID.randomUUID().toString().take(6).uppercase()}"
            val fileName = "${reportId}_${System.currentTimeMillis()}.pdf"
            val outputFile = File(reportsDir, fileName)
            val createdAtMs = System.currentTimeMillis()
            val formattedTimestamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(createdAtMs))

            val accentColor = config.category.pdfColorInt
            var currentPageNumber = 1

            // =========================================================================
            // PAGE 1: Executive Header, KPI Cards, Embedded Charts/Diagrams, and Notes
            // =========================================================================
            val page1Info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, currentPageNumber).create()
            val page1 = pdfDocument.startPage(page1Info)
            val c1 = page1.canvas

            // 1. Styled Header Banner
            drawTitleBanner(
                canvas = c1,
                config = config,
                reportId = reportId,
                timestamp = formattedTimestamp,
                accentColor = accentColor
            )

            // 2. KPI Summary Cards Row
            val totalEnergy = rows.sumOf { it.energyKwh }
            val avgPower = if (rows.isEmpty()) 0.0 else rows.map { it.powerKw }.average()
            val peakPower = rows.maxOfOrNull { it.powerKw } ?: 0.0
            val avgLoad = if (rows.isEmpty()) 0 else rows.map { it.loadPercent }.average().roundToInt()

            drawKpiSummarySection(
                canvas = c1,
                topY = 132f,
                totalEnergyKwh = totalEnergy,
                avgPowerKw = avgPower,
                peakPowerKw = peakPower,
                avgLoadPercent = avgLoad,
                accentColor = accentColor
            )

            var nextSectionTopY = 208f

            // 3. Embedded Charts & Diagrams Section (Combined Bar+Line Chart + Status Distribution Diagram)
            if (config.includeChartsSection && rows.isNotEmpty()) {
                drawChartsAndDiagramsSection(
                    canvas = c1,
                    topY = nextSectionTopY,
                    rows = rows,
                    accentColor = accentColor
                )
                nextSectionTopY = 456f
            }

            // 4. Explanatory Materials & Engineering Conclusions Section
            drawExplanatorySection(
                canvas = c1,
                topY = nextSectionTopY,
                bottomLimitY = PAGE_HEIGHT - 52f,
                notesText = config.explanatoryNotes,
                accentColor = accentColor
            )

            drawPageFooter(
                canvas = c1,
                facilityName = config.facilityName,
                pageNumber = currentPageNumber
            )
            pdfDocument.finishPage(page1)

            // =========================================================================
            // PAGE 2+: Dynamic Multi-Page Telemetry Table & Engineering Sign-off
            // =========================================================================
            currentPageNumber++
            var tablePage = pdfDocument.startPage(
                PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, currentPageNumber).create()
            )
            var tc = tablePage.canvas

            drawContinuationHeader(
                canvas = tc,
                reportTitle = config.reportTitle,
                sectionTitle = "Розділ 3. Деталізована таблиця показників телеметрії",
                accentColor = accentColor
            )

            var cursorY = 98f
            cursorY = drawTableHeaderRow(canvas = tc, topY = cursorY, accentColor = accentColor)

            val rowHeight = 26f
            rows.forEachIndexed { index, row ->
                // Automatic pagination when table reaches bottom safe margin
                if (cursorY + rowHeight > PAGE_HEIGHT - 95f) {
                    drawPageFooter(tc, config.facilityName, currentPageNumber)
                    pdfDocument.finishPage(tablePage)

                    currentPageNumber++
                    tablePage = pdfDocument.startPage(
                        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, currentPageNumber).create()
                    )
                    tc = tablePage.canvas

                    drawContinuationHeader(
                        canvas = tc,
                        reportTitle = config.reportTitle,
                        sectionTitle = "Розділ 3. Таблиця показників (продовження)",
                        accentColor = accentColor
                    )
                    cursorY = 98f
                    cursorY = drawTableHeaderRow(canvas = tc, topY = cursorY, accentColor = accentColor)
                }

                cursorY = drawMeasurementTableRow(
                    canvas = tc,
                    topY = cursorY,
                    rowHeight = rowHeight,
                    rowNumber = index + 1,
                    row = row,
                    isStriped = index % 2 == 1
                )
            }

            // Summary totals row at the bottom of the dynamic table
            cursorY = drawTableTotalsRow(
                canvas = tc,
                topY = cursorY,
                totalEnergyKwh = totalEnergy,
                avgPowerKw = avgPower,
                avgLoadPercent = avgLoad,
                accentColor = accentColor
            )

            // Engineering Sign-off & Protocol Stamp (moves to a new page if space is tight)
            if (cursorY + 115f > PAGE_HEIGHT - 48f) {
                drawPageFooter(tc, config.facilityName, currentPageNumber)
                pdfDocument.finishPage(tablePage)

                currentPageNumber++
                tablePage = pdfDocument.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, currentPageNumber).create()
                )
                tc = tablePage.canvas
                drawContinuationHeader(
                    canvas = tc,
                    reportTitle = config.reportTitle,
                    sectionTitle = "Розділ 4. Підсумковий протокол затвердження",
                    accentColor = accentColor
                )
                cursorY = 104f
            } else {
                cursorY += 22f
            }

            drawApprovalSignOffBlock(
                canvas = tc,
                topY = cursorY,
                config = config,
                timestamp = formattedTimestamp,
                totalPages = currentPageNumber,
                accentColor = accentColor
            )

            drawPageFooter(tc, config.facilityName, currentPageNumber)
            pdfDocument.finishPage(tablePage)

            // Write complete PDF binary stream to internal storage
            FileOutputStream(outputFile).use { outStream ->
                pdfDocument.writeTo(outStream)
            }

            val info = GeneratedPdfReportInfo(
                id = reportId,
                fileName = fileName,
                reportTitle = config.reportTitle,
                facilityName = config.facilityName,
                category = config.category,
                createdAtMs = createdAtMs,
                fileSizeBytes = outputFile.length(),
                pageCount = currentPageNumber,
                rowsCount = rows.size
            )

            val updatedIndex = listOf(info) + loadSavedReports()
            saveReportsIndex(updatedIndex)

            Result.success(info)
        } catch (e: Exception) {
            Result.failure(Exception("Помилка формування PDF-звіту: ${e.localizedMessage}"))
        } finally {
            // Always release native PdfDocument resources
            pdfDocument.close()
        }
    }

    // Renders a single PDF page into a memory-bounded Bitmap for in-app preview
    suspend fun renderPageForPreview(
        fileName: String,
        pageIndex: Int
    ): Pair<Bitmap?, Int> = withContext(Dispatchers.IO) {
        val file = File(reportsDir, fileName)
        if (!file.exists()) return@withContext null to 0

        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount
                    if (count <= 0) return@withContext null to 0
                    val safeIndex = pageIndex.coerceIn(0, count - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val targetWidth = 880
                        val targetHeight = (targetWidth * aspect).toInt().coerceAtLeast(300)
                        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap to count
                    }
                }
            }
        } catch (_: Exception) {
            null to 0
        }
    }

    suspend fun deleteReport(reportId: String): List<GeneratedPdfReportInfo> =
        withContext(Dispatchers.IO) {
            val current = loadSavedReports()
            val target = current.find { it.id == reportId }
            if (target != null) {
                File(reportsDir, target.fileName).delete()
            }
            val remaining = current.filterNot { it.id == reportId }
            saveReportsIndex(remaining)
            remaining
        }

    // =================================================================================
    // PDF Drawing Helpers (Styled Sections, Charts, Diagrams, Dynamic Table, Footers)
    // =================================================================================

    private fun drawTitleBanner(
        canvas: Canvas,
        config: PdfReportUserConfig,
        reportId: String,
        timestamp: String,
        accentColor: Int
    ) {
        val bannerRect = RectF(MARGIN, 34f, PAGE_WIDTH - MARGIN, 118f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(bannerRect, 12f, 12f, bannerPaint)

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(55, 255, 255, 255)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(MARGIN + 14f, 44f, MARGIN + 170f, 62f), 6f, 6f, badgePaint)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("ЗВІТ № $reportId • ${config.category.shortTitle}", MARGIN + 22f, 56f, badgeTextPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(config.reportTitle.take(54), MARGIN + 14f, 82f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(235, 245, 255)
            textSize = 10f
        }
        canvas.drawText(
            "Об'єкт: ${config.facilityName}  |  Період: ${config.reportingPeriod}",
            MARGIN + 14f,
            99f,
            subPaint
        )
        canvas.drawText(
            "Виконавець: ${config.engineerName}  |  Сформовано: $timestamp",
            MARGIN + 14f,
            112f,
            subPaint
        )
    }

    private fun drawKpiSummarySection(
        canvas: Canvas,
        topY: Float,
        totalEnergyKwh: Double,
        avgPowerKw: Double,
        peakPowerKw: Double,
        avgLoadPercent: Int,
        accentColor: Int
    ) {
        val cardGap = 10f
        val cardWidth = (CONTENT_WIDTH - cardGap * 3f) / 4f
        val cardHeight = 58f

        val cards = listOf(
            Triple("Сумарна енергія", String.format(Locale.US, "%.1f кВт·год", totalEnergyKwh), accentColor),
            Triple("Середня потужність", String.format(Locale.US, "%.1f кВт", avgPowerKw), Color.rgb(2, 119, 189)),
            Triple("Пікова потужність", String.format(Locale.US, "%.1f кВт", peakPowerKw), Color.rgb(211, 47, 47)),
            Triple("Середнє завант.", "$avgLoadPercent %", Color.rgb(46, 125, 50))
        )

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 247, 250)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 222, 230)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(95, 105, 115)
            textSize = 9f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 12.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        cards.forEachIndexed { idx, (label, value, colorInt) ->
            val left = MARGIN + idx * (cardWidth + cardGap)
            val rect = RectF(left, topY, left + cardWidth, topY + cardHeight)
            canvas.drawRoundRect(rect, 8f, 8f, bgPaint)
            canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

            // Top accent strip
            val stripPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorInt }
            canvas.drawRect(left + 8f, topY + 2f, left + cardWidth - 8f, topY + 5f, stripPaint)

            canvas.drawText(label, left + 10f, topY + 23f, labelPaint)
            valuePaint.color = colorInt
            canvas.drawText(value, left + 10f, topY + 43f, valuePaint)
        }
    }

    private fun drawChartsAndDiagramsSection(
        canvas: Canvas,
        topY: Float,
        rows: List<FacilityMeasurementRow>,
        accentColor: Int
    ) {
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 40, 50)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Розділ 1. Графік навантаження та діаграма станів обладнання",
            MARGIN,
            topY + 12f,
            sectionTitlePaint
        )

        val boxTop = topY + 20f
        val boxBottom = topY + 232f
        val leftChartRight = MARGIN + 318f
        val rightDiagramLeft = leftChartRight + 12f

        val containerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(250, 251, 253)
            style = Paint.Style.FILL
        }
        val containerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 222, 230)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }

        // Left Box: Combined Bar (Energy) + Line (Power) Chart
        val leftRect = RectF(MARGIN, boxTop, leftChartRight, boxBottom)
        canvas.drawRoundRect(leftRect, 10f, 10f, containerBg)
        canvas.drawRoundRect(leftRect, 10f, 10f, containerBorder)

        val chartHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(55, 65, 75)
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Енергія (стовпчики, кВт·год) та Потужність (лінія, кВт)",
            MARGIN + 10f,
            boxTop + 16f,
            chartHeaderPaint
        )

        val plotLeft = MARGIN + 34f
        val plotRight = leftChartRight - 12f
        val plotTop = boxTop + 28f
        val plotBottom = boxBottom - 26f
        val plotW = plotRight - plotLeft
        val plotH = plotBottom - plotTop

        val plotted = rows.take(8)
        val maxEnergy = (plotted.maxOf { it.energyKwh } * 1.18).toFloat().coerceAtLeast(10f)
        val maxPower = (plotted.maxOf { it.powerKw } * 1.18).toFloat().coerceAtLeast(10f)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(225, 230, 236)
            strokeWidth = 0.8f
        }
        val axisLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 120, 130)
            textSize = 7.5f
        }

        for (step in 0..3) {
            val ratio = step / 3f
            val y = plotBottom - plotH * ratio
            canvas.drawLine(plotLeft, y, plotRight, y, gridPaint)
            val valStr = (maxEnergy * ratio).roundToInt().toString()
            canvas.drawText(valStr, MARGIN + 8f, y + 3f, axisLabelPaint)
        }

        val slotW = plotW / plotted.size.coerceAtLeast(1)
        val barW = (slotW * 0.50f).coerceIn(10f, 26f)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
            style = Paint.Style.FILL
        }
        val xLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(70, 80, 90)
            textSize = 7.2f
            textAlign = Paint.Align.CENTER
        }

        val linePath = Path()
        val pointCenters = mutableListOf<Pair<Float, Float>>()

        plotted.forEachIndexed { idx, item ->
            val cx = plotLeft + slotW * idx + slotW / 2f
            val eNorm = (item.energyKwh.toFloat() / maxEnergy).coerceIn(0f, 1f)
            val barTop = plotBottom - plotH * eNorm
            canvas.drawRoundRect(
                RectF(cx - barW / 2f, barTop, cx + barW / 2f, plotBottom),
                3f,
                3f,
                barPaint
            )

            val shortLabel = item.zoneOrTimeLabel.take(8)
            canvas.drawText(shortLabel, cx, boxBottom - 10f, xLabelPaint)

            val pNorm = (item.powerKw.toFloat() / maxPower).coerceIn(0f, 1f)
            val py = plotBottom - plotH * pNorm
            if (idx == 0) linePath.moveTo(cx, py) else linePath.lineTo(cx, py)
            pointCenters.add(cx to py)
        }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(211, 47, 47)
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawPath(linePath, linePaint)

        val dotOuter = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        val dotInner = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(211, 47, 47) }
        pointCenters.forEach { (cx, py) ->
            canvas.drawCircle(cx, py, 3.6f, dotOuter)
            canvas.drawCircle(cx, py, 2.3f, dotInner)
        }

        // Right Box: Status & Load Distribution Horizontal Diagram
        val rightRect = RectF(rightDiagramLeft, boxTop, PAGE_WIDTH - MARGIN, boxBottom)
        canvas.drawRoundRect(rightRect, 10f, 10f, containerBg)
        canvas.drawRoundRect(rightRect, 10f, 10f, containerBorder)

        canvas.drawText("Розподіл за станами", rightDiagramLeft + 10f, boxTop + 16f, chartHeaderPaint)

        val totalEnergyAll = rows.sumOf { it.energyKwh }.coerceAtLeast(1.0)
        var diagY = boxTop + 34f
        val barAreaWidth = (PAGE_WIDTH - MARGIN) - rightDiagramLeft - 20f

        val diagLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(50, 60, 70)
            textSize = 8.2f
        }
        val diagValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        MeasurementStatus.entries.forEach { st ->
            val matching = rows.filter { it.status == st }
            val sumSt = matching.sumOf { it.energyKwh }
            val share = ((sumSt / totalEnergyAll) * 100.0).roundToInt()

            canvas.drawText("${st.title} (${matching.size})", rightDiagramLeft + 10f, diagY, diagLabelPaint)
            diagValPaint.color = st.pdfColorInt
            canvas.drawText("$share%", rightDiagramLeft + 10f + barAreaWidth - 22f, diagY, diagValPaint)

            val trackTop = diagY + 4f
            val trackRect = RectF(
                rightDiagramLeft + 10f,
                trackTop,
                rightDiagramLeft + 10f + barAreaWidth,
                trackTop + 9f
            )
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(35, Color.red(st.pdfColorInt), Color.green(st.pdfColorInt), Color.blue(st.pdfColorInt))
            }
            canvas.drawRoundRect(trackRect, 4f, 4f, trackPaint)

            val fillW = barAreaWidth * (share / 100f).coerceIn(0f, 1f)
            if (fillW > 1f) {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = st.pdfColorInt }
                canvas.drawRoundRect(
                    RectF(rightDiagramLeft + 10f, trackTop, rightDiagramLeft + 10f + fillW, trackTop + 9f),
                    4f,
                    4f,
                    fillPaint
                )
            }
            diagY += 43f
        }
    }

    private fun drawExplanatorySection(
        canvas: Canvas,
        topY: Float,
        bottomLimitY: Float,
        notesText: String,
        accentColor: Int
    ) {
        val sectionTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(30, 40, 50)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Розділ 2. Пояснювальні матеріали та інженерні висновки",
            MARGIN,
            topY + 12f,
            sectionTitlePaint
        )

        val boxTop = topY + 20f
        val boxRect = RectF(MARGIN, boxTop, PAGE_WIDTH - MARGIN, bottomLimitY)
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(248, 250, 252)
            style = Paint.Style.FILL
        }
        val boxBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 222, 230)
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        canvas.drawRoundRect(boxRect, 10f, 10f, boxBg)
        canvas.drawRoundRect(boxRect, 10f, 10f, boxBorder)

        // Left vertical accent bar inside the explanatory card
        val accentBar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(
            RectF(MARGIN + 8f, boxTop + 10f, MARGIN + 12f, bottomLimitY - 10f),
            2f,
            2f,
            accentBar
        )

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(45, 55, 65)
            textSize = 10.2f
        }
        val maxLineWidth = CONTENT_WIDTH - 34f
        var textY = boxTop + 24f
        val lineHeight = 15f

        val cleanNotes = notesText.trim().ifEmpty { "Пояснювальні примітки відсутні." }
        for (paragraph in cleanNotes.split("\n")) {
            val words = paragraph.split(" ")
            var currentLine = StringBuilder()
            for (word in words) {
                val candidate = if (currentLine.isEmpty()) word else "$currentLine $word"
                if (textPaint.measureText(candidate) <= maxLineWidth) {
                    currentLine = StringBuilder(candidate)
                } else {
                    if (textY <= bottomLimitY - 12f) {
                        canvas.drawText(currentLine.toString(), MARGIN + 20f, textY, textPaint)
                        textY += lineHeight
                    }
                    currentLine = StringBuilder(word)
                }
            }
            if (currentLine.isNotEmpty() && textY <= bottomLimitY - 12f) {
                canvas.drawText(currentLine.toString(), MARGIN + 20f, textY, textPaint)
                textY += lineHeight + 4f
            }
        }
    }

    private fun drawContinuationHeader(
        canvas: Canvas,
        reportTitle: String,
        sectionTitle: String,
        accentColor: Int
    ) {
        val topSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(110, 120, 130)
            textSize = 9f
        }
        canvas.drawText(reportTitle.take(68), MARGIN, 46f, topSubPaint)

        val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(sectionTitle, MARGIN, 66f, secPaint)

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            strokeWidth = 1.6f
        }
        canvas.drawLine(MARGIN, 74f, PAGE_WIDTH - MARGIN, 74f, dividerPaint)
    }

    // Column X offsets for the dynamic telemetry table (total width = 523 pt)
    private fun tableColumnOffsets(): FloatArray {
        return floatArrayOf(
            MARGIN,         // Col 0: № (32)
            MARGIN + 32f,   // Col 1: Зона / Час (136)
            MARGIN + 168f,  // Col 2: Потужність, кВт (72)
            MARGIN + 240f,  // Col 3: Енергія, кВт·год (82)
            MARGIN + 322f,  // Col 4: Напруга, кВ (63)
            MARGIN + 385f,  // Col 5: Завант., % (53)
            MARGIN + 438f   // Col 6: Статус (85 -> ends at 559)
        )
    }

    private fun drawTableHeaderRow(canvas: Canvas, topY: Float, accentColor: Int): Float {
        val height = 28f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + height),
            6f,
            6f,
            bgPaint
        )

        val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val cols = tableColumnOffsets()
        val headers = listOf("№", "Зона / Час", "Потужн., кВт", "Енергія, кВт·год", "Напр., кВ", "Завант.", "Статус")
        headers.forEachIndexed { idx, title ->
            canvas.drawText(title, cols[idx] + 5f, topY + 18f, headerTextPaint)
        }
        return topY + height
    }

    private fun drawMeasurementTableRow(
        canvas: Canvas,
        topY: Float,
        rowHeight: Float,
        rowNumber: Int,
        row: FacilityMeasurementRow,
        isStriped: Boolean
    ): Float {
        if (isStriped) {
            val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(245, 247, 250)
            }
            canvas.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + rowHeight, stripePaint)
        }

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(222, 228, 234)
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN, topY + rowHeight, PAGE_WIDTH - MARGIN, topY + rowHeight, borderPaint)

        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(40, 48, 56)
            textSize = 8.8f
        }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = row.status.pdfColorInt
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val cols = tableColumnOffsets()
        val textY = topY + 17f
        canvas.drawText(rowNumber.toString(), cols[0] + 6f, textY, cellPaint)
        canvas.drawText(row.zoneOrTimeLabel.take(22), cols[1] + 5f, textY, cellPaint)
        canvas.drawText(String.format(Locale.US, "%.1f", row.powerKw), cols[2] + 6f, textY, cellPaint)
        canvas.drawText(String.format(Locale.US, "%.1f", row.energyKwh), cols[3] + 6f, textY, cellPaint)
        canvas.drawText(String.format(Locale.US, "%.2f", row.voltageKv), cols[4] + 6f, textY, cellPaint)
        canvas.drawText("${row.loadPercent}%", cols[5] + 6f, textY, cellPaint)
        canvas.drawText(row.status.title.take(15), cols[6] + 4f, textY, statusPaint)

        return topY + rowHeight
    }

    private fun drawTableTotalsRow(
        canvas: Canvas,
        topY: Float,
        totalEnergyKwh: Double,
        avgPowerKw: Double,
        avgLoadPercent: Int,
        accentColor: Int
    ): Float {
        val height = 28f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(32, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        canvas.drawRect(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + height, bgPaint)

        val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(25, 32, 40)
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cols = tableColumnOffsets()
        val textY = topY + 18f
        canvas.drawText("РАЗОМ / СЕРЕДНЄ:", cols[1] + 5f, textY, boldPaint)
        canvas.drawText(String.format(Locale.US, "Ø %.1f кВт", avgPowerKw), cols[2] + 5f, textY, boldPaint)
        canvas.drawText(String.format(Locale.US, "∑ %.1f", totalEnergyKwh), cols[3] + 5f, textY, boldPaint)
        canvas.drawText("Ø $avgLoadPercent%", cols[5] + 5f, textY, boldPaint)

        return topY + height
    }

    private fun drawApprovalSignOffBlock(
        canvas: Canvas,
        topY: Float,
        config: PdfReportUserConfig,
        timestamp: String,
        totalPages: Int,
        accentColor: Int
    ) {
        val rect = RectF(MARGIN, topY, PAGE_WIDTH - MARGIN, topY + 86f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(245, 248, 252)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        }
        canvas.drawRoundRect(rect, 10f, 10f, bgPaint)
        canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(45, 55, 65)
            textSize = 9.5f
        }

        canvas.drawText("ПІДСУМКОВИЙ ПРОТОКОЛ ТА ВЕРИФІКАЦІЯ ДОКУМЕНТА", MARGIN + 14f, topY + 22f, titlePaint)
        canvas.drawText(
            "Документ сформовано автоматизованою системою моніторингу. Кількість сторінок: $totalPages.",
            MARGIN + 14f,
            topY + 42f,
            textPaint
        )
        canvas.drawText(
            "Відповідальний інженер: ${config.engineerName}   |   Дата підпису: $timestamp",
            MARGIN + 14f,
            topY + 62f,
            textPaint
        )
    }

    private fun drawPageFooter(canvas: Canvas, facilityName: String, pageNumber: Int) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(215, 222, 230)
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 34f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 34f, linePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(120, 130, 140)
            textSize = 8.5f
        }
        canvas.drawText("Внутрішній технічний звіт • $facilityName", MARGIN, PAGE_HEIGHT - 20f, footerPaint)

        val rightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(80, 90, 100)
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Сторінка $pageNumber", PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 20f, rightPaint)
    }

    private fun saveReportsIndex(items: List<GeneratedPdfReportInfo>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("fileName", item.fileName)
                put("reportTitle", item.reportTitle)
                put("facilityName", item.facilityName)
                put("category", item.category.name)
                put("createdAtMs", item.createdAtMs)
                put("fileSizeBytes", item.fileSizeBytes)
                put("pageCount", item.pageCount)
                put("rowsCount", item.rowsCount)
            }
            arr.put(obj)
        }
        metadataIndexFile.writeText(arr.toString(2), Charsets.UTF_8)
    }
}