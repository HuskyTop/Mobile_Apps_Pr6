package com.example.task123.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.task123.data.cache.MediaBitmapAndDocCache
import com.example.task123.data.model.EnergyFacility
import com.example.task123.data.model.EnergyMediaItem
import com.example.task123.data.model.EnergyMediaType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

// Repository handling file ingestion, image downsampling, PDF/DOCX generation & preview, and metadata persistence
class EnergyMediaRepository(context: Context) {

    private val appContext = context.applicationContext
    private val mediaDir = File(appContext.filesDir, "energy_media").apply { mkdirs() }
    private val indexFile = File(mediaDir, "media_index.json")
    val cache = MediaBitmapAndDocCache()

    // Populates initial photos, PDF, and DOCX documents on first launch so gallery & preview work immediately
    suspend fun ensureInitialized(): List<EnergyMediaItem> = withContext(Dispatchers.IO) {
        if (indexFile.exists()) {
            val loaded = readIndexJson()
            if (loaded.isNotEmpty()) return@withContext loaded
        }

        val now = System.currentTimeMillis()
        val initialItems = listOf(
            createSamplePhotoInternal(
                title = "Панорама сонячних панелей СЕС-1",
                facility = EnergyFacility.SOLAR_SOUTH,
                timestampMs = now - 3600_000L * 26,
                accentColor = android.graphics.Color.rgb(2, 119, 189)
            ),
            createSamplePdfInternal(
                title = "Акт тепловізійного огляду ВЕС-2",
                facility = EnergyFacility.WIND_COAST,
                timestampMs = now - 3600_000L * 14
            ),
            createSampleDocxInternal(
                title = "Регламент обслуговування ПС-330",
                facility = EnergyFacility.SUBSTATION_KYIV,
                timestampMs = now - 3600_000L * 5
            ),
            createSamplePhotoInternal(
                title = "Трансформаторний вузол ГЕС-4",
                facility = EnergyFacility.HYDRO_DNIPRO,
                timestampMs = now - 1800_000L,
                accentColor = android.graphics.Color.rgb(0, 131, 143)
            )
        )
        writeIndexJson(initialItems)
        initialItems
    }

    // Imports a user-selected Photo, PDF, or DOCX from system picker (OpenDocument) into internal storage
    suspend fun importFromUri(
        uri: Uri,
        facility: EnergyFacility
    ): Result<EnergyMediaItem> = withContext(Dispatchers.IO) {
        try {
            val mimeType = appContext.contentResolver.getType(uri).orEmpty()
            val originalName = queryDisplayName(uri) ?: "Файл_${System.currentTimeMillis()}"
            val mediaType = resolveMediaType(mimeType, originalName)

            val itemId = "MED-${UUID.randomUUID().toString().take(6).uppercase()}"
            val cleanBaseTitle = originalName.substringBeforeLast('.').ifBlank { originalName }

            val item = when (mediaType) {
                EnergyMediaType.PHOTO -> {
                    saveOptimizedPhotoFromUri(
                        uri = uri,
                        itemId = itemId,
                        title = cleanBaseTitle,
                        facility = facility
                    )
                }

                EnergyMediaType.PDF -> {
                    val destFile = File(mediaDir, "$itemId.pdf")
                    copyUriToFile(uri, destFile)
                    val pageCount = countPdfPages(destFile)
                    EnergyMediaItem(
                        id = itemId,
                        displayTitle = cleanBaseTitle,
                        storedFileName = destFile.name,
                        mediaType = EnergyMediaType.PDF,
                        facility = facility,
                        addedTimestampMs = System.currentTimeMillis(),
                        fileSizeBytes = destFile.length(),
                        dimensionsOrPagesInfo = "$pageCount стор.",
                        optimizationNote = "PDF-документ збережено у внутрішньому сховищі"
                    )
                }

                EnergyMediaType.DOCX -> {
                    val destFile = File(mediaDir, "$itemId.docx")
                    copyUriToFile(uri, destFile)
                    val extracted = parseDocxText(destFile)
                    cache.putDocxText(itemId, extracted)
                    val paragraphsCount = extracted.lines().count { it.isNotBlank() }.coerceAtLeast(1)
                    EnergyMediaItem(
                        id = itemId,
                        displayTitle = cleanBaseTitle,
                        storedFileName = destFile.name,
                        mediaType = EnergyMediaType.DOCX,
                        facility = facility,
                        addedTimestampMs = System.currentTimeMillis(),
                        fileSizeBytes = destFile.length(),
                        dimensionsOrPagesInfo = "$paragraphsCount абз.",
                        optimizationNote = "DOCX проіндексовано та закешовано"
                    )
                }
            }

            val updated = listOf(item) + readIndexJson()
            writeIndexJson(updated)
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(Exception("Не вдалося імпортувати файл: ${e.localizedMessage}"))
        }
    }

