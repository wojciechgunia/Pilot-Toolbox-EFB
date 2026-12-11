package pl.wojciechgunia.pilottoolbox.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class PackCategory(val folderName: String, val label: String) {
    AIRPORTS("airports", "Airports"),
    CHECKLISTS("checklists", "Checklists")
}

data class ImportedPackFile(
    val fileName: String,
    val category: PackCategory,
    val sizeKb: Long,
    val lastModifiedMs: Long,
    val airportsCount: Int = 0,
    val chartsCount: Int = 0,
    val checklistsCount: Int = 0
)

class ContentPackManager(
    private val context: Context,
    private val db: PilotDatabase
) {
    fun getFolder(category: PackCategory): File {
        val dir = File(context.filesDir, category.folderName)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    suspend fun listPacks(category: PackCategory): List<ImportedPackFile> = withContext(Dispatchers.IO) {
        val dir = getFolder(category)
        dir.listFiles { file -> file.isFile && file.extension.equals("json", ignoreCase = true) }
            ?.sortedBy { it.name.lowercase() }
            ?.map { file ->
                val sizeKb = (file.length() / 1024L).coerceAtLeast(1L)
                val parsed = runCatching { parseJsonText(file.readText()) }.getOrNull()
                ImportedPackFile(
                    fileName = file.name,
                    category = category,
                    sizeKb = sizeKb,
                    lastModifiedMs = file.lastModified(),
                    airportsCount = parsed?.airports?.size ?: 0,
                    chartsCount = parsed?.charts?.size ?: 0,
                    checklistsCount = parsed?.checklists?.size ?: 0
                )
            } ?: emptyList()
    }

    suspend fun importOrUpdateFromUri(
        category: PackCategory,
        sourceUri: Uri,
        targetFileName: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }
                ?: error("Cannot read selected file")

            val parsed = parseJsonText(rawJson)
            if (category == PackCategory.AIRPORTS && parsed.airports.isEmpty() && parsed.charts.isEmpty()) {
                error("JSON contains neither 'airports' nor 'charts'")
            }
            if (category == PackCategory.CHECKLISTS && parsed.checklists.isEmpty()) {
                error("JSON contains no valid checklist data")
            }

            val resolvedName = sanitizeJsonFileName(
                targetFileName ?: queryDisplayName(context, sourceUri) ?: "imported_pack.json"
            )
            val destFile = File(getFolder(category), resolvedName)
            destFile.writeText(rawJson)

            rebuildDatabaseFromFiles()
            "Saved $resolvedName"
        }
    }

    suspend fun deletePack(category: PackCategory, fileName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val target = File(getFolder(category), fileName)
            if (target.exists()) {
                target.delete()
            }
            rebuildDatabaseFromFiles()
        }
    }

    /**
     * Przebudowuje bazę z plików w kolejności alfabetycznej nazw plików.
     * Jeśli to samo lotnisko lub chart występuje w wielu paczkach, wygrywa pierwszy alfabetycznie.
     */
    suspend fun rebuildDatabaseFromFiles() = withContext(Dispatchers.IO) {
        val airportFiles = getFolder(PackCategory.AIRPORTS)
            .listFiles { f -> f.isFile && f.extension.equals("json", ignoreCase = true) }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()

        val checklistFiles = getFolder(PackCategory.CHECKLISTS)
            .listFiles { f -> f.isFile && f.extension.equals("json", ignoreCase = true) }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()

        val airportsByIcao = linkedMapOf<String, AirportEntity>()
        val chartsByKey = linkedMapOf<String, ChartEntity>()

        for (file in airportFiles) {
            val parsed = runCatching { parseJsonText(file.readText()) }.getOrNull() ?: continue
            for (apt in parsed.airports) {
                val code = apt.icao.trim().uppercase()
                if (code.length == 4 && !airportsByIcao.containsKey(code)) {
                    airportsByIcao[code] = apt.copy(icao = code)
                }
            }
            for (chart in parsed.charts) {
                val code = chart.airportIcao.trim().uppercase()
                val key = "$code|${chart.type.trim().uppercase()}|${chart.name.trim().uppercase()}"
                if (code.length == 4 && !chartsByKey.containsKey(key)) {
                    chartsByKey[key] = chart.copy(id = 0, airportIcao = code)
                }
            }
        }

        // Filtrujemy charty tak, aby każde airportIcao miało istniejące lotnisko (wymóg ForeignKey)
        val validCharts = chartsByKey.values.filter { airportsByIcao.containsKey(it.airportIcao) }

        val checklistsByCode = linkedMapOf<String, ChecklistEntity>()
        for (file in checklistFiles) {
            val parsed = runCatching { parseJsonText(file.readText()) }.getOrNull() ?: continue
            for (item in parsed.checklists) {
                val code = item.aircraftCode.trim().uppercase()
                if (code.isNotEmpty() && !checklistsByCode.containsKey(code)) {
                    checklistsByCode[code] = item.copy(aircraftCode = code)
                }
            }
        }

        val airportDao = db.airportDao()
        val chartDao = db.chartDao()
        val checklistDao = db.checklistDao()

        chartDao.deleteAll()
        airportDao.deleteAll()
        checklistDao.deleteAll()

        if (airportsByIcao.isNotEmpty()) {
            airportDao.insertAll(airportsByIcao.values.toList())
        }
        if (validCharts.isNotEmpty()) {
            chartDao.insertAll(validCharts)
        }
        if (checklistsByCode.isNotEmpty()) {
            checklistDao.insertAll(checklistsByCode.values.toList())
        }
    }

    private data class ParsedPack(
        val airports: List<AirportEntity>,
        val charts: List<ChartEntity>,
        val checklists: List<ChecklistEntity>
    )

    private fun parseJsonText(raw: String): ParsedPack {
        val trimmed = raw.trim()
        if (trimmed.startsWith("[")) {
            val arr = JSONArray(trimmed)
            return ParsedPack(emptyList(), emptyList(), parseChecklistsArray(arr))
        }

        val root = JSONObject(trimmed)
        val airports = root.optJSONArray("airports")?.let { parseAirportsArray(it) } ?: emptyList()
        val charts = root.optJSONArray("charts")?.let { parseChartsArray(it) } ?: emptyList()

        val checklists = when {
            root.has("checklists") -> {
                val rawField = root.get("checklists")
                if (rawField is JSONArray) {
                    parseChecklistsArray(rawField)
                } else {
                    parseSingleChecklistObject(root)
                }
            }
            root.has("aircraftCode") -> parseSingleChecklistObject(root)
            else -> emptyList()
        }

        return ParsedPack(airports, charts, checklists)
    }

    private fun parseAirportsArray(arr: JSONArray): List<AirportEntity> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val icao = obj.optString("icao").trim().uppercase()
            if (icao.isEmpty()) continue
            add(
                AirportEntity(
                    icao = icao,
                    fullName = obj.optString("fullName", obj.optString("name", "")),
                    country = obj.optString("country", ""),
                    city = obj.optString("city", ""),
                    runways = obj.optString("runways", ""),
                    freqApp = obj.optString("freqApp", ""),
                    freqTwr = obj.optString("freqTwr", ""),
                    freqGnd = obj.optString("freqGnd", ""),
                    freqDel = obj.optString("freqDel", ""),
                    elevation = obj.optString("elevation", ""),
                    ils = obj.optString("ils", "")
                )
            )
        }
    }

    private fun parseChartsArray(arr: JSONArray): List<ChartEntity> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val icao = (if (obj.has("airportIcao")) obj.optString("airportIcao") else obj.optString("icao"))
                .trim()
                .uppercase()
            val url = obj.optString("url").trim()
            if (icao.isEmpty() || url.isEmpty()) continue
            val typeVal = (if (obj.has("type")) obj.optString("type") else obj.optString("category"))
                .trim()
                .uppercase()
                .ifEmpty { "GEN" }
            add(
                ChartEntity(
                    id = 0,
                    airportIcao = icao,
                    name = obj.optString("name", "CHART"),
                    type = typeVal,
                    url = url
                )
            )
        }
    }

    private fun parseSingleChecklistObject(obj: JSONObject): List<ChecklistEntity> {
        val code = obj.optString("aircraftCode").trim().uppercase()
        if (code.isEmpty()) return emptyList()
        val fullName = obj.optString("aircraftFullName", code)
        val jsonPayload = when {
            obj.has("checklistJson") && obj.get("checklistJson") is String -> obj.getString("checklistJson")
            obj.has("phases") -> obj.get("phases").toString()
            obj.has("checklists") -> obj.get("checklists").toString()
            else -> obj.toString()
        }
        return listOf(
            ChecklistEntity(
                aircraftCode = code,
                aircraftFullName = fullName,
                checklistJson = jsonPayload
            )
        )
    }

    private fun parseChecklistsArray(arr: JSONArray): List<ChecklistEntity> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            addAll(parseSingleChecklistObject(obj))
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIdx >= 0 && cursor.moveToFirst()) cursor.getString(nameIdx) else null
        }
    }

    private fun sanitizeJsonFileName(raw: String): String {
        val cleaned = raw.replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        return if (cleaned.endsWith(".json", ignoreCase = true)) cleaned else "$cleaned.json"
    }
}