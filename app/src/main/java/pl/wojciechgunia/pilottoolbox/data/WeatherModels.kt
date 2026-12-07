package pl.wojciechgunia.pilottoolbox.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class MetarCloud(
    val cover: String? = null,
    val base: Int? = null
)

data class MetarResponseItem(
    val icaoId: String = "",
    val reportTime: String? = null,
    val obsTime: Long? = null,
    val temp: Double? = null,
    val dewp: Double? = null,
    val wdir: Int? = null, // null lub 0/VRB w zależności od depeszy
    val wspd: Int? = null,
    val wgst: Int? = null,
    val visib: String? = null, // AWC zwraca czasem liczbę, czasem np. "1.06" lub "6+"
    val altim: Double? = null,
    val wxString: String? = null,
    val rawOb: String? = null,
    val cover: String? = null,
    val clouds: List<MetarCloud>? = null,
    val fltCat: String? = null
) {
    fun visibilityKm(): Double? {
        val raw = visib?.trim()?.removeSuffix("+") ?: return null
        val miles = raw.toDoubleOrNull() ?: return null
        return miles * 1.60934
    }

    fun ceilingFt(): Int? {
        val ceilingLayers = clouds.orEmpty()
            .filter { it.cover in listOf("BKN", "OVC", "VV") && it.base != null }
        return ceilingLayers.minOfOrNull { it.base!! }
    }

    fun computedFlightCategory(): String {
        val explicit = fltCat?.trim()?.uppercase()
        if (!explicit.isNullOrEmpty()) return explicit

        val visKm = visibilityKm() ?: 99.0
        val ceil = ceilingFt() ?: 99999
        return when {
            ceil < 500 || visKm < 1.6 -> "LIFR"
            ceil < 1000 || visKm < 4.8 -> "IFR"
            ceil <= 3000 || visKm <= 8.0 -> "MVFR"
            else -> "VFR"
        }
    }
}

data class TafCloud(
    val cover: String? = null,
    val base: Int? = null,
    val type: String? = null
)

data class TafForecastPeriod(
    val timeFrom: Long? = null,
    val timeTo: Long? = null,
    val timeBec: Long? = null,
    val fcstChange: String? = null, // TEMPO, BECMG, FM
    val probability: Int? = null, // np. 30, 40
    val wdir: Int? = null,
    val wspd: Int? = null,
    val wgst: Int? = null,
    val visib: String? = null,
    val wxString: String? = null,
    val clouds: List<TafCloud>? = null
) {
    fun visibilityKm(): Double? {
        val raw = visib?.trim()?.removeSuffix("+") ?: return null
        val miles = raw.toDoubleOrNull() ?: return null
        return miles * 1.60934
    }

    fun ceilingFt(): Int? {
        return clouds.orEmpty()
            .filter { it.cover in listOf("BKN", "OVC", "VV") && it.base != null }
            .minOfOrNull { it.base!! }
    }

    fun computedFlightCategory(): String {
        val visKm = visibilityKm() ?: 99.0
        val ceil = ceilingFt() ?: 99999
        return when {
            ceil < 500 || visKm < 1.6 -> "LIFR"
            ceil < 1000 || visKm < 4.8 -> "IFR"
            ceil <= 3000 || visKm <= 8.0 -> "MVFR"
            else -> "VFR"
        }
    }
}

data class TafResponseItem(
    val icaoId: String = "",
    val issueTime: String? = null,
    val validTimeFrom: Long? = null,
    val validTimeTo: Long? = null,
    val rawTAF: String? = null,
    val fcsts: List<TafForecastPeriod>? = null
)

data class HourlyTafSlot(
    val epochSeconds: Long,
    val dayShort: String,
    val hourLabel: String,
    val probLabel: String?, // np. "PROB30" lub "PROB40"
    val fltCat: String,
    val visKmText: String,
    val ceilingText: String,
    val windText: String
)

