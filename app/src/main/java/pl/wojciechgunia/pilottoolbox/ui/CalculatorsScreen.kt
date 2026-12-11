package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.wojciechgunia.pilottoolbox.LocalIsDarkTheme
import pl.wojciechgunia.pilottoolbox.data.AirportEntity
import pl.wojciechgunia.pilottoolbox.data.CachedAirportWeather
import pl.wojciechgunia.pilottoolbox.data.MetarResponseItem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

enum class CalculatorType(val label: String) {
    TAKEOFF("Takeoff Performance"),
    TOD("Top of Descent"),
    LANDING("Landing Performance")
}

private enum class AirframeFamily { BOEING, AIRBUS }

private data class AircraftCalcSpec(
    val code: String,
    val defaultName: String,
    val family: AirframeFamily,
    val subtitle: String,
    val mtowTons: Double,
    val mlwTons: Double,
    val takeoffFlapOptions: List<String>,
    val landingFlapOptions: List<String>,
    val defaultFlapsTakeoff: String,
    val defaultFlapsLanding: String,
    val defaultBrakes: String,
    val baseTakeoffDistFt: Double,
    val baseLandingDistFt: Double,
    val baseV2Kt: Double,
    val baseVrefKt: Double
)

private val CALC_AIRCRAFT_SPECS = listOf(
    AircraftCalcSpec(
        code = "B737",
        defaultName = "Boeing 737-700",
        family = AirframeFamily.BOEING,
        subtitle = "B737-700 CFM56-7B24",
        mtowTons = 70.1,
        mlwTons = 58.1,
        takeoffFlapOptions = listOf("AUTO", "1", "5", "15", "25"),
        landingFlapOptions = listOf("30", "40"),
        defaultFlapsTakeoff = "5",
        defaultFlapsLanding = "40",
        defaultBrakes = "AUTO 3",
        baseTakeoffDistFt = 5840.0,
        baseLandingDistFt = 4520.0,
        baseV2Kt = 142.0,
        baseVrefKt = 132.0
    ),
    AircraftCalcSpec(
        code = "B77W",
        defaultName = "Boeing 777-300ER",
        family = AirframeFamily.BOEING,
        subtitle = "B777-300ER GE90-115B",
        mtowTons = 351.5,
        mlwTons = 251.3,
        takeoffFlapOptions = listOf("AUTO", "5", "15", "20"),
        landingFlapOptions = listOf("25", "30"),
        defaultFlapsTakeoff = "15",
        defaultFlapsLanding = "30",
        defaultBrakes = "AUTO 3",
        baseTakeoffDistFt = 9120.0,
        baseLandingDistFt = 5770.0,
        baseV2Kt = 166.0,
        baseVrefKt = 148.0
    ),
    AircraftCalcSpec(
        code = "A21N",
        defaultName = "Airbus A321neo",
        family = AirframeFamily.AIRBUS,
        subtitle = "A321-251NX LEAP-1A32",
        mtowTons = 97.0,
        mlwTons = 79.2,
        takeoffFlapOptions = listOf("AUTO", "1+F", "2", "3"),
        landingFlapOptions = listOf("FULL", "CONF 3"),
        defaultFlapsTakeoff = "1+F",
        defaultFlapsLanding = "FULL",
        defaultBrakes = "AUTO MED",
        baseTakeoffDistFt = 6725.0,
        baseLandingDistFt = 4985.0,
        baseV2Kt = 148.0,
        baseVrefKt = 138.0
    ),
    AircraftCalcSpec(
        code = "A359",
        defaultName = "Airbus A350-900",
        family = AirframeFamily.AIRBUS,
        subtitle = "A350-941 TRENT XWB-84",
        mtowTons = 280.0,
        mlwTons = 207.0,
        takeoffFlapOptions = listOf("AUTO", "1+F", "2", "3"),
        landingFlapOptions = listOf("FULL", "CONF 3"),
        defaultFlapsTakeoff = "2",
        defaultFlapsLanding = "FULL",
        defaultBrakes = "AUTO MED",
        baseTakeoffDistFt = 7940.0,
        baseLandingDistFt = 5410.0,
        baseV2Kt = 158.0,
        baseVrefKt = 142.0
    ),
    AircraftCalcSpec(
        code = "B738",
        defaultName = "Boeing 737-800",
        family = AirframeFamily.BOEING,
        subtitle = "B737-800 CFM56-7B26",
        mtowTons = 79.0,
        mlwTons = 66.4,
        takeoffFlapOptions = listOf("AUTO", "1", "5", "15", "25"),
        landingFlapOptions = listOf("30", "40"),
        defaultFlapsTakeoff = "5",
        defaultFlapsLanding = "40",
        defaultBrakes = "AUTO 3",
        baseTakeoffDistFt = 6850.0,
        baseLandingDistFt = 5050.0,
        baseV2Kt = 146.0,
        baseVrefKt = 138.0
    ),
    AircraftCalcSpec(
        code = "B788",
        defaultName = "Boeing 787-8",
        family = AirframeFamily.BOEING,
        subtitle = "B787-8 TRENT 1000-J2",
        mtowTons = 227.9,
        mlwTons = 172.4,
        takeoffFlapOptions = listOf("AUTO", "5", "15", "20"),
        landingFlapOptions = listOf("25", "30"),
        defaultFlapsTakeoff = "15",
        defaultFlapsLanding = "30",
        defaultBrakes = "AUTO 3",
        baseTakeoffDistFt = 7740.0,
        baseLandingDistFt = 5280.0,
        baseV2Kt = 154.0,
        baseVrefKt = 140.0
    )
)

@Composable
private fun calcPanelBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF0E131A) else MaterialTheme.colorScheme.surfaceVariant

@Composable
private fun calcCardBg(isDark: Boolean): Color =
    if (isDark) Color(0xFF141B24) else MaterialTheme.colorScheme.surface

