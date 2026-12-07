package pl.wojciechgunia.pilottoolbox.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.collections.emptyMap

class WeatherRepository(context: Context) {

    private val gson = Gson()
    private val cacheFile = File(context.applicationContext.filesDir, "weather_cache.json")
    private val maxCachedAirports = 7

    private val memoryCache = LinkedHashMap<String, CachedAirportWeather>(16, 0.75f, true)

    private val _weatherMap = MutableStateFlow(emptyMap<String, CachedAirportWeather>())
    val weatherMap: StateFlow<Map<String, CachedAirportWeather>> = _weatherMap.asStateFlow()

    init {
        loadFromDisk()
    }

    private fun loadFromDisk() {
        if (!cacheFile.exists()) return
        try {
            val json = cacheFile.readText(Charsets.UTF_8)
            val type = object : TypeToken<List<CachedAirportWeather>>() {}.type
            val list: List<CachedAirportWeather> = gson.fromJson(json, type) ?: emptyList()
            synchronized(memoryCache) {
                memoryCache.clear()
                list.takeLast(maxCachedAirports).forEach { item ->
                    memoryCache[item.icao.uppercase()] = item
                }
                _weatherMap.value = memoryCache.toMap()
            }
        } catch (_: Exception) {
            // Ignoruj uszkodzony plik cache
        }
    }

    private fun saveToDiskLocked() {
        try {
            val snapshot = memoryCache.values.toList()
            cacheFile.writeText(gson.toJson(snapshot), Charsets.UTF_8)
        } catch (_: Exception) {
            // Ignoruj błędy zapisu na dysk
        }
    }

    fun pruneCache(depIcao: String?, desIcao: String?, recentOtherIcaos: List<String>) {
        val protectedSet = buildSet {
            depIcao?.takeIf { it.length == 4 }?.uppercase()?.let { add(it) }
            desIcao?.takeIf { it.length == 4 }?.uppercase()?.let { add(it) }
            recentOtherIcaos.map { it.trim().uppercase() }.filter { it.length == 4 }.take(5).forEach { add(it) }
        }

        synchronized(memoryCache) {
            val keysToRemove = memoryCache.keys.filter { it !in protectedSet }
            keysToRemove.forEach { memoryCache.remove(it) }

            while (memoryCache.size > maxCachedAirports) {
                val eldestKey = memoryCache.keys.firstOrNull {
                    it !in setOf(depIcao?.uppercase(), desIcao?.uppercase())
                } ?: memoryCache.keys.firstOrNull()
                if (eldestKey != null) memoryCache.remove(eldestKey) else break
            }

            _weatherMap.value = memoryCache.toMap()
            saveToDiskLocked()
        }
    }

    private fun currentDispatchWindowKey(utcNow: LocalDateTime): String? {
        val minute = utcNow.minute
        val slotMinute = when {
            minute in 5..10 -> "05"
            minute in 35..40 -> "35"
            else -> return null
        }
        val hourStr = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH").format(utcNow)
        return "${hourStr}:${slotMinute}"
    }

    private fun shouldFetch(existing: CachedAirportWeather?, nowMs: Long): Boolean {
        if (existing == null || existing.metar == null || existing.taf == null) {
            return true
        }
        val elapsedMs = nowMs - existing.lastFetchedEpochMs
        if (elapsedMs > 30 * 60_000L) {
            return true
        }
        val utcNow = LocalDateTime.now(ZoneOffset.UTC)
        val windowKey = currentDispatchWindowKey(utcNow)
        if (windowKey != null && existing.lastFetchedSlotKey != windowKey) {
            return true
        }
        return false
    }

    suspend fun refreshWeatherIfNeeded(
        icao: String,
        forceRefresh: Boolean = false
    ): CachedAirportWeather? = withContext(Dispatchers.IO) {
        val cleanIcao = icao.trim().uppercase()
        if (cleanIcao.length != 4) return@withContext null

        val nowMs = System.currentTimeMillis()
        val existing = synchronized(memoryCache) { memoryCache[cleanIcao] }

        if (!forceRefresh && !shouldFetch(existing, nowMs)) {
            return@withContext existing
        }

        val fetchedMetar = fetchSingleMetar(cleanIcao) ?: existing?.metar
        val fetchedTaf = fetchSingleTaf(cleanIcao) ?: existing?.taf
        val utcNow = LocalDateTime.now(ZoneOffset.UTC)
        val windowKey = currentDispatchWindowKey(utcNow) ?: existing?.lastFetchedSlotKey

        val updated = CachedAirportWeather(
            icao = cleanIcao,
            metar = fetchedMetar,
            taf = fetchedTaf,
            lastFetchedEpochMs = if (fetchedMetar != null || fetchedTaf != null) nowMs else (existing?.lastFetchedEpochMs ?: 0L),
            lastFetchedReportTime = fetchedMetar?.reportTime ?: existing?.lastFetchedReportTime,
            lastFetchedSlotKey = if (fetchedMetar != null || fetchedTaf != null) windowKey else existing?.lastFetchedSlotKey
        )

        synchronized(memoryCache) {
            memoryCache[cleanIcao] = updated
            while (memoryCache.size > maxCachedAirports) {
                val firstKey = memoryCache.keys.firstOrNull() ?: break
                memoryCache.remove(firstKey)
            }
            _weatherMap.value = memoryCache.toMap()
            saveToDiskLocked()
        }

        updated
    }

    private fun fetchSingleMetar(icao: String): MetarResponseItem? {
        return try {
            val url = URL("https://aviationweather.gov/api/site/metar?ids=$icao&format=json")
            val json = httpGet(url) ?: return null
            val type = object : TypeToken<List<MetarResponseItem>>() {}.type
            val list: List<MetarResponseItem> = gson.fromJson(json, type) ?: emptyList()
            list.firstOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchSingleTaf(icao: String): TafResponseItem? {
        return try {
            val url = URL("https://aviationweather.gov/api/site/taf?ids=$icao&format=json")
            val json = httpGet(url) ?: return null
            val type = object : TypeToken<List<TafResponseItem>>() {}.type
            val list: List<TafResponseItem> = gson.fromJson(json, type) ?: emptyList()
            list.firstOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun httpGet(url: URL): String? {
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8000
            readTimeout = 8000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "PilotToolbox-EFB/1.0")
        }
        return try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn.disconnect()
        }
    }
}