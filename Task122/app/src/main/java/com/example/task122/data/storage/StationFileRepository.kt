package com.example.task122.data.storage

import android.content.Context
import com.example.task122.data.model.SampleStationDataset
import com.example.task122.data.model.StationEnergyRecord
import com.example.task122.data.model.StationOperationalStatus
import com.example.task122.data.model.StationType
import com.example.task122.data.model.StorageFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// Result wrapper encapsulating loaded records, raw file preview, and non-fatal parsing warnings
sealed interface StorageLoadResult {
    data class Success(
        val records: List<StationEnergyRecord>,
        val rawFileContent: String,
        val infoMessage: String
    ) : StorageLoadResult

    data class Failure(
        val errorMessage: String,
        val rawFileContent: String = ""
    ) : StorageLoadResult
}

// Asynchronous repository managing CSV and complex nested JSON persistence in internal storage
class StationFileRepository(context: Context) {

    private val appContext = context.applicationContext
    private val csvFile = File(appContext.filesDir, StorageFormat.CSV.fileName)
    private val jsonFile = File(appContext.filesDir, StorageFormat.JSON.fileName)

    companion object {
        private const val CSV_HEADER =
            "id;stationName;stationType;dateIso;timeLabel;powerKw;energyKwh;voltageV;status;notes"
    }

    // Initializes internal CSV & JSON files with sample data on first run if missing
    suspend fun ensureInitialized(): Unit = withContext(Dispatchers.IO) {
        if (!csvFile.exists() || !jsonFile.exists()) {
            val initial = SampleStationDataset.createInitialRecords()
            writeCsvInternal(initial)
            writeJsonInternal(initial)
        }
    }

    // Synchronizes the full list of records to both CSV and JSON files asynchronously
    suspend fun saveAllToBothFormats(records: List<StationEnergyRecord>): Result<String> =
        withContext(Dispatchers.IO) {
            try {
                writeCsvInternal(records)
                writeJsonInternal(records)
                Result.success(
                    "Збережено ${records.size} записів у ${StorageFormat.CSV.fileName} та ${StorageFormat.JSON.fileName}"
                )
            } catch (e: IOException) {
                Result.failure(IOException("Помилка запису у внутрішнє сховище: ${e.localizedMessage}"))
            } catch (e: Exception) {
                Result.failure(Exception("Непередбачена помилка серіалізації: ${e.localizedMessage}"))
            }
        }

    // Loads and parses station records from the selected local storage format (CSV or JSON)
    suspend fun loadRecords(format: StorageFormat): StorageLoadResult =
        withContext(Dispatchers.IO) {
            when (format) {
                StorageFormat.CSV -> readFromCsv()
                StorageFormat.JSON -> readFromJson()
            }
        }

    // Reads raw text content of the chosen file for live inspection in UI
    suspend fun readRawFileText(format: StorageFormat): String =
        withContext(Dispatchers.IO) {
            val target = if (format == StorageFormat.CSV) csvFile else jsonFile
            if (!target.exists()) {
                "Файл ${target.name} ще не створено у внутрішньому сховищі."
            } else {
                try {
                    target.readText(Charsets.UTF_8)
                } catch (e: IOException) {
                    "Помилка читання файлу: ${e.localizedMessage}"
                }
            }
        }

    // Resets local files back to clean sample records
    suspend fun resetToDefaultDataset(): StorageLoadResult =
        withContext(Dispatchers.IO) {
            try {
                val defaults = SampleStationDataset.createInitialRecords()
                writeCsvInternal(defaults)
                writeJsonInternal(defaults)
                StorageLoadResult.Success(
                    records = defaults,
                    rawFileContent = jsonFile.readText(Charsets.UTF_8),
                    infoMessage = "Відновлено початковий набір даних у CSV та JSON."
                )
            } catch (e: Exception) {
                StorageLoadResult.Failure("Не вдалося відновити файли: ${e.localizedMessage}")
            }
        }