@Composable
fun CalculatorsScreen(viewModel: HomeViewModel) {
    val isDark = LocalIsDarkTheme.current
    val panelBg = calcPanelBg(isDark)
    val cardBg = calcCardBg(isDark)
    val configuration = LocalConfiguration.current
    val isWide = configuration.screenWidthDp >= 600

    val activeRoute by viewModel.activeRoute.collectAsState()
    val allChecklists by viewModel.allChecklists.collectAsState()
    val weatherMap by viewModel.weatherCacheMap.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    val initialAircraft = remember(activeRoute?.selectedAircraft) {
        val code = activeRoute?.selectedAircraft?.uppercase()
        CALC_AIRCRAFT_SPECS.firstOrNull { it.code == code } ?: CALC_AIRCRAFT_SPECS.first()
    }

    var selectedSpec by remember { mutableStateOf(initialAircraft) }
    var selectedCalc by remember { mutableStateOf(CalculatorType.TAKEOFF) }

    var aircraftDropdownExpanded by remember { mutableStateOf(false) }
    var calcDropdownExpanded by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Select samolotu (identyczny styl jak w Checklists)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { aircraftDropdownExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val full = allChecklists.find { it.aircraftCode.equals(selectedSpec.code, ignoreCase = true) }?.aircraftFullName
                        ?: selectedSpec.defaultName
                    Text(text = "Aircraft: ${selectedSpec.code} ($full)")
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
            }
            DropdownMenu(
                expanded = aircraftDropdownExpanded,
                onDismissRequest = { aircraftDropdownExpanded = false },
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                CALC_AIRCRAFT_SPECS.forEach { spec ->
                    val full = allChecklists.find { it.aircraftCode.equals(spec.code, ignoreCase = true) }?.aircraftFullName
                        ?: spec.defaultName
                    DropdownMenuItem(
                        text = { Text("${spec.code} — $full") },
                        onClick = {
                            selectedSpec = spec
                            aircraftDropdownExpanded = false
                        }
                    )
                }
            }
        }

        // 2. Select kalkulatora (identyczny styl jak w Checklists)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { calcDropdownExpanded = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Calculator: ${selectedCalc.label}")
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
            }
            DropdownMenu(
                expanded = calcDropdownExpanded,
                onDismissRequest = { calcDropdownExpanded = false },
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                CalculatorType.entries.forEach { calc ->
                    DropdownMenuItem(
                        text = { Text(calc.label) },
                        onClick = {
                            selectedCalc = calc
                            calcDropdownExpanded = false
                        }
                    )
                }
            }
        }

        when (selectedCalc) {
            CalculatorType.TAKEOFF -> TakeoffCalculatorSection(
                spec = selectedSpec,
                weatherMap = weatherMap,
                airports = searchResults,
                onRequestWeather = { icao -> viewModel.requestWeatherForAirport(icao, forceRefresh = true) },
                panelBg = panelBg,
                cardBg = cardBg,
                isWide = isWide
            )

            CalculatorType.TOD -> TodCalculatorSection(
                spec = selectedSpec,
                panelBg = panelBg,
                cardBg = cardBg,
                isWide = isWide
            )

            CalculatorType.LANDING -> LandingCalculatorSection(
                spec = selectedSpec,
                weatherMap = weatherMap,
                airports = searchResults,
                onRequestWeather = { icao -> viewModel.requestWeatherForAirport(icao, forceRefresh = true) },
                panelBg = panelBg,
                cardBg = cardBg,
                isWide = isWide
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalcInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Decimal,
    maxLength: Int = 8,
    allowMinus: Boolean = false,
    allowDecimal: Boolean = true,
    uppercase: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()

    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = if (uppercase) {
                raw.filter { it.isLetterOrDigit() }.take(maxLength).uppercase()
            } else {
                raw.filter { ch ->
                    ch.isDigit() ||
                            (allowDecimal && ch == '.') ||
                            (allowMinus && ch == '-')
                }.take(maxLength)
            }
            onValueChange(filtered)
        },
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) {
            { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) }
        } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier
            .bringIntoViewRequester(bringIntoViewRequester)
            .onFocusChanged { focusState ->
                if (focusState.isFocused) {
                    coroutineScope.launch {
                        bringIntoViewRequester.bringIntoView()
                    }
                }
            }
    )
}

/**
 * Select w identycznym wizualnym stylu co OutlinedTextField (ramka + label w górnej linii + dropdown).
 */
