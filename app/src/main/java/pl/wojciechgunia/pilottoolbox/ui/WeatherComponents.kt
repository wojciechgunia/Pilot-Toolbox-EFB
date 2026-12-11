package pl.wojciechgunia.pilottoolbox.ui

import android.annotation.SuppressLint
import android.graphics.Paint as AndroidPaint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.wojciechgunia.pilottoolbox.LocalIsDarkTheme
import pl.wojciechgunia.pilottoolbox.data.AirportEntity
import pl.wojciechgunia.pilottoolbox.data.CachedAirportWeather
import pl.wojciechgunia.pilottoolbox.data.HourlyTafSlot
import pl.wojciechgunia.pilottoolbox.data.MetarResponseItem
import pl.wojciechgunia.pilottoolbox.data.buildHourlyTafSlots
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

fun flightCategoryColor(cat: String): Color {
    return when (cat.uppercase()) {
        "VFR" -> Color(0xFF2E7D32)
        "SVFR" -> Color(0xFF00838F)
        "IFR" -> Color(0xFFC62828)
        "LIFR" -> Color(0xFFAD1457)
        else -> Color(0xFF546E7A)
    }
}

fun parseRunwayPairs(runwaysField: String?): List<String> {
    if (runwaysField.isNullOrBlank()) return listOf("10/28")
    val pairs = Regex("""\b(\d{2}[LRC]?/\d{2}[LRC]?)\b""")
        .findAll(runwaysField)
        .map { it.groupValues[1] }
        .distinct()
        .toList()
    return pairs.ifEmpty { listOf("10/28") }
}

private fun runwayPairHeadingDeg(rwyPair: String): Float {
    val firstHalf = rwyPair.substringBefore("/").trim()
    val digits = firstHalf.filter { it.isDigit() }.take(2).toIntOrNull() ?: 10
    return (digits * 10).toFloat()
}

private fun weatherIconForMetar(metar: MetarResponseItem): ImageVector {
    val wx = (metar.wxString ?: "").uppercase()
    val cover = (metar.cover ?: metar.clouds?.lastOrNull()?.cover ?: "").uppercase()
    return when {
        "TS" in wx -> Icons.Default.Thunderstorm
        "SN" in wx || "SG" in wx || "GR" in wx -> Icons.Default.AcUnit
        "RA" in wx || "DZ" in wx -> Icons.Default.WaterDrop
        "BR" in wx || "FG" in wx || "HZ" in wx -> Icons.Default.Grain
        "OVC" in cover || "BKN" in cover || "SCT" in cover -> Icons.Default.Cloud
        else -> Icons.Default.WbSunny
    }
}

private fun extractVariableWindRange(rawOb: String?, windDir: Int?): Pair<Int, Int>? {
    if (!rawOb.isNullOrBlank()) {
        val match = Regex("""\b(\d{3})V(\d{3})\b""").find(rawOb.uppercase())
        if (match != null) {
            val a = match.groupValues[1].toIntOrNull()
            val b = match.groupValues[2].toIntOrNull()
            if (a != null && b != null) return a to b
        }
    }
    if (windDir == null) {
        return 210 to 280
    }
    return null
}

private fun compassCardinalLabel(deg: Int): String {
    return when (deg % 360) {
        0 -> "N"
        30 -> "3"
        60 -> "6"
        90 -> "E"
        120 -> "12"
        150 -> "15"
        180 -> "S"
        210 -> "21"
        240 -> "24"
        270 -> "W"
        300 -> "30"
        330 -> "33"
        else -> ""
    }
}

fun formatRawTaf(rawTaf: String?): String {
    if (rawTaf.isNullOrBlank()) return ""
    val normalized = rawTaf.trim().replace(Regex("""\s+"""), " ")
    return normalized.replace(
        Regex("""\s+(?=(?:PROB(?:30|40)\s+TEMPO|PROB(?:30|40)|TEMPO|BECMG|FM\d{6})\b)"""),
        "\n"
    )
}

@Composable
private fun subTileSurfaceColor(isDark: Boolean): Color {
    return if (isDark) Color(0xFF14181F) else MaterialTheme.colorScheme.surfaceVariant
}