    // Serializes records into semicolon-delimited CSV with sanitized fields
    private fun writeCsvInternal(records: List<StationEnergyRecord>) {
        val sb = StringBuilder()
        sb.appendLine(CSV_HEADER)
        records.forEach { r ->
            val safeName = sanitizeCsvField(r.stationName)
            val safeNotes = sanitizeCsvField(r.notes)
            sb.appendLine(
                listOf(
                    r.id,
                    safeName,
                    r.stationType.name,
                    r.dateIso,
                    r.timeLabel,
                    String.format(Locale.US, "%.2f", r.powerKw),
                    String.format(Locale.US, "%.2f", r.energyKwh),
                    String.format(Locale.US, "%.1f", r.voltageV),
                    r.status.name,
                    safeNotes
                ).joinToString(";")
            )
        }
        csvFile.writeText(sb.toString(), Charsets.UTF_8)
    }

    // Serializes records into a structured nested JSON document with summary metadata
    private fun writeJsonInternal(records: List<StationEnergyRecord>) {
        val totalEnergy = records.sumOf { it.energyKwh }
        val avgPower = if (records.isEmpty()) 0.0 else records.map { it.powerKw }.average()
        val peakPower = records.maxOfOrNull { it.powerKw } ?: 0.0

        val summaryObj = JSONObject().apply {
            put("totalEnergyKwh", (totalEnergy * 100.0).roundToInt() / 100.0)
            put("averagePowerKw", (avgPower * 100.0).roundToInt() / 100.0)
            put("peakPowerKw", (peakPower * 100.0).roundToInt() / 100.0)
        }

        val recordsArray = JSONArray()
        records.forEach { r ->
            val stationObj = JSONObject().apply {
                put("name", r.stationName)
                put("type", r.stationType.name)
                put("typeTitle", r.stationType.title)
            }
            val timestampObj = JSONObject().apply {
                put("date", r.dateIso)
                put("time", r.timeLabel)
            }
            val metricsObj = JSONObject().apply {
                put("powerKw", r.powerKw)
                put("energyKwh", r.energyKwh)
                put("voltageV", r.voltageV)
            }
            val itemObj = JSONObject().apply {
                put("id", r.id)
                put("station", stationObj)
                put("timestamp", timestampObj)
                put("metrics", metricsObj)
                put("status", r.status.name)
                put("notes", r.notes)
            }
            recordsArray.put(itemObj)
        }

        val root = JSONObject().apply {
            put("schemaVersion", "1.0")
            put("facilityRegion", "Енерговузол №3 — Індивідуальне завдання")
            put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date()))
            put("totalRecords", records.size)
            put("summary", summaryObj)
            put("records", recordsArray)
        }

        jsonFile.writeText(root.toString(2), Charsets.UTF_8)
    }

    // Parses CSV file with line-by-line validation and error resilience
    private fun readFromCsv(): StorageLoadResult {
        if (!csvFile.exists()) {
            return StorageLoadResult.Failure(
                errorMessage = "CSV-файл (${csvFile.name}) не знайдено у внутрішньому сховищі."
            )
        }
        return try {
            val rawText = csvFile.readText(Charsets.UTF_8)
            val lines = rawText.lines().filter { it.isNotBlank() }
            if (lines.isEmpty()) {
                return StorageLoadResult.Failure(
                    errorMessage = "CSV-файл порожній.",
                    rawFileContent = rawText
                )
            }

            val parsedList = mutableListOf<StationEnergyRecord>()
            var skippedRows = 0

            lines.drop(1).forEach { line ->
                val parts = line.split(";")
                if (parts.size < 9) {
                    skippedRows++
                    return@forEach
                }
                try {
                    val id = parts[0].trim()
                    val name = parts[1].trim()
                    val type = StationType.valueOf(parts[2].trim())
                    val dateIso = parts[3].trim()
                    val timeLabel = parts[4].trim()
                    val powerKw = parts[5].trim().toDouble()
                    val energyKwh = parts[6].trim().toDouble()
                    val voltageV = parts[7].trim().toDouble()
                    val status = StationOperationalStatus.valueOf(parts[8].trim())
                    val notes = parts.getOrElse(9) { "" }.trim()

                    if (id.isEmpty() || name.isEmpty() || powerKw < 0.0 || energyKwh < 0.0) {
                        skippedRows++
                    } else {
                        parsedList.add(
                            StationEnergyRecord(
                                id = id,
                                stationName = name,
                                stationType = type,
                                dateIso = dateIso,
                                timeLabel = timeLabel,
                                powerKw = powerKw,
                                energyKwh = energyKwh,
                                voltageV = voltageV,
                                status = status,
                                notes = notes
                            )
                        )
                    }
                } catch (_: Exception) {
                    skippedRows++
                }
            }

            val statusMsg = if (skippedRows > 0) {
                "Зчитано з CSV: ${parsedList.size} записів (пропущено пошкоджених рядків: $skippedRows)."
            } else {
                "Успішно зчитано з CSV (${csvFile.name}): ${parsedList.size} записів."
            }

            StorageLoadResult.Success(
                records = parsedList,
                rawFileContent = rawText,
                infoMessage = statusMsg
            )
        } catch (e: IOException) {
            StorageLoadResult.Failure("Помилка доступу до CSV-файлу: ${e.localizedMessage}")
        } catch (e: Exception) {
            StorageLoadResult.Failure("Помилка розбору CSV: ${e.localizedMessage}")
        }
    }

    // Deserializes nested JSON structure with strict field validation and JSONException handling
    private fun readFromJson(): StorageLoadResult {
        if (!jsonFile.exists()) {
            return StorageLoadResult.Failure(
                errorMessage = "JSON-файл (${jsonFile.name}) не знайдено у внутрішньому сховищі."
            )
        }
        return try {
            val rawText = jsonFile.readText(Charsets.UTF_8)
            val root = JSONObject(rawText)
            val recordsArray = root.getJSONArray("records")

            val parsedList = mutableListOf<StationEnergyRecord>()
            var skippedItems = 0

            for (i in 0 until recordsArray.length()) {
                try {
                    val obj = recordsArray.getJSONObject(i)
                    val id = obj.getString("id")
                    val stationObj = obj.getJSONObject("station")
                    val timestampObj = obj.getJSONObject("timestamp")
                    val metricsObj = obj.getJSONObject("metrics")

                    val name = stationObj.getString("name")
                    val type = StationType.valueOf(stationObj.getString("type"))
                    val dateIso = timestampObj.getString("date")
                    val timeLabel = timestampObj.getString("time")
                    val powerKw = metricsObj.getDouble("powerKw")
                    val energyKwh = metricsObj.getDouble("energyKwh")
                    val voltageV = metricsObj.optDouble("voltageV", 380.0)
                    val status = StationOperationalStatus.valueOf(obj.getString("status"))
                    val notes = obj.optString("notes", "")

                    parsedList.add(
                        StationEnergyRecord(
                            id = id,
                            stationName = name,
                            stationType = type,
                            dateIso = dateIso,
                            timeLabel = timeLabel,
                            powerKw = powerKw,
                            energyKwh = energyKwh,
                            voltageV = voltageV,
                            status = status,
                            notes = notes
                        )
                    )
                } catch (_: Exception) {
                    skippedItems++
                }
            }

            val msg = if (skippedItems > 0) {
                "Десеріалізовано з JSON: ${parsedList.size} записів (пропущено некоректних об'єктів: $skippedItems)."
            } else {
                "Успішно десеріалізовано з JSON (${jsonFile.name}): ${parsedList.size} записів."
            }

            StorageLoadResult.Success(
                records = parsedList,
                rawFileContent = rawText,
                infoMessage = msg
            )
        } catch (e: JSONException) {
            StorageLoadResult.Failure("Помилка структури JSON-файлу: ${e.localizedMessage}")
        } catch (e: IOException) {
            StorageLoadResult.Failure("Помилка читання JSON-файлу: ${e.localizedMessage}")
        }
    }

    private fun sanitizeCsvField(value: String): String {
        return value.replace(";", ",").replace("\n", " ").replace("\r", " ").trim()
    }
}