@Composable
private fun CalcSelectField(
    value: String,
    onValueChange: (String) -> Unit,
    options: List<String>,
    label: String,
    placeholder: String = "Select...",
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = if (placeholder.isNotEmpty()) {
                { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) }
            } else null,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.clickable { expanded = true }
                )
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        )

        // Przezroczysta nakładka gwarantująca otwarcie menu po kliknięciu w dowolne miejsce pola
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable { expanded = true }
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onValueChange(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun CalcTwoColRow(
    isWide: Boolean,
    first: @Composable (Modifier) -> Unit,
    second: @Composable (Modifier) -> Unit
) {
    if (isWide) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun PerfOutputGrid(
    pairs: List<Pair<String, String>>,
    isWide: Boolean,
    panelBg: Color
) {
    val accent = Color(0xFF26C6DA)
    val rows = pairs.chunked(if (isWide) 2 else 1)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { (k, v) ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .background(panelBg, RoundedCornerShape(6.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = k,
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = v,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                    }
                }
                if (isWide && rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun WeatherAndClearActionRow(
    onLoadWeather: () -> Unit,
    onConfirmClear: () -> Unit,
    statusMessage: String?
) {
    var showClearDialog by remember { mutableStateOf(false) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear form") },
            text = { Text("Are you sure you want to clear all fields and results in this calculator?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onConfirmClear()
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onLoadWeather,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Load weather")
            }

            OutlinedButton(
                onClick = { showClearDialog = true }
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Clear")
            }
        }

        if (statusMessage != null) {
            Text(
                text = statusMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun extractRunwayCandidates(airport: AirportEntity?): List<String> {
    val raw = airport?.runways ?: return emptyList()
    return raw.split(",")
        .flatMap { chunk ->
            val pairPart = chunk.substringBefore(":").trim()
            pairPart.split("/").map { it.trim() }
        }
        .filter { it.isNotEmpty() }
        .distinct()
}

private fun selectBestHeadwindRunway(airport: AirportEntity?, windDir: Int?, windSpd: Int?): String? {
    val candidates = extractRunwayCandidates(airport)
    if (candidates.isEmpty()) return null
    if (windDir == null || windSpd == null || windSpd <= 0) return candidates.first()

    return candidates.maxByOrNull { rwy ->
        val hdg = parseRunwayHeadingDeg(airport, rwy) ?: 0
        windSpd * cos(Math.toRadians((windDir - hdg).toDouble()))
    }
}

private fun parseRunwayLengthFt(airport: AirportEntity?, rwyInput: String): Int {
    val raw = airport?.runways ?: return 8500
    val cleanRwy = rwyInput.trim().uppercase()
    val parts = raw.split(",").map { it.trim() }

    val matchingPart = parts.firstOrNull { part ->
        val pairPart = part.substringBefore(":").trim()
        pairPart.split("/").any { side ->
            side.trim().trimStart('0') == cleanRwy.trimStart('0') || side.trim() == cleanRwy
        }
    } ?: parts.firstOrNull()

    val meters = matchingPart
        ?.substringAfter(":", "")
        ?.let { Regex("""(\d+(?:\.\d+)?)""").find(it)?.value?.toDoubleOrNull() }
        ?: 2500.0

    return (meters * 3.28084).roundToInt()
}

private fun parseRunwayHeadingDeg(airport: AirportEntity?, rwyInput: String): Int? {
    val clean = rwyInput.trim().uppercase()
    val digits = clean.filter(Char::isDigit).take(2).toIntOrNull()
    if (digits != null && digits in 1..36) {
        return (digits * 10) % 360
    }
    val firstRwy = airport?.runways?.substringBefore(":")?.substringBefore("/")?.filter(Char::isDigit)?.take(2)?.toIntOrNull()
    return firstRwy?.let { (it * 10) % 360 }
}

private fun parseElevFtFromAirport(airport: AirportEntity?): Int? {
    val raw = airport?.elevation ?: return null
    return Regex("""-?\d+(?:\.\d+)?""").find(raw)?.value?.toDoubleOrNull()?.roundToInt()
}

private fun hpaToInHg(hpa: Double?): String {
    if (hpa == null) return "29.92"
    val inHg = hpa * 0.029529983
    return String.format(Locale.US, "%.2f", inHg)
}

private fun hwXwStrings(windDir: Int?, windSpd: Int?, rwyHdg: Int?): Pair<String, String> {
    if (windDir == null || windSpd == null || windSpd <= 0 || rwyHdg == null) {
        return "0" to "0"
    }
    val diffRad = Math.toRadians((windDir - rwyHdg).toDouble())
    val hw = (windSpd * cos(diffRad)).roundToInt()
    val xw = abs((windSpd * sin(diffRad)).roundToInt())
    return hw.toString() to xw.toString()
}

private data class TakeoffComputedResult(
    val aptDisplay: String,
    val rwyDisplay: String,
    val toraFt: Int,
    val hdgDisplay: String,
    val elevFt: Int,
    val windDisplay: String,
    val hwStr: String,
    val xwStr: String,
    val oatStr: String,
    val qnhInHg: String,
    val rwyCond: String,
    val weightStr: String,
    val thrustInput: String,
    val flexInput: String,
    val flapsInput: String,
    val bleedsInput: String,
    val antiIceInput: String,
    val outputs: List<Pair<String, String>>
)

// =====================================================================
// 1. TAKEOFF PERFORMANCE
// =====================================================================

@Composable
private fun TakeoffCalculatorSection(
    spec: AircraftCalcSpec,
    weatherMap: Map<String, CachedAirportWeather>,
    airports: List<AirportEntity>,
    onRequestWeather: (String) -> Unit,
    panelBg: Color,
    cardBg: Color,
    isWide: Boolean
) {
    var airportIcao by remember(spec.code) { mutableStateOf("") }
    var runwayInput by remember(spec.code) { mutableStateOf("") }
    var weightTonsInput by remember(spec.code) { mutableStateOf("") }
    var oatInput by remember(spec.code) { mutableStateOf("") }
    var windInput by remember(spec.code) { mutableStateOf("") }
    var qnhHpaInput by remember(spec.code) { mutableStateOf("") }
    var rwyCondInput by remember(spec.code) { mutableStateOf("") }
    var flapsInput by remember(spec.code) { mutableStateOf("") }
    var bleedsInput by remember(spec.code) { mutableStateOf("") }
    var antiIceInput by remember(spec.code) { mutableStateOf("") }
    var statusMessage by remember(spec.code) { mutableStateOf<String?>(null) }
    var computed by remember(spec.code) { mutableStateOf<TakeoffComputedResult?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val matchedAirport = remember(airportIcao, airports) {
        airports.find { it.icao.equals(airportIcao.trim(), ignoreCase = true) }
    }
    val runwayOptions = remember(matchedAirport) { extractRunwayCandidates(matchedAirport) }

    fun applyMetarToTakeoff(icao: String, metar: MetarResponseItem) {
        val apt = airports.find { it.icao.equals(icao, ignoreCase = true) }
        val windDirStr = metar.wdir?.let { String.format(Locale.US, "%03d", it) } ?: "000"
        val windSpdStr = String.format(Locale.US, "%02d", metar.wspd ?: 0)
        windInput = "$windDirStr/$windSpdStr"
        metar.temp?.let { oatInput = it.roundToInt().toString() }
        metar.altim?.let { qnhHpaInput = it.roundToInt().toString() }

        val bestRwy = selectBestHeadwindRunway(apt, metar.wdir, metar.wspd)
        if (bestRwy != null) {
            runwayInput = bestRwy
        }

        val wx = (metar.wxString ?: "").uppercase()
        rwyCondInput = if ("RA" in wx || "DZ" in wx || "SN" in wx || "TS" in wx) "WET" else "DRY"

        statusMessage = if (bestRwy != null) {
            "Loaded weather for $icao • RWY $bestRwy (headwind)"
        } else {
            "Loaded weather for $icao"
        }
    }

    LaunchedEffect(airportIcao, weatherMap[airportIcao.uppercase()]?.metar) {
        val clean = airportIcao.trim().uppercase()
        val metar = weatherMap[clean]?.metar
        if (clean.length == 4 && metar != null && statusMessage == "Loading $clean...") {
            applyMetarToTakeoff(clean, metar)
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
            Text(
                text = "TAKEOFF PERFORMANCE",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${spec.code} — ${spec.subtitle}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            WeatherAndClearActionRow(
                statusMessage = statusMessage,
                onLoadWeather = {
                    val clean = airportIcao.trim().uppercase()
                    if (clean.length == 4) {
                        statusMessage = "Loading $clean..."
                        coroutineScope.launch {
                            onRequestWeather(clean)
                            val cachedMetar = weatherMap[clean]?.metar
                            if (cachedMetar != null) {
                                applyMetarToTakeoff(clean, cachedMetar)
                            }
                        }
                    } else {
                        statusMessage = "Enter 4-letter Airport ICAO first"
                    }
                },
                onConfirmClear = {
                    airportIcao = ""
                    runwayInput = ""
                    weightTonsInput = ""
                    oatInput = ""
                    windInput = ""
                    qnhHpaInput = ""
                    rwyCondInput = ""
                    flapsInput = ""
                    bleedsInput = ""
                    antiIceInput = ""
                    statusMessage = null
                    computed = null
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcInputField(
                        value = airportIcao,
                        onValueChange = { airportIcao = it },
                        label = "Airport (ICAO)",
                        placeholder = "e.g. EPWA",
                        keyboardType = KeyboardType.Text,
                        maxLength = 4,
                        uppercase = true,
                        modifier = m
                    )
                },
                second = { m ->
                    if (runwayOptions.isNotEmpty()) {
                        CalcSelectField(
                            value = runwayInput,
                            onValueChange = { runwayInput = it },
                            options = runwayOptions,
                            label = "Runway",
                            placeholder = "Select runway",
                            modifier = m
                        )
                    } else {
                        CalcInputField(
                            value = runwayInput,
                            onValueChange = { runwayInput = it },
                            label = "Runway",
                            placeholder = "e.g. 29",
                            keyboardType = KeyboardType.Text,
                            maxLength = 4,
                            uppercase = true,
                            modifier = m
                        )
                    }
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcInputField(
                        value = weightTonsInput,
                        onValueChange = { weightTonsInput = it },
                        label = "Takeoff Weight (t)",
                        placeholder = "e.g. 60.1",
                        maxLength = 6,
                        modifier = m
                    )
                },
                second = { m ->
                    CalcInputField(
                        value = windInput,
                        onValueChange = { raw ->
                            windInput = raw.filter { it.isDigit() || it == '/' }.take(7)
                        },
                        label = "Wind (DDD/KT)",
                        placeholder = "e.g. 270/11",
                        keyboardType = KeyboardType.Text,
                        maxLength = 7,
                        modifier = m
                    )
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcInputField(
                        value = oatInput,
                        onValueChange = { oatInput = it },
                        label = "OAT (°C)",
                        placeholder = "e.g. 15",
                        allowMinus = true,
                        maxLength = 4,
                        modifier = m
                    )
                },
                second = { m ->
                    CalcInputField(
                        value = qnhHpaInput,
                        onValueChange = { qnhHpaInput = it },
                        label = "QNH (hPa)",
                        placeholder = "e.g. 1013",
                        allowDecimal = false,
                        maxLength = 4,
                        modifier = m
                    )
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcSelectField(
                        value = rwyCondInput,
                        onValueChange = { rwyCondInput = it },
                        options = listOf("DRY", "WET", "CONTAMINATED"),
                        label = "Runway Condition",
                        placeholder = "DRY / WET",
                        modifier = m
                    )
                },
                second = { m ->
                    CalcSelectField(
                        value = flapsInput,
                        onValueChange = { flapsInput = it },
                        options = spec.takeoffFlapOptions,
                        label = "Flaps",
                        placeholder = "AUTO",
                        modifier = m
                    )
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcSelectField(
                        value = bleedsInput,
                        onValueChange = { bleedsInput = it },
                        options = listOf("AUTO", "ON", "OFF", "N/A"),
                        label = "Bleeds",
                        placeholder = "AUTO",
                        modifier = m
                    )
                },
                second = { m ->
                    CalcSelectField(
                        value = antiIceInput,
                        onValueChange = { antiIceInput = it },
                        options = listOf("AUTO", "OFF", "ON"),
                        label = "Anti-Ice",
                        placeholder = "AUTO",
                        modifier = m
                    )
                }
            )

            Button(
                onClick = {
                    val icaoClean = airportIcao.trim().uppercase().ifEmpty { "ICAO" }
                    val apt = airports.find { it.icao.equals(icaoClean, ignoreCase = true) }
                    val rwyClean = runwayInput.trim().uppercase().ifEmpty {
                        runwayOptions.firstOrNull() ?: "10"
                    }
                    val hdgDeg = parseRunwayHeadingDeg(apt, rwyClean)
                    val hdgStr = hdgDeg?.let { String.format(Locale.US, "%03d", it) } ?: "---"
                    val toraFt = parseRunwayLengthFt(apt, rwyClean)
                    val elevFt = parseElevFtFromAirport(apt) ?: 0

                    val windParts = windInput.split("/")
                    val wDir = windParts.getOrNull(0)?.trim()?.toIntOrNull()
                    val wSpd = windParts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
                    val windFormatted = if (wDir != null) {
                        "${String.format(Locale.US, "%03d", wDir)}/${String.format(Locale.US, "%02d", wSpd)}"
                    } else {
                        windInput.ifBlank { "000/00" }
                    }

                    val (hwStr, xwStr) = hwXwStrings(wDir, wSpd, hdgDeg)
                    val hwVal = hwStr.toDoubleOrNull() ?: 0.0
                    val oatVal = oatInput.toDoubleOrNull() ?: 15.0
                    val qnhVal = qnhHpaInput.toDoubleOrNull() ?: 1013.25
                    val condClean = rwyCondInput.trim().uppercase().ifEmpty { "DRY" }

                    val weightTons = (weightTonsInput.toDoubleOrNull() ?: (spec.mtowTons * 0.82)).coerceAtLeast(20.0)
                    val weightRatio = weightTons / spec.mtowTons
                    val isaTemp = 15.0 - (0.00198 * elevFt)
                    val deltaIsa = max(0.0, oatVal - isaTemp)

                    val condFactor = when {
                        condClean.contains("CONTAM") -> 1.32
                        condClean.contains("WET") -> 1.15
                        else -> 1.0
                    }
                    val windFactor = if (hwVal >= 0) (1.0 - (hwVal / 10.0) * 0.04).coerceAtLeast(0.75) else (1.0 + (abs(hwVal) / 10.0) * 0.10)
                    val altFactor = 1.0 + max(0.0, elevFt / 1000.0) * 0.06
                    val tempFactor = 1.0 + (deltaIsa * 0.01)

                    val estTorrFt = (spec.baseTakeoffDistFt * (weightRatio * weightRatio) * altFactor * tempFactor * windFactor * condFactor).roundToInt()
                    val stopMarginFt = (toraFt - estTorrFt)

                    val v2 = (spec.baseV2Kt * sqrt(weightRatio.coerceIn(0.6, 1.15))).roundToInt()
                    val vr = (v2 - 7).coerceAtLeast(95)
                    val v1 = (vr - 6).coerceAtLeast(90)

                    val flapsOut = flapsInput.trim().uppercase().takeIf { it.isNotEmpty() && it != "AUTO" } ?: spec.defaultFlapsTakeoff
                    val bleedsOut = bleedsInput.trim().uppercase().takeIf { it.isNotEmpty() && it != "AUTO" }
                        ?: if (spec.family == AirframeFamily.AIRBUS) "ON" else "N/A"
                    val antiIceOut = antiIceInput.trim().uppercase().takeIf { it.isNotEmpty() && it != "AUTO" } ?: "OFF"

                    val selTemp = (oatVal + max(15.0, (spec.mtowTons - weightTons) * 1.4)).roundToInt().coerceIn(28, 76)
                    val thrustMode = if (spec.family == AirframeFamily.AIRBUS) "FLEX" else "D-TO"
                    val limCode = if (stopMarginFt >= 0) "MTOW" else "FIELD"
                    val speedRefLabel = if (spec.family == AirframeFamily.AIRBUS) "GREEN DOT" else "VREF30"
                    val speedRefVal = if (spec.family == AirframeFamily.AIRBUS) (v2 + 65).toString() else (vrefKtFromV2(spec.baseVrefKt, weightRatio)).toString()

                    val outList = listOf(
                        "FLAPS" to flapsOut,
                        "V1" to v1.toString(),
                        "THRUST" to thrustMode,
                        "VR" to vr.toString(),
                        "SEL TEMP" to "${selTemp}°C",
                        "V2" to v2.toString(),
                        "RWY LIM" to "${String.format(Locale.US, "%.1f", spec.mtowTons)}T",
                        "BLEEDS" to bleedsOut,
                        "LIM CODE" to limCode,
                        "A/ICE" to antiIceOut,
                        "STOP MARGIN" to "$stopMarginFt FT",
                        speedRefLabel to speedRefVal
                    )

                    computed = TakeoffComputedResult(
                        aptDisplay = icaoClean,
                        rwyDisplay = "$rwyClean/+0",
                        toraFt = toraFt,
                        hdgDisplay = hdgStr,
                        elevFt = elevFt,
                        windDisplay = windFormatted,
                        hwStr = hwStr,
                        xwStr = xwStr,
                        oatStr = oatVal.roundToInt().toString(),
                        qnhInHg = hpaToInHg(qnhVal),
                        rwyCond = condClean,
                        weightStr = String.format(Locale.US, "%.1f", weightTons),
                        thrustInput = "AUTO",
                        flexInput = "AUTO",
                        flapsInput = flapsInput.trim().uppercase().ifEmpty { "AUTO" },
                        bleedsInput = bleedsInput.trim().uppercase().ifEmpty { "AUTO" },
                        antiIceInput = antiIceInput.trim().uppercase().ifEmpty { "AUTO" },
                        outputs = outList
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Calculate")
            }

            computed?.let { res ->
                HorizontalDivider()
                Text(
                    text = "RUNWAY AND WEATHER",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
                PerfOutputGrid(
                    pairs = listOf(
                        "APT" to res.aptDisplay,
                        "WIND" to res.windDisplay,
                        "RWY" to res.rwyDisplay,
                        "HW/XW" to "${res.hwStr}/${res.xwStr}",
                        "TORA" to "${res.toraFt} FT",
                        "OAT" to "${res.oatStr}°C",
                        "HDG" to res.hdgDisplay,
                        "QNH" to res.qnhInHg,
                        "ELEV" to "${res.elevFt} FT",
                        "RWY COND" to res.rwyCond
                    ),
                    isWide = isWide,
                    panelBg = panelBg
                )

                Text(
                    text = "INPUTS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
                PerfOutputGrid(
                    pairs = listOf(
                        "WEIGHT" to "${res.weightStr}T",
                        "FLAPS" to res.flapsInput,
                        "THRUST" to res.thrustInput,
                        "BLEEDS" to res.bleedsInput,
                        "FLEX/ATM" to res.flexInput,
                        "A/ICE" to res.antiIceInput
                    ),
                    isWide = isWide,
                    panelBg = panelBg
                )

                Text(
                    text = "OUTPUTS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
                PerfOutputGrid(
                    pairs = res.outputs,
                    isWide = isWide,
                    panelBg = panelBg
                )
            }
        }
    }
}

private fun vrefKtFromV2(baseVref: Double, weightRatio: Double): Int =
    (baseVref * sqrt(weightRatio.coerceIn(0.65, 1.15))).roundToInt()

// =====================================================================
// 2. TOP OF DESCENT (TOD) — bez przycisku pogody z METAR
// =====================================================================

private data class TodComputedResult(
    val todDistanceNm: String,
    val altDeltaFt: Int,
    val reqDescentRateFpm: Int,
    val estTimeMin: String
)

@Composable
private fun TodCalculatorSection(
    spec: AircraftCalcSpec,
    panelBg: Color,
    cardBg: Color,
    isWide: Boolean
) {
    var cruiseAltInput by remember(spec.code) { mutableStateOf("") }
    var targetAltInput by remember(spec.code) { mutableStateOf("") }
    var groundSpeedInput by remember(spec.code) { mutableStateOf("") }
    var fpaInput by remember(spec.code) { mutableStateOf("") }
    var windCompInput by remember(spec.code) { mutableStateOf("") }
    var result by remember(spec.code) { mutableStateOf<TodComputedResult?>(null) }

    var showClearDialog by remember(spec.code) { mutableStateOf(false) }
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear form") },
            text = { Text("Are you sure you want to clear all fields and results in this calculator?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        cruiseAltInput = ""
                        targetAltInput = ""
                        groundSpeedInput = ""
                        fpaInput = ""
                        windCompInput = ""
                        result = null
                    }
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "TOP OF DESCENT (TOD)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${spec.code} — ${spec.subtitle}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(onClick = { showClearDialog = true }) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear")
                }
            }

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcInputField(
                        value = cruiseAltInput,
                        onValueChange = { cruiseAltInput = it },
                        label = "Cruise Altitude (ft)",
                        placeholder = "e.g. 35000",
                        allowDecimal = false,
                        maxLength = 5,
                        modifier = m
                    )
                },
                second = { m ->
                    CalcInputField(
                        value = targetAltInput,
                        onValueChange = { targetAltInput = it },
                        label = "Target / Airport Alt (ft)",
                        placeholder = "e.g. 1000",
                        allowDecimal = false,
                        allowMinus = true,
                        maxLength = 5,
                        modifier = m
                    )
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcInputField(
                        value = groundSpeedInput,
                        onValueChange = { groundSpeedInput = it },
                        label = "Ground Speed (kt)",
                        placeholder = "e.g. 420",
                        allowDecimal = false,
                        maxLength = 3,
                        modifier = m
                    )
                },
                second = { m ->
                    CalcSelectField(
                        value = fpaInput,
                        onValueChange = { fpaInput = it },
                        options = listOf("2.5", "3.0", "3.5", "4.0"),
                        label = "Descent Angle / FPA (deg)",
                        placeholder = "3.0",
                        modifier = m
                    )
                }
            )

            CalcInputField(
                value = windCompInput,
                onValueChange = { windCompInput = it },
                label = "Avg Wind (+Head / -Tail kt)",
                placeholder = "e.g. 0 or -15",
                allowDecimal = false,
                allowMinus = true,
                maxLength = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val crz = cruiseAltInput.toDoubleOrNull() ?: 35000.0
                    val tgt = targetAltInput.toDoubleOrNull() ?: 0.0
                    val deltaAlt = max(0.0, crz - tgt)
                    val gs = (groundSpeedInput.toDoubleOrNull() ?: 420.0).coerceAtLeast(80.0)
                    val fpa = (fpaInput.toDoubleOrNull() ?: 3.0).coerceIn(1.0, 8.0)
                    val hw = windCompInput.toDoubleOrNull() ?: 0.0

                    val slope = tan(Math.toRadians(fpa))
                    val feetPerNm = if (slope > 0.001) 6076.12 * slope else 318.0
                    val baseNm = deltaAlt / feetPerNm
                    val windAdj = (1.0 - (hw / (gs * 2.0))).coerceIn(0.75, 1.30)
                    val distNm = baseNm * windAdj
                    val vsFpm = (gs * 101.26859 * slope).roundToInt()
                    val mins = (distNm / gs) * 60.0

                    result = TodComputedResult(
                        todDistanceNm = "${String.format(Locale.US, "%.1f", distNm)} NM",
                        altDeltaFt = deltaAlt.roundToInt(),
                        reqDescentRateFpm = -vsFpm,
                        estTimeMin = "${String.format(Locale.US, "%.1f", mins)} MIN"
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Calculate")
            }

            result?.let { r ->
                HorizontalDivider()
                Text(
                    text = "OUTPUTS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
                PerfOutputGrid(
                    pairs = listOf(
                        "TOD DIST" to r.todDistanceNm,
                        "ALT TO LOSE" to "${r.altDeltaFt} FT",
                        "DESCENT RATE" to "${r.reqDescentRateFpm} FPM",
                        "EST TIME" to r.estTimeMin
                    ),
                    isWide = isWide,
                    panelBg = panelBg
                )
            }
        }
    }
}

// =====================================================================
// 3. LANDING PERFORMANCE
// =====================================================================

private data class LandingComputedResult(
    val aptDisplay: String,
    val rwyDisplay: String,
    val lengthFt: Int,
    val ldaFt: Int,
    val elevFt: Int,
    val windDisplay: String,
    val hwStr: String,
    val xwStr: String,
    val oatStr: String,
    val qnhInHg: String,
    val rwyCond: String,
    val weightStr: String,
    val vrefAddStr: String,
    val methodStr: String,
    val flapsStr: String,
    val brakesStr: String,
    val reverseStr: String,
    val outputs: List<Pair<String, String>>
)

@Composable
private fun LandingCalculatorSection(
    spec: AircraftCalcSpec,
    weatherMap: Map<String, CachedAirportWeather>,
    airports: List<AirportEntity>,
    onRequestWeather: (String) -> Unit,
    panelBg: Color,
    cardBg: Color,
    isWide: Boolean
) {
    var airportIcao by remember(spec.code) { mutableStateOf("") }
    var runwayInput by remember(spec.code) { mutableStateOf("") }
    var weightTonsInput by remember(spec.code) { mutableStateOf("") }
    var oatInput by remember(spec.code) { mutableStateOf("") }
    var windInput by remember(spec.code) { mutableStateOf("") }
    var qnhHpaInput by remember(spec.code) { mutableStateOf("") }
    var rwyCondInput by remember(spec.code) { mutableStateOf("") }
    var vrefAddInput by remember(spec.code) { mutableStateOf("") }
    var flapsInput by remember(spec.code) { mutableStateOf("") }
    var brakesInput by remember(spec.code) { mutableStateOf("") }
    var reverseInput by remember(spec.code) { mutableStateOf("") }
    var statusMessage by remember(spec.code) { mutableStateOf<String?>(null) }
    var computed by remember(spec.code) { mutableStateOf<LandingComputedResult?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val matchedAirport = remember(airportIcao, airports) {
        airports.find { it.icao.equals(airportIcao.trim(), ignoreCase = true) }
    }
    val runwayOptions = remember(matchedAirport) { extractRunwayCandidates(matchedAirport) }

    fun applyMetarToLanding(icao: String, metar: MetarResponseItem) {
        val apt = airports.find { it.icao.equals(icao, ignoreCase = true) }
        val windDirStr = metar.wdir?.let { String.format(Locale.US, "%03d", it) } ?: "000"
        val windSpdStr = String.format(Locale.US, "%02d", metar.wspd ?: 0)
        windInput = "$windDirStr/$windSpdStr"
        metar.temp?.let { oatInput = it.roundToInt().toString() }
        metar.altim?.let { qnhHpaInput = it.roundToInt().toString() }

        val bestRwy = selectBestHeadwindRunway(apt, metar.wdir, metar.wspd)
        if (bestRwy != null) {
            runwayInput = bestRwy
        }

        val wx = (metar.wxString ?: "").uppercase()
        rwyCondInput = if ("RA" in wx || "DZ" in wx || "SN" in wx || "TS" in wx) "WET" else "DRY"

        statusMessage = if (bestRwy != null) {
            "Loaded weather for $icao • RWY $bestRwy (headwind)"
        } else {
            "Loaded weather for $icao"
        }
    }

    LaunchedEffect(airportIcao, weatherMap[airportIcao.uppercase()]?.metar) {
        val clean = airportIcao.trim().uppercase()
        val metar = weatherMap[clean]?.metar
        if (clean.length == 4 && metar != null && statusMessage == "Loading $clean...") {
            applyMetarToLanding(clean, metar)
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
            Text(
                text = "LANDING PERFORMANCE",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${spec.code} — ${spec.subtitle}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            WeatherAndClearActionRow(
                statusMessage = statusMessage,
                onLoadWeather = {
                    val clean = airportIcao.trim().uppercase()
                    if (clean.length == 4) {
                        statusMessage = "Loading $clean..."
                        coroutineScope.launch {
                            onRequestWeather(clean)
                            val cachedMetar = weatherMap[clean]?.metar
                            if (cachedMetar != null) {
                                applyMetarToLanding(clean, cachedMetar)
                            }
                        }
                    } else {
                        statusMessage = "Enter 4-letter Airport ICAO first"
                    }
                },
                onConfirmClear = {
                    airportIcao = ""
                    runwayInput = ""
                    weightTonsInput = ""
                    oatInput = ""
                    windInput = ""
                    qnhHpaInput = ""
                    rwyCondInput = ""
                    vrefAddInput = ""
                    flapsInput = ""
                    brakesInput = ""
                    reverseInput = ""
                    statusMessage = null
                    computed = null
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcInputField(
                        value = airportIcao,
                        onValueChange = { airportIcao = it },
                        label = "Airport (ICAO)",
                        placeholder = "e.g. EPGD",
                        keyboardType = KeyboardType.Text,
                        maxLength = 4,
                        uppercase = true,
                        modifier = m
                    )
                },
                second = { m ->
                    if (runwayOptions.isNotEmpty()) {
                        CalcSelectField(
                            value = runwayInput,
                            onValueChange = { runwayInput = it },
                            options = runwayOptions,
                            label = "Runway",
                            placeholder = "Select runway",
                            modifier = m
                        )
                    } else {
                        CalcInputField(
                            value = runwayInput,
                            onValueChange = { runwayInput = it },
                            label = "Runway",
                            placeholder = "e.g. 29",
                            keyboardType = KeyboardType.Text,
                            maxLength = 4,
                            uppercase = true,
                            modifier = m
                        )
                    }
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcInputField(
                        value = weightTonsInput,
                        onValueChange = { weightTonsInput = it },
                        label = "Landing Weight (t)",
                        placeholder = "e.g. 58.0",
                        maxLength = 6,
                        modifier = m
                    )
                },
                second = { m ->
                    CalcInputField(
                        value = windInput,
                        onValueChange = { raw ->
                            windInput = raw.filter { it.isDigit() || it == '/' }.take(7)
                        },
                        label = "Wind (DDD/KT)",
                        placeholder = "e.g. 300/13",
                        keyboardType = KeyboardType.Text,
                        maxLength = 7,
                        modifier = m
                    )
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcInputField(
                        value = oatInput,
                        onValueChange = { oatInput = it },
                        label = "OAT (°C)",
                        placeholder = "e.g. 12",
                        allowMinus = true,
                        maxLength = 4,
                        modifier = m
                    )
                },
                second = { m ->
                    CalcInputField(
                        value = qnhHpaInput,
                        onValueChange = { qnhHpaInput = it },
                        label = "QNH (hPa)",
                        placeholder = "e.g. 1013",
                        allowDecimal = false,
                        maxLength = 4,
                        modifier = m
                    )
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcSelectField(
                        value = rwyCondInput,
                        onValueChange = { rwyCondInput = it },
                        options = listOf("DRY", "WET", "CONTAMINATED"),
                        label = "Runway Condition",
                        placeholder = "DRY / WET",
                        modifier = m
                    )
                },
                second = { m ->
                    CalcSelectField(
                        value = vrefAddInput,
                        onValueChange = { vrefAddInput = it },
                        options = listOf("0", "5", "10", "15"),
                        label = "VREF Additive (kt)",
                        placeholder = "5",
                        modifier = m
                    )
                }
            )

            CalcTwoColRow(
                isWide = isWide,
                first = { m ->
                    CalcSelectField(
                        value = flapsInput,
                        onValueChange = { flapsInput = it },
                        options = spec.landingFlapOptions,
                        label = "Flaps",
                        placeholder = spec.defaultFlapsLanding,
                        modifier = m
                    )
                },
                second = { m ->
                    CalcSelectField(
                        value = brakesInput,
                        onValueChange = { brakesInput = it },
                        options = listOf("AUTO", "LOW / 1", "MED / 3", "MAX"),
                        label = "Brakes / Autobrake",
                        placeholder = "AUTO",
                        modifier = m
                    )
                }
            )

            CalcSelectField(
                value = reverseInput,
                onValueChange = { reverseInput = it },
                options = listOf("YES", "NO", "MAX"),
                label = "Reverse Thrust",
                placeholder = "YES",
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val icaoClean = airportIcao.trim().uppercase().ifEmpty { "ICAO" }
                    val apt = airports.find { it.icao.equals(icaoClean, ignoreCase = true) }
                    val rwyClean = runwayInput.trim().uppercase().ifEmpty {
                        runwayOptions.firstOrNull() ?: "29"
                    }
                    val hdgDeg = parseRunwayHeadingDeg(apt, rwyClean)
                    val ldaFt = parseRunwayLengthFt(apt, rwyClean)
                    val elevFt = parseElevFtFromAirport(apt) ?: 0

                    val windParts = windInput.split("/")
                    val wDir = windParts.getOrNull(0)?.trim()?.toIntOrNull()
                    val wSpd = windParts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
                    val windFormatted = if (wDir != null) {
                        "${String.format(Locale.US, "%03d", wDir)}/${String.format(Locale.US, "%02d", wSpd)}"
                    } else {
                        windInput.ifBlank { "000/00" }
                    }

                    val (hwStr, xwStr) = hwXwStrings(wDir, wSpd, hdgDeg)
                    val hwVal = hwStr.toDoubleOrNull() ?: 0.0
                    val oatVal = oatInput.toDoubleOrNull() ?: 15.0
                    val qnhVal = qnhHpaInput.toDoubleOrNull() ?: 1013.25
                    val condClean = rwyCondInput.trim().uppercase().ifEmpty { "DRY" }

                    val weightTons = (weightTonsInput.toDoubleOrNull() ?: (spec.mlwTons * 0.88)).coerceAtLeast(20.0)
                    val weightRatio = (weightTons / spec.mlwTons).coerceIn(0.65, 1.2)
                    val vrefAdd = (vrefAddInput.toIntOrNull() ?: 5).coerceIn(0, 20)
                    val flapsOut = flapsInput.trim().uppercase().ifEmpty { spec.defaultFlapsLanding }
                    val brakesOut = brakesInput.trim().uppercase().ifEmpty { "AUTO" }
                    val revOut = reverseInput.trim().uppercase().ifEmpty { "YES" }

                    val condFactor = when {
                        condClean.contains("CONTAM") -> 1.50
                        condClean.contains("WET") -> 1.25
                        else -> 1.0
                    }
                    val windFactor = if (hwVal >= 0) (1.0 - (hwVal / 10.0) * 0.04).coerceAtLeast(0.75) else (1.0 + (abs(hwVal) / 10.0) * 0.12)
                    val altFactor = 1.0 + max(0.0, elevFt / 1000.0) * 0.035
                    val brakeFactor = when {
                        brakesOut.contains("MAX") -> 0.86
                        brakesOut.contains("LOW") || brakesOut.endsWith("1") -> 1.15
                        else -> 1.0
                    }
                    val revFactor = if (revOut.startsWith("N")) 1.08 else 1.0

                    val actualDistFt = (spec.baseLandingDistFt * weightRatio * altFactor * windFactor * condFactor * brakeFactor * revFactor).roundToInt()
                    val factoredDistFt = (actualDistFt * 1.265).roundToInt()
                    val marginFt = ldaFt - factoredDistFt

                    val vref = (spec.baseVrefKt * sqrt(weightRatio)).roundToInt()
                    val vapp = vref + vrefAdd

                    val brakesOutputLabel = if (spec.family == AirframeFamily.AIRBUS) "AUTO LOW" else spec.defaultBrakes

                    val outList = listOf(
                        "ACTUAL LANDING DISTANCE" to "$actualDistFt FT",
                        "FACTORED LANDING DISTANCE" to "$factoredDistFt FT",
                        "FACTORED DISTANCE MARGIN" to "$marginFt FT",
                        "RWY LIM" to "${String.format(Locale.US, "%.1f", spec.mlwTons)}T",
                        "FLAPS" to flapsOut,
                        "VAPP" to "$vapp KT",
                        "BRAKES" to brakesOutputLabel
                    )

                    computed = LandingComputedResult(
                        aptDisplay = icaoClean,
                        rwyDisplay = "$rwyClean/+0",
                        lengthFt = ldaFt,
                        ldaFt = ldaFt,
                        elevFt = elevFt,
                        windDisplay = windFormatted,
                        hwStr = hwStr,
                        xwStr = xwStr,
                        oatStr = oatVal.roundToInt().toString(),
                        qnhInHg = hpaToInHg(qnhVal),
                        rwyCond = condClean,
                        weightStr = String.format(Locale.US, "%.1f", weightTons),
                        vrefAddStr = vrefAdd.toString(),
                        methodStr = "INFLIGHT",
                        flapsStr = flapsOut,
                        brakesStr = brakesOut,
                        reverseStr = revOut,
                        outputs = outList
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Calculate")
            }

            computed?.let { res ->
                HorizontalDivider()
                Text(
                    text = "RUNWAY AND WEATHER",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
                PerfOutputGrid(
                    pairs = listOf(
                        "APT" to res.aptDisplay,
                        "WIND" to res.windDisplay,
                        "RWY" to res.rwyDisplay,
                        "HW/XW" to "${res.hwStr}/${res.xwStr}",
                        "LENGTH" to "${res.lengthFt} FT",
                        "OAT" to "${res.oatStr}°C",
                        "LDA" to "${res.ldaFt} FT",
                        "QNH" to res.qnhInHg,
                        "ELEV" to "${res.elevFt} FT",
                        "RWY COND" to res.rwyCond
                    ),
                    isWide = isWide,
                    panelBg = panelBg
                )

                Text(
                    text = "INPUTS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
                PerfOutputGrid(
                    pairs = listOf(
                        "WEIGHT" to "${res.weightStr}T",
                        "FLAPS" to res.flapsStr,
                        "VREF ADD" to res.vrefAddStr,
                        "BRAKES" to res.brakesStr,
                        "METHOD" to res.methodStr,
                        "REVERSE" to res.reverseStr
                    ),
                    isWide = isWide,
                    panelBg = panelBg
                )

                Text(
                    text = "OUTPUTS",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.primary
                )
                PerfOutputGrid(
                    pairs = res.outputs,
                    isWide = isWide,
                    panelBg = panelBg
                )
            }
        }
    }
}