@SuppressLint("ConfigurationScreenWidthHeight")
@Composable
fun MetarGraphicalPanel(
    cached: CachedAirportWeather?,
    airport: AirportEntity?,
    onRefresh: () -> Unit,
    compact: Boolean = false
) {
    val isDark = LocalIsDarkTheme.current
    val subSurface = subTileSurfaceColor(isDark)
    val configuration = LocalConfiguration.current
    val isTabletOrWide = configuration.screenWidthDp >= 600

    LaunchedEffect(cached?.icao) {
        cached?.icao?.let { onRefresh() }
    }

    val metar = cached?.metar
    val runwayPairs = remember(airport?.runways) { parseRunwayPairs(airport?.runways) }
    var selectedRunwayPair by remember(runwayPairs) { mutableStateOf(runwayPairs.first()) }
    var rwyDropdownOpen by remember { mutableStateOf(false) }

    if (metar == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(100.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Cloud,
                contentDescription = "Loading...",
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val fltCat = metar.computedFlightCategory()
    val catColor = flightCategoryColor(fltCat)
    val visKm = metar.visibilityKm()
    val ceilingFt = metar.ceilingFt()
    val wxIcon = weatherIconForMetar(metar)
    val rwyHeading = runwayPairHeadingDeg(selectedRunwayPair)
    val windDir = metar.wdir
    val windSpd = metar.wspd ?: 0
    val varRange = remember(metar.rawOb, windDir) { extractVariableWindRange(metar.rawOb, windDir) }

    val compassSize = when {
        compact && !isTabletOrWide -> 184.dp
        compact -> 184.dp
        isTabletOrWide -> 212.dp
        else -> 196.dp
    }

    val windLine = buildString {
        append("Wind: ")
        append(windDir?.let { String.format(Locale.US, "%03d°/", it) } ?: "VRB")
        append(" ${windSpd}kt")
        metar.wgst?.let { append(" G ${it}kt") }
    }

    @Composable
    fun RunwayAndWindControls() {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = if (isTabletOrWide) Alignment.Start else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box {
                OutlinedButton(
                    onClick = { rwyDropdownOpen = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "RWY $selectedRunwayPair",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Select runway",
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = rwyDropdownOpen,
                    onDismissRequest = { rwyDropdownOpen = false }
                ) {
                    runwayPairs.forEach { pair ->
                        DropdownMenuItem(
                            text = { Text("RWY $pair") },
                            onClick = {
                                selectedRunwayPair = pair
                                rwyDropdownOpen = false
                            }
                        )
                    }
                }
            }

            Text(
                text = windLine,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = if (isTabletOrWide) TextAlign.Start else TextAlign.Center
            )

            if (varRange != null) {
                Text(
                    text = "V ${String.format(Locale.US, "%03d°", varRange.first)} <-> ${String.format(Locale.US, "%03d°", varRange.second)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = if (isTabletOrWide) TextAlign.Start else TextAlign.Center
                )
            }
        }
    }

    @Composable
    fun CompassAndWindBlock(modifier: Modifier = Modifier) {
        Surface(
            color = subSurface,
            shape = RoundedCornerShape(10.dp),
            modifier = modifier
        ) {
            if (isTabletOrWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(compassSize),
                        contentAlignment = Alignment.Center
                    ) {
                        WindAndRunwayCompassCanvas(
                            runwayHeadingDeg = rwyHeading,
                            windDirDeg = windDir,
                            windSpeedKt = windSpd,
                            variableRange = varRange,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        RunwayAndWindControls()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(compassSize),
                        contentAlignment = Alignment.Center
                    ) {
                        WindAndRunwayCompassCanvas(
                            runwayHeadingDeg = rwyHeading,
                            windDirDeg = windDir,
                            windSpeedKt = windSpd,
                            variableRange = varRange,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    RunwayAndWindControls()
                }
            }
        }
    }

    @Composable
    fun WeatherAndTempBlock(modifier: Modifier = Modifier) {
        Surface(
            color = subSurface,
            shape = RoundedCornerShape(10.dp),
            modifier = modifier
        ) {
            if (isTabletOrWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(
                        imageVector = wxIcon,
                        contentDescription = metar.wxString ?: "Weather",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(54.dp)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "WX: ${metar.wxString?.takeIf { it.isNotBlank() } ?: "NSW / CLR"}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Thermostat,
                                contentDescription = "Temperature",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Temp: ${metar.temp?.let { "${it.roundToInt()}°C" } ?: "—"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WaterDrop,
                                contentDescription = "Dew point",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Dew: ${metar.dewp?.let { "${it.roundToInt()}°C" } ?: "—"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = wxIcon,
                        contentDescription = metar.wxString ?: "Weather",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )

                    Text(
                        text = "WX: ${metar.wxString?.takeIf { it.isNotBlank() } ?: "NSW / CLR"}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Thermostat,
                            contentDescription = "Temperature",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Temp: ${metar.temp?.let { "${it.roundToInt()}°C" } ?: "—"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WaterDrop,
                            contentDescription = "Dew point",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Dew: ${metar.dewp?.let { "${it.roundToInt()}°C" } ?: "—"}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = metar.icaoId,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = catColor,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = fltCat,
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isTabletOrWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompassAndWindBlock(
                        modifier = Modifier
                            .weight(1.2f)
                            .fillMaxHeight()
                    )
                    WeatherAndTempBlock(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompassAndWindBlock(modifier = Modifier.fillMaxWidth())
                    WeatherAndTempBlock(modifier = Modifier.fillMaxWidth())
                }
            }

            val visText = visKm?.let { String.format(Locale.US, "%.1f km", it) } ?: "—"
            val ceilText = ceilingFt?.let { "$it ft" } ?: "CLR / CAVOK"
            val qnhText = metar.altim?.let { "${it.roundToInt()} hPa" } ?: "—"

            if (isTabletOrWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = "VISIBILITY",
                        icon = Icons.Default.Visibility,
                        value = visText,
                        containerColor = subSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "CEILING",
                        icon = Icons.Default.Cloud,
                        value = ceilText,
                        containerColor = subSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        label = "QNH",
                        icon = Icons.Default.Speed,
                        value = qnhText,
                        containerColor = subSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricTile(
                        label = "VISIBILITY",
                        icon = Icons.Default.Visibility,
                        value = visText,
                        containerColor = subSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MetricTile(
                        label = "CEILING",
                        icon = Icons.Default.Cloud,
                        value = ceilText,
                        containerColor = subSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MetricTile(
                        label = "QNH",
                        icon = Icons.Default.Speed,
                        value = qnhText,
                        containerColor = subSurface,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (!metar.rawOb.isNullOrBlank()) {
                Surface(
                    color = subSurface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = metar.rawOb,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    icon: ImageVector,
    value: String,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun DrawScope.spTextPx(spValue: Float): Float = spValue.sp.toPx()

@Composable
private fun WindAndRunwayCompassCanvas(
    runwayHeadingDeg: Float,
    windDirDeg: Int?,
    windSpeedKt: Int,
    variableRange: Pair<Int, Int>?,
    modifier: Modifier = Modifier
) {
    val ringColor = MaterialTheme.colorScheme.outline
    val minorTickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val majorTickColor = MaterialTheme.colorScheme.onSurface
    val labelColorInt = MaterialTheme.colorScheme.onSurface.toArgb()
    val runwayColor = Color(0xFF37474F)
    val centerlineColor = Color(0xFFFFD54F)
    val windArrowColor = Color(0xFF0099AA)
    val varMarkerColor = Color(0xFFFFB300)

    Canvas(modifier = modifier) {
        val outerMargin = 18.dp.toPx()
        val radius = size.minDimension / 2f - outerMargin
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = ringColor,
            radius = radius,
            center = center,
            style = Stroke(width = 2.2.dp.toPx())
        )

        val dialFontSize = spTextPx(11f)
        val textPaint = AndroidPaint().apply {
            isAntiAlias = true
            color = labelColorInt
            textSize = dialFontSize
            textAlign = AndroidPaint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }

        for (deg in 0 until 360 step 5) {
            val rad = Math.toRadians((deg - 90).toDouble())
            val isMajor = deg % 30 == 0
            val outerPt = Offset(
                x = center.x + radius * cos(rad).toFloat(),
                y = center.y + radius * sin(rad).toFloat()
            )
            val tickLen = if (isMajor) 10.dp.toPx() else 4.5.dp.toPx()
            val innerPt = Offset(
                x = center.x + (radius - tickLen) * cos(rad).toFloat(),
                y = center.y + (radius - tickLen) * sin(rad).toFloat()
            )
            drawLine(
                color = if (isMajor) majorTickColor else minorTickColor,
                start = innerPt,
                end = outerPt,
                strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.dp.toPx()
            )

            if (isMajor) {
                val lbl = compassCardinalLabel(deg)
                if (lbl.isNotEmpty()) {
                    val labelRadius = radius - 20.dp.toPx()
                    val lx = center.x + labelRadius * cos(rad).toFloat()
                    val ly = center.y + labelRadius * sin(rad).toFloat() - ((textPaint.descent() + textPaint.ascent()) / 2f)
                    drawContext.canvas.nativeCanvas.drawText(lbl, lx, ly, textPaint)
                }
            }
        }

        if (variableRange != null) {
            listOf(variableRange.first, variableRange.second).forEach { deg ->
                rotate(degrees = deg.toFloat(), pivot = center) {
                    val tipY = center.y - radius - 2.dp.toPx()
                    val baseY = tipY - 8.dp.toPx()
                    val halfBase = 5.5.dp.toPx()
                    val tri = Path().apply {
                        moveTo(center.x, tipY)
                        lineTo(center.x - halfBase, baseY)
                        lineTo(center.x + halfBase, baseY)
                        close()
                    }
                    drawPath(tri, color = varMarkerColor)
                }
            }
        }

        rotate(degrees = runwayHeadingDeg, pivot = center) {
            val rwyWidth = 18.dp.toPx()
            val rwyHalfLen = radius * 0.44f
            drawRect(
                color = runwayColor,
                topLeft = Offset(center.x - rwyWidth / 2f, center.y - rwyHalfLen),
                size = Size(rwyWidth, rwyHalfLen * 2f)
            )
            drawLine(
                color = centerlineColor,
                start = Offset(center.x, center.y - rwyHalfLen + 5.dp.toPx()),
                end = Offset(center.x, center.y + rwyHalfLen - 5.dp.toPx()),
                strokeWidth = 1.8.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
            )
        }

        if (windDirDeg != null && windSpeedKt > 0) {
            val startY = center.y - radius * 0.90f
            val endY = center.y - radius * 0.36f

            rotate(degrees = windDirDeg.toFloat(), pivot = center) {
                drawLine(
                    color = windArrowColor,
                    start = Offset(center.x, startY),
                    end = Offset(center.x, endY),
                    strokeWidth = 5.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val arrowHead = Path().apply {
                    moveTo(center.x, endY + 8.dp.toPx())
                    lineTo(center.x - 6.5.dp.toPx(), endY - 2.dp.toPx())
                    lineTo(center.x + 6.5.dp.toPx(), endY - 2.dp.toPx())
                    close()
                }
                drawPath(arrowHead, color = windArrowColor)
            }

            val rad = Math.toRadians((windDirDeg - 90).toDouble())
            val midDist = (radius * 0.90f + radius * 0.36f) / 2f
            val badgeCenter = Offset(
                x = center.x + midDist * cos(rad).toFloat(),
                y = center.y + midDist * sin(rad).toFloat()
            )
            val badgeRadius = 12.dp.toPx()
            drawCircle(
                color = windArrowColor,
                radius = badgeRadius,
                center = badgeCenter
            )
            val speedPaint = AndroidPaint().apply {
                isAntiAlias = true
                color = android.graphics.Color.WHITE
                textSize = spTextPx(11.5f)
                textAlign = AndroidPaint.Align.CENTER
                typeface = android.graphics.Typeface.DEFAULT_BOLD
            }
            val speedTextY = badgeCenter.y - ((speedPaint.descent() + speedPaint.ascent()) / 2f)
            drawContext.canvas.nativeCanvas.drawText(
                windSpeedKt.toString(),
                badgeCenter.x,
                speedTextY,
                speedPaint
            )
        }
    }
}

@Composable
fun TafHourlyTablePanel(
    cached: CachedAirportWeather?,
    onRefresh: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val subSurface = subTileSurfaceColor(isDark)

    LaunchedEffect(cached?.icao) {
        cached?.icao?.let { onRefresh() }
    }

    val taf = cached?.taf
    val slots: List<HourlyTafSlot> = remember(taf) { buildHourlyTafSlots(taf) }
    val formattedTafText = remember(taf?.rawTAF) { formatRawTaf(taf?.rawTAF) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TAF — ${cached?.icao ?: "ICAO"}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (slots.isEmpty() && formattedTafText.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Text(
                    text = "No TAF data available.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            if (slots.isNotEmpty()) {
                val hScroll = rememberScrollState()
                val labelColWidth = 92.dp
                val cellWidth = 96.dp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .width(labelColWidth)
                            .background(subSurface)
                    ) {
                        TafRowHeaderCell("TIME", height = 64.dp)
                        TafRowHeaderCell("FLT CAT", height = 44.dp)
                        TafRowHeaderCell("VIS", height = 40.dp)
                        TafRowHeaderCell("CEILING", height = 40.dp)
                        TafRowHeaderCell("WIND", height = 44.dp)
                    }

                    Row(modifier = Modifier.horizontalScroll(hScroll)) {
                        slots.forEach { slot ->
                            Column(
                                modifier = Modifier
                                    .width(cellWidth)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(64.dp)
                                        .background(subSurface)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = buildString {
                                            append("${slot.dayShort}\n${slot.hourLabel}")
                                            if (slot.probLabel != null) {
                                                append("\n${slot.probLabel}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .background(flightCategoryColor(slot.fltCat).copy(alpha = 0.2f))
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = slot.fltCat,
                                        color = flightCategoryColor(slot.fltCat),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(slot.visKmText, style = MaterialTheme.typography.bodySmall)
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(slot.ceilingText, style = MaterialTheme.typography.bodySmall)
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .padding(4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = slot.windText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (formattedTafText.isNotBlank()) {
                Surface(
                    color = subSurface,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formattedTafText,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TafRowHeaderCell(title: String, height: Dp) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}