data class CachedAirportWeather(
    val icao: String,
    val metar: MetarResponseItem? = null,
    val taf: TafResponseItem? = null,
    val lastFetchedEpochMs: Long = 0L,
    val lastFetchedReportTime: String? = null,
    val lastFetchedSlotKey: String? = null // np. "2026-12-07T18:05" aby nie pobierać drugi raz w tym samym oknie
)

fun buildHourlyTafSlots(taf: TafResponseItem?, zoneId: ZoneId = ZoneId.systemDefault()): List<HourlyTafSlot> {
    val periods = taf?.fcsts.orEmpty()
    if (periods.isEmpty()) return emptyList()

    val nowEpoch = Instant.now().epochSecond
    val startHourEpoch = (nowEpoch / 3600L) * 3600L
    val dayFmt = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH).withZone(zoneId)
    val hourFmt = DateTimeFormatter.ofPattern("HH:mm").withZone(zoneId)

    return (0 until 24).map { offsetHours ->
        val slotEpoch = startHourEpoch + offsetHours * 3600L
        val activePeriods = periods.filter { p ->
            val from = p.timeFrom ?: Long.MIN_VALUE
            val to = p.timeTo ?: Long.MAX_VALUE
            slotEpoch >= from && slotEpoch < to
        }

        // Bazowy okres (bez TEMPO/PROB) + ewentualne nałożenie TEMPO/PROB30/PROB40
        val basePeriod = activePeriods.lastOrNull { it.fcstChange != "TEMPO" && it.probability == null }
            ?: activePeriods.firstOrNull()
        val overlayPeriod = activePeriods.lastOrNull {
            it.fcstChange == "TEMPO" || it.probability == 30 || it.probability == 40
        }

        val probValue = overlayPeriod?.probability ?: basePeriod?.probability
        val probLabel = if (probValue == 30 || probValue == 40) "PROB$probValue" else null

        val visKm = overlayPeriod?.visibilityKm() ?: basePeriod?.visibilityKm()
        val visText = visKm?.let { String.format(Locale.US, "%.1f km", it) } ?: "—"

        val ceilFt = overlayPeriod?.ceilingFt() ?: basePeriod?.ceilingFt()
        val ceilText = ceilFt?.let { "${it} ft" } ?: "CAVOK/CLR"

        val wdir = overlayPeriod?.wdir ?: basePeriod?.wdir
        val wspd = overlayPeriod?.wspd ?: basePeriod?.wspd
        val wgst = overlayPeriod?.wgst ?: basePeriod?.wgst
        val dirStr = wdir?.let { String.format(Locale.US, "%03d°", it) } ?: "VRB"
        val spdStr = wspd?.let { spd ->
            if (wgst != null && wgst > spd) "${spd}G${wgst}kt" else "${spd}kt"
        } ?: "—"
        val windText = "$dirStr $spdStr"

        val fltCat = when {
            ceilFt != null && ceilFt < 500 || (visKm != null && visKm < 1.6) -> "LIFR"
            ceilFt != null && ceilFt < 1000 || (visKm != null && visKm < 4.8) -> "IFR"
            ceilFt != null && ceilFt <= 3000 || (visKm != null && visKm <= 8.0) -> "MVFR"
            else -> "VFR"
        }

        val inst = Instant.ofEpochSecond(slotEpoch)
        HourlyTafSlot(
            epochSeconds = slotEpoch,
            dayShort = dayFmt.format(inst),
            hourLabel = hourFmt.format(inst),
            probLabel = probLabel,
            fltCat = fltCat,
            visKmText = visText,
            ceilingText = ceilText,
            windText = windText
        )
    }
}

fun formatAgeMinutes(lastFetchedEpochMs: Long): String {
    if (lastFetchedEpochMs <= 0L) return "offline / cached"
    val mins = ((System.currentTimeMillis() - lastFetchedEpochMs) / 60_000L).coerceAtLeast(0L)
    return "${mins}m ago"
}

fun Double.roundToIntSafe(): Int = this.roundToInt()