    // Generates a realistic sample file (Photo, PDF, or DOCX) for the chosen facility
    suspend fun generateSampleAsset(
        type: EnergyMediaType,
        facility: EnergyFacility
    ): Result<EnergyMediaItem> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val item = when (type) {
                EnergyMediaType.PHOTO -> createSamplePhotoInternal(
                    title = "Фотоогляд: ${facility.shortTitle}",
                    facility = facility,
                    timestampMs = now,
                    accentColor = android.graphics.Color.rgb(21, 101, 192)
                )

                EnergyMediaType.PDF -> createSamplePdfInternal(
                    title = "Протокол вимірювань ${facility.shortTitle}",
                    facility = facility,
                    timestampMs = now
                )

                EnergyMediaType.DOCX -> createSampleDocxInternal(
                    title = "Технічний звіт ${facility.shortTitle}",
                    facility = facility,
                    timestampMs = now
                )
            }
            val updated = listOf(item) + readIndexJson()
            writeIndexJson(updated)
            Result.success(item)
        } catch (e: Exception) {
            Result.failure(Exception("Помилка створення тестового файлу: ${e.localizedMessage}"))
        }
    }

    // Renames the display title of a media item and persists the updated index
    suspend fun renameMediaItem(itemId: String, newTitle: String): List<EnergyMediaItem> =
        withContext(Dispatchers.IO) {
            val cleanTitle = newTitle.trim()
            val updated = readIndexJson().map { item ->
                if (item.id == itemId && cleanTitle.isNotEmpty()) {
                    item.copy(displayTitle = cleanTitle)
                } else {
                    item
                }
            }
            writeIndexJson(updated)
            updated
        }

    // Deletes both physical file and metadata entry, evicting cached bitmaps
    suspend fun deleteMediaItem(itemId: String): List<EnergyMediaItem> =
        withContext(Dispatchers.IO) {
            val current = readIndexJson()
            val target = current.find { it.id == itemId }
            if (target != null) {
                File(mediaDir, target.storedFileName).delete()
                cache.evictItem(itemId)
            }
            val remaining = current.filterNot { it.id == itemId }
            writeIndexJson(remaining)
            remaining
        }

    // Loads an optimized Bitmap (thumbnail or full preview) using inSampleSize and LRU cache
    suspend fun loadOptimizedBitmap(
        item: EnergyMediaItem,
        isThumbnail: Boolean
    ): Bitmap? = withContext(Dispatchers.IO) {
        val targetMaxPx = if (isThumbnail) 360 else 1280
        val cacheKey = "${item.id}_${if (isThumbnail) "thumb" else "full"}"

        cache.getBitmap(cacheKey)?.let { return@withContext it }

        val file = File(mediaDir, item.storedFileName)
        if (!file.exists()) return@withContext null

        val decoded: Bitmap? = when (item.mediaType) {
            EnergyMediaType.PHOTO -> decodeSampledBitmapFromFile(file, targetMaxPx, targetMaxPx)
            EnergyMediaType.PDF -> renderPdfPageBitmap(file, pageIndex = 0, targetWidthPx = targetMaxPx).first
            EnergyMediaType.DOCX -> null
        }

        if (decoded != null) {
            cache.putBitmap(cacheKey, decoded)
        }
        decoded
    }

    // Renders a specific page of a PDF document using Android PdfRenderer with LRU caching
    suspend fun loadPdfPage(
        item: EnergyMediaItem,
        pageIndex: Int
    ): Pair<Bitmap?, Int> = withContext(Dispatchers.IO) {
        val file = File(mediaDir, item.storedFileName)
        if (!file.exists()) return@withContext null to 0

        val totalPages = countPdfPages(file).coerceAtLeast(1)
        val safePage = pageIndex.coerceIn(0, totalPages - 1)
        val cacheKey = "${item.id}_pdf_p$safePage"

        cache.getBitmap(cacheKey)?.let { return@withContext it to totalPages }

        val (bmp, count) = renderPdfPageBitmap(file, safePage, targetWidthPx = 1080)
        if (bmp != null) {
            cache.putBitmap(cacheKey, bmp)
        }
        bmp to count
    }

    // Extracts and caches text content from a .docx archive (word/document.xml)
    suspend fun loadDocxContent(item: EnergyMediaItem): String = withContext(Dispatchers.IO) {
        cache.getDocxText(item.id)?.let { return@withContext it }
        val file = File(mediaDir, item.storedFileName)
        if (!file.exists()) return@withContext "Файл DOCX не знайдено у сховищі."

        val text = parseDocxText(file)
        cache.putDocxText(item.id, text)
        text
    }

    // Two-pass Bitmap decoding with inJustDecodeBounds + inSampleSize to prevent OOM and optimize speed
    private fun saveOptimizedPhotoFromUri(
        uri: Uri,
        itemId: String,
        title: String,
        facility: EnergyFacility
    ): EnergyMediaItem {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }

        val origW = boundsOptions.outWidth.coerceAtLeast(1)
        val origH = boundsOptions.outHeight.coerceAtLeast(1)
        val sampleSize = calculateInSampleSize(origW, origH, reqWidth = 1280, reqHeight = 1280)

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
        }

        val sampledBitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: throw IllegalStateException("Не вдалося декодувати зображення")

        val destFile = File(mediaDir, "$itemId.jpg")
        FileOutputStream(destFile).use { out ->
            sampledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }

        val finalW = sampledBitmap.width
        val finalH = sampledBitmap.height
        cache.putBitmap("${itemId}_full", sampledBitmap)

        return EnergyMediaItem(
            id = itemId,
            displayTitle = title,
            storedFileName = destFile.name,
            mediaType = EnergyMediaType.PHOTO,
            facility = facility,
            addedTimestampMs = System.currentTimeMillis(),
            fileSizeBytes = destFile.length(),
            dimensionsOrPagesInfo = "${finalW}×${finalH} px",
            optimizationNote = "Стиснуто з ${origW}×${origH} (inSampleSize=$sampleSize, JPEG 85%)"
        )
    }

    private fun decodeSampledBitmapFromFile(file: File, reqWidth: Int, reqHeight: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        opts.inSampleSize = calculateInSampleSize(opts.outWidth, opts.outHeight, reqWidth, reqHeight)
        opts.inJustDecodeBounds = false
        opts.inPreferredConfig = Bitmap.Config.RGB_565
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    private fun calculateInSampleSize(rawW: Int, rawH: Int, reqWidth: Int, reqHeight: Int): Int {
        var inSampleSize = 1
        if (rawH > reqHeight || rawW > reqWidth) {
            val halfH = rawH / 2
            val halfW = rawW / 2
            while ((halfH / inSampleSize) >= reqHeight && (halfW / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun renderPdfPageBitmap(
        file: File,
        pageIndex: Int,
        targetWidthPx: Int
    ): Pair<Bitmap?, Int> {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount
                    if (count <= 0) return null to 0
                    val safeIdx = pageIndex.coerceIn(0, count - 1)
                    renderer.openPage(safeIdx).use { page ->
                        val ratio = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                        val outW = targetWidthPx.coerceAtLeast(240)
                        val outH = (outW * ratio).toInt().coerceAtLeast(240)
                        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap to count
                    }
                }
            }
        } catch (_: Exception) {
            null to 0
        }
    }

    private fun countPdfPages(file: File): Int {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    renderer.pageCount
                }
            }
        } catch (_: Exception) {
            1
        }
    }

    // Extracts readable paragraphs from word/document.xml inside any .docx ZIP archive
    private fun parseDocxText(file: File): String {
        return try {
            ZipInputStream(FileInputStream(file)).use { zip ->
                var entry: ZipEntry? = zip.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        return extractParagraphsFromXml(zip)
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            "У DOCX-архіві не знайдено файл word/document.xml."
        } catch (e: Exception) {
            "Помилка читання DOCX-документа: ${e.localizedMessage}"
        }
    }

    private fun extractParagraphsFromXml(inputStream: InputStream): String {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(inputStream, "UTF-8")

        val fullText = StringBuilder()
        val paragraphBuilder = StringBuilder()
        var eventType = parser.eventType

        while (eventType != XmlPullParser.END_DOCUMENT) {
            val tagName = parser.name.orEmpty()
            if (eventType == XmlPullParser.START_TAG && (tagName == "w:t" || tagName == "t")) {
                paragraphBuilder.append(parser.nextText())
            } else if (eventType == XmlPullParser.END_TAG && (tagName == "w:p" || tagName == "p")) {
                val line = paragraphBuilder.toString().trim()
                if (line.isNotEmpty()) {
                    fullText.appendLine(line)
                    fullText.appendLine()
                }
                paragraphBuilder.clear()
            }
            eventType = parser.next()
        }
        return fullText.toString().trim().ifEmpty { "Документ DOCX не містить текстових абзаців." }
    }

    // Creates a realistic facility inspection photo saved as optimized JPEG
    private fun createSamplePhotoInternal(
        title: String,
        facility: EnergyFacility,
        timestampMs: Long,
        accentColor: Int
    ): EnergyMediaItem {
        val itemId = "MED-${UUID.randomUUID().toString().take(6).uppercase()}"
        val w = 1280
        val h = 800
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                w.toFloat(),
                h.toFloat(),
                accentColor,
                android.graphics.Color.rgb(24, 42, 68),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Draw stylized solar/grid panels & telemetry overlay
        val panelPaint = Paint().apply {
            color = android.graphics.Color.argb(65, 255, 255, 255)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint().apply {
            color = android.graphics.Color.argb(180, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        for (col in 0..3) {
            for (row in 0..1) {
                val left = 110f + col * 270f
                val top = 280f + row * 190f
                canvas.drawRect(left, top, left + 230f, top + 150f, panelPaint)
                canvas.drawRect(left, top, left + 230f, top + 150f, borderPaint)
            }
        }

        val titlePaint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 46f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = android.graphics.Color.rgb(210, 235, 255)
            textSize = 30f
            isAntiAlias = true
        }
        canvas.drawText(facility.title, 110f, 130f, titlePaint)
        canvas.drawText("${facility.location} • Потужність: 330 кВ / 48.5 МВт", 110f, 185f, subPaint)
        canvas.drawText("Знімок інспекції: $title", 110f, 725f, subPaint)

        val destFile = File(mediaDir, "$itemId.jpg")
        FileOutputStream(destFile).use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        cache.putBitmap("${itemId}_full", bmp)

        return EnergyMediaItem(
            id = itemId,
            displayTitle = title,
            storedFileName = destFile.name,
            mediaType = EnergyMediaType.PHOTO,
            facility = facility,
            addedTimestampMs = timestampMs,
            fileSizeBytes = destFile.length(),
            dimensionsOrPagesInfo = "${w}×${h} px",
            optimizationNote = "Оптимізований JPEG 85% (кешування inSampleSize)"
        )
    }

    // Creates a multi-page technical inspection PDF using Android PdfDocument
    private fun createSamplePdfInternal(
        title: String,
        facility: EnergyFacility,
        timestampMs: Long
    ): EnergyMediaItem {
        val itemId = "MED-${UUID.randomUUID().toString().take(6).uppercase()}"
        val destFile = File(mediaDir, "$itemId.pdf")
        val pdfDoc = PdfDocument()

        val headerPaint = Paint().apply {
            color = android.graphics.Color.rgb(2, 119, 189)
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = android.graphics.Color.DKGRAY
            textSize = 13f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = android.graphics.Color.LTGRAY
            strokeWidth = 1.5f
        }

        // Page 1
        val page1 = pdfDoc.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
        page1.canvas.apply {
            drawText("ТЕХНІЧНИЙ ПРОТОКОЛ ОБСТЕЖЕННЯ (Стор. 1/2)", 42f, 64f, headerPaint)
            drawLine(42f, 78f, 553f, 78f, linePaint)
            drawText("Об'єкт: ${facility.title}", 42f, 112f, bodyPaint)
            drawText("Розташування: ${facility.location}", 42f, 136f, bodyPaint)
            drawText("Документ: $title", 42f, 160f, bodyPaint)
            drawText("1. Виміряна напруга шини: 331.4 кВ (норма: 315–345 кВ)", 42f, 205f, bodyPaint)
            drawText("2. Температура контактних з'єднань: +38.2 °C (без перегріву)", 42f, 232f, bodyPaint)
            drawText("3. Коефіцієнт потужності cos(φ): 0.98", 42f, 259f, bodyPaint)
            drawText("Висновок комісії: обладнання допущено до штатної експлуатації.", 42f, 305f, bodyPaint)
        }
        pdfDoc.finishPage(page1)

        // Page 2
        val page2 = pdfDoc.startPage(PdfDocument.PageInfo.Builder(595, 842, 2).create())
        page2.canvas.apply {
            drawText("ГРАФІК КОНТРОЛЬНИХ ЗАМІРІВ (Стор. 2/2)", 42f, 64f, headerPaint)
            drawLine(42f, 78f, 553f, 78f, linePaint)
            drawText("Зміна 08:00 — Навантаження 74% • Температура масла 44 °C", 42f, 118f, bodyPaint)
            drawText("Зміна 14:00 — Навантаження 86% • Температура масла 49 °C", 42f, 146f, bodyPaint)
            drawText("Зміна 20:00 — Навантаження 91% • Температура масла 52 °C", 42f, 174f, bodyPaint)
            drawText("Підпис інженера диспетчерської служби: затверджено.", 42f, 224f, bodyPaint)
        }
        pdfDoc.finishPage(page2)

        FileOutputStream(destFile).use { out -> pdfDoc.writeTo(out) }
        pdfDoc.close()

        return EnergyMediaItem(
            id = itemId,
            displayTitle = title,
            storedFileName = destFile.name,
            mediaType = EnergyMediaType.PDF,
            facility = facility,
            addedTimestampMs = timestampMs,
            fileSizeBytes = destFile.length(),
            dimensionsOrPagesInfo = "2 стор.",
            optimizationNote = "Вбудований PDF-рендеринг із кешуванням сторінок"
        )
    }

    // Creates a valid .docx OpenXML archive containing word/document.xml
    private fun createSampleDocxInternal(
        title: String,
        facility: EnergyFacility,
        timestampMs: Long
    ): EnergyMediaItem {
        val itemId = "MED-${UUID.randomUUID().toString().take(6).uppercase()}"
        val destFile = File(mediaDir, "$itemId.docx")

        val contentTypesXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
            </Types>
        """.trimIndent()

        val relsXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()

        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:body>
                <w:p><w:r><w:t>$title</w:t></w:r></w:p>
                <w:p><w:r><w:t>Енергетичний об'єкт: ${facility.title} (${facility.location})</w:t></w:r></w:p>
                <w:p><w:r><w:t>1. Перевірено стан силових вимикачів, релейного захисту та телемеханіки.</w:t></w:r></w:p>
                <w:p><w:r><w:t>2. Рівень ізоляції та контур заземлення відповідають нормам ПУЕ.</w:t></w:r></w:p>
                <w:p><w:r><w:t>3. Рекомендовано наступний плановий огляд через 30 календарних днів.</w:t></w:r></w:p>
              </w:body>
            </w:document>
        """.trimIndent()

        ZipOutputStream(FileOutputStream(destFile)).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write(contentTypesXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("_rels/.rels"))
            zip.write(relsXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("word/document.xml"))
            zip.write(documentXml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }

        val parsedText = parseDocxText(destFile)
        cache.putDocxText(itemId, parsedText)

        return EnergyMediaItem(
            id = itemId,
            displayTitle = title,
            storedFileName = destFile.name,
            mediaType = EnergyMediaType.DOCX,
            facility = facility,
            addedTimestampMs = timestampMs,
            fileSizeBytes = destFile.length(),
            dimensionsOrPagesInfo = "5 абз.",
            optimizationNote = "DOCX-документ із кешуванням тексту"
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        appContext.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIdx != -1 && cursor.moveToFirst()) {
                return cursor.getString(nameIdx)
            }
        }
        return uri.lastPathSegment
    }

    private fun resolveMediaType(mimeType: String, fileName: String): EnergyMediaType {
        val lower = fileName.lowercase(Locale.US)
        return when {
            mimeType.startsWith("image/") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") ->
                EnergyMediaType.PHOTO
            mimeType == "application/pdf" || lower.endsWith(".pdf") ->
                EnergyMediaType.PDF
            else ->
                EnergyMediaType.DOCX
        }
    }

    private fun copyUriToFile(uri: Uri, destFile: File) {
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output)
            }
        } ?: throw IllegalStateException("Не вдалося відкрити потік обраного файлу")
    }

    private fun writeIndexJson(items: List<EnergyMediaItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("displayTitle", item.displayTitle)
                put("storedFileName", item.storedFileName)
                put("mediaType", item.mediaType.name)
                put("facility", item.facility.name)
                put("addedTimestampMs", item.addedTimestampMs)
                put("fileSizeBytes", item.fileSizeBytes)
                put("dimensionsOrPagesInfo", item.dimensionsOrPagesInfo)
                put("optimizationNote", item.optimizationNote)
            }
            arr.put(obj)
        }
        indexFile.writeText(arr.toString(2), Charsets.UTF_8)
    }

    private fun readIndexJson(): List<EnergyMediaItem> {
        if (!indexFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(indexFile.readText(Charsets.UTF_8))
            val list = mutableListOf<EnergyMediaItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val storedName = obj.getString("storedFileName")
                if (!File(mediaDir, storedName).exists()) continue
                list.add(
                    EnergyMediaItem(
                        id = obj.getString("id"),
                        displayTitle = obj.getString("displayTitle"),
                        storedFileName = storedName,
                        mediaType = EnergyMediaType.valueOf(obj.getString("mediaType")),
                        facility = EnergyFacility.valueOf(obj.getString("facility")),
                        addedTimestampMs = obj.getLong("addedTimestampMs"),
                        fileSizeBytes = obj.getLong("fileSizeBytes"),
                        dimensionsOrPagesInfo = obj.optString("dimensionsOrPagesInfo", ""),
                        optimizationNote = obj.optString("optimizationNote", "")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }
}