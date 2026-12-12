package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pl.wojciechgunia.pilottoolbox.data.AirportEntity
import pl.wojciechgunia.pilottoolbox.data.CachedAirportWeather
import pl.wojciechgunia.pilottoolbox.data.ChecklistData
import pl.wojciechgunia.pilottoolbox.data.ChecklistEntity
import pl.wojciechgunia.pilottoolbox.data.PilotDatabase.Companion.parseFrequencyEntries
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToCharts: (String, String) -> Unit
) {
    val showDialog by viewModel.showRouteDialog.collectAsState()
    val isEditMode by viewModel.isEditMode.collectAsState()
    val widgets by viewModel.widgets.collectAsState()

    // Stany pobrane z bazy i pogody
    val activeRoute by viewModel.activeRoute.collectAsState()
    val depAirport by viewModel.depAirport.collectAsState()
    val desAirport by viewModel.desAirport.collectAsState()
    val allChecklists by viewModel.allChecklists.collectAsState()
    val parsedChecklist by viewModel.parsedChecklist.collectAsState()
    val weatherMap by viewModel.weatherCacheMap.collectAsState()

    if (showDialog) {
        RouteSetupDialog(
            lastRoute = viewModel.lastRoute,
            onStartRoute = { dep, des -> viewModel.startNewRoute(dep, des) },
            onContinueLast = { viewModel.continueLastRoute() },
            onContinueNoRoute = { viewModel.continueWithoutRoute() }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (isEditMode) {
            itemsIndexed(widgets) { index, widget ->
                WidgetEditItem(
                    widget = widget,
                    isFirst = index == 0,
                    isLast = index == widgets.size - 1,
                    onMoveUp = { viewModel.moveWidgetUp(index) },
                    onMoveDown = { viewModel.moveWidgetDown(index) },
                    onVisibilityChange = { isVis -> viewModel.toggleWidgetVisibility(index, isVis) }
                )
            }
        } else {
            val visibleWidgets = widgets.filter { it.isVisible }
            if (visibleWidgets.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "All content hidden",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { viewModel.toggleEditMode(true) }) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Home screen settings",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(visibleWidgets) { _, widget ->
                    WidgetContainer(
                        title = widget.type.title,
                        onEditClicked = { viewModel.toggleEditMode(true) }
                    ) {
                        when (widget.type) {
                            WidgetType.WEATHER -> WeatherWidgetContent(
                                route = activeRoute,
                                weatherMap = weatherMap,
                                onRequestWeather = { icao -> viewModel.requestWeatherForAirport(icao, forceRefresh = false) }
                            )
                            WidgetType.AIRPORTS -> AirportsWidgetContent(activeRoute, depAirport, desAirport)
                            WidgetType.CHARTS -> ChartsWidgetContent(activeRoute, onNavigateToCharts)
                            WidgetType.CHECKLISTS -> ChecklistsWidgetContent(activeRoute, allChecklists, parsedChecklist, viewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RouteSetupDialog(
    lastRoute: RouteInfo,
    onStartRoute: (String, String) -> Unit,
    onContinueLast: () -> Unit,
    onContinueNoRoute: () -> Unit
) {
    var dep by remember { mutableStateOf("") }
    var des by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { /* blokujemy zamknięcie przez kliknięcie w tło */ },
        title = { Text("Route Setup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = dep,
                    onValueChange = { dep = it.take(4).uppercase() },
                    label = { Text("Dep Apt ICAO") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = des,
                    onValueChange = { des = it.take(4).uppercase() },
                    label = { Text("Des Apt ICAO") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onStartRoute(dep, des) },
                enabled = dep.length == 4 && des.length == 4
            ) {
                Text("Start route")
            }
        },
        dismissButton = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (lastRoute.depIcao.isNotEmpty() && lastRoute.desIcao.isNotEmpty()) {
                    TextButton(onClick = onContinueLast) {
                        Text("Continue last ${lastRoute.depIcao}-${lastRoute.desIcao}")
                    }
                }
                TextButton(onClick = onContinueNoRoute) {
                    Text("Continue no route")
                }
            }
        }
    )
}

@Composable
fun WidgetContainer(title: String, onEditClicked: () -> Unit, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = onEditClicked, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Settings, contentDescription = "Edit Widget", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box(modifier = Modifier.padding(16.dp)) {
                content()
            }
        }
    }
}

@Composable
fun WeatherWidgetContent(
    route: RouteInfo?,
    weatherMap: Map<String, CachedAirportWeather>,
    onRequestWeather: (String) -> Unit
) {
    if (route == null || route.depIcao.length != 4) {
        Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.WbCloudy,
                contentDescription = "Loading...",
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val hasDes = route.desIcao.length == 4
    val tabs = if (hasDes) listOf("Dep ${route.depIcao}", "Arr ${route.desIcao}") else listOf("Dep ${route.depIcao}")
    val activeIcao = if (selectedTab == 1 && hasDes) route.desIcao.uppercase() else route.depIcao.uppercase()

    LaunchedEffect(activeIcao) {
        onRequestWeather(activeIcao)
    }

    val metar = weatherMap[activeIcao]?.metar

    Column {
        TabRow(selectedTabIndex = selectedTab.coerceIn(0, tabs.lastIndex)) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
            }
        }
        Spacer(Modifier.height(16.dp))

        if (metar == null) {
            Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.WbCloudy,
                    contentDescription = "Loading...",
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val windDirStr = metar.wdir?.let { String.format(Locale.US, "%03d", it) } ?: "VRB"
            val windSpd = metar.wspd ?: 0
            val windText = "$windDirStr/${windSpd}KT"
            val tempText = metar.temp?.let { "${it.roundToInt()}°C" } ?: "—"
            val qnhText = metar.altim?.let { "${it.roundToInt()} hPa" } ?: "—"
            val fltCat = metar.computedFlightCategory()
            val badgeColor = flightCategoryColor(fltCat)

            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Air, contentDescription = "Wind")
                    Text(windText, style = MaterialTheme.typography.bodyMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Thermostat, contentDescription = "Temp")
                    Text(tempText, style = MaterialTheme.typography.bodyMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Speed, contentDescription = "QNH")
                    Text(qnhText, style = MaterialTheme.typography.bodyMedium)
                }
                Badge(containerColor = badgeColor) {
                    Text(fltCat, modifier = Modifier.padding(4.dp), color = Color.White)
                }
            }
        }
    }
}

@Composable
fun AirportsWidgetContent(route: RouteInfo?, depApt: AirportEntity?, desApt: AirportEntity?) {
    if (route == null || route.depIcao.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.FlightTakeoff, contentDescription = "No Route", modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Dep ${route.depIcao}", "Arr ${route.desIcao}")
    val currentApt = if (selectedTab == 0) depApt else desApt

    Column {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
            }
        }
        Spacer(Modifier.height(16.dp))

        if (currentApt != null) {
            val freqEntries = remember(currentApt.frequencies) {
                parseFrequencyEntries(currentApt.frequencies)
            }
            val twrFreq = freqEntries.firstOrNull { it.station.equals("TWR", ignoreCase = true) }?.frequency
            val firstAppFreq = freqEntries.firstOrNull { it.station.equals("APP", ignoreCase = true) }?.frequency
            val gndFreq = freqEntries.firstOrNull { it.station.equals("GND", ignoreCase = true) }?.frequency
            val delFreq = freqEntries.firstOrNull { it.station.equals("DEL", ignoreCase = true) }?.frequency

            val visibleFrequencies = buildList {
                if (!twrFreq.isNullOrBlank()) add("TWR" to twrFreq)
                if (!firstAppFreq.isNullOrBlank()) add("APP" to firstAppFreq)
                if (!gndFreq.isNullOrBlank()) add("GND" to gndFreq)
                if (!delFreq.isNullOrBlank()) add("DEL" to delFreq)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    visibleFrequencies.forEach { (station, freq) ->
                        Text("$station: $freq", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    currentApt.runways.split(",").forEach { runway ->
                        Text(runway.trim(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        } else {
            Text("Brak danych w bazie dla lotniska...", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
fun ChecklistsWidgetContent(
    route: RouteInfo?,
    allChecklists: List<ChecklistEntity>,
    checklistData: ChecklistData?,
    viewModel: HomeViewModel
) {
    if (route == null) {
        Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
            Icon(
                Icons.AutoMirrored.Filled.FactCheck,
                contentDescription = "No Route",
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    if (route.selectedAircraft == null) {
        var expanded by remember { mutableStateOf(false) }
        var tempSelection by remember { mutableStateOf(allChecklists.firstOrNull()?.aircraftCode ?: "") }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box {
                OutlinedButton(onClick = { expanded = true }) {
                    Text(tempSelection.ifEmpty { "Wybierz samolot" })
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    allChecklists.forEach { entity ->
                        DropdownMenuItem(
                            text = { Text("${entity.aircraftCode} - ${entity.aircraftFullName}") },
                            onClick = {
                                tempSelection = entity.aircraftCode
                                expanded = false
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { viewModel.setAircraft(tempSelection) },
                enabled = tempSelection.isNotEmpty()
            ) {
                Text("SELECT")
            }
        }
    } else if (checklistData != null) {
        var currentPhaseIndex by remember { mutableIntStateOf(0) }
        val phase = checklistData.phases.getOrNull(currentPhaseIndex)

        if (phase != null) {
            Column {
                Text(
                    "${phase.name} - ${route.selectedAircraft}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))

                phase.items.forEachIndexed { itemIndex, item ->
                    when {
                        !item.space.isNullOrBlank() -> {
                            val lines = item.space.toIntOrNull()?.coerceAtLeast(1) ?: 1
                            Spacer(modifier = Modifier.height((lines * 16).dp))
                        }

                        !item.comment.isNullOrBlank() -> {
                            val textAlign = when (item.align?.trim()?.lowercase()) {
                                "center" -> TextAlign.Center
                                "right" -> TextAlign.End
                                else -> TextAlign.Start
                            }
                            Text(
                                text = item.comment,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp, horizontal = 4.dp),
                                textAlign = textAlign,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        else -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.state,
                                    onCheckedChange = { isChecked ->
                                        viewModel.toggleChecklistItem(currentPhaseIndex, itemIndex, isChecked)
                                    }
                                )
                                Text(
                                    text = item.task,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 6.dp),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = item.action,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 6.dp),
                                    textAlign = TextAlign.End,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = { viewModel.resetChecklistPhase(currentPhaseIndex) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.RestartAlt, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("RESET")
                }
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(
                        onClick = { currentPhaseIndex-- },
                        enabled = currentPhaseIndex > 0
                    ) { Text("PREVIOUS") }

                    TextButton(
                        onClick = { currentPhaseIndex++ },
                        enabled = currentPhaseIndex < checklistData.phases.size - 1
                    ) { Text("NEXT") }
                }
            }
        }
    }
}

@Composable
fun ChartsWidgetContent(
    route: RouteInfo?,
    onNavigateToCharts: (String, String) -> Unit
) {
    if (route == null || route.depIcao.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Map, contentDescription = "No Route", modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onNavigateToCharts(route.depIcao, "GND") }, modifier = Modifier.weight(1f)) { Text("GND ${route.depIcao}") }
            Button(onClick = { onNavigateToCharts(route.depIcao, "SID") }, modifier = Modifier.weight(1f)) { Text("SID ${route.depIcao}") }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onNavigateToCharts(route.desIcao, "STAR") }, modifier = Modifier.weight(1f)) { Text("STAR ${route.desIcao}") }
            Button(onClick = { onNavigateToCharts(route.desIcao, "APP") }, modifier = Modifier.weight(1f)) { Text("APP ${route.desIcao}") }
            Button(onClick = { onNavigateToCharts(route.desIcao, "GND") }, modifier = Modifier.weight(1f)) { Text("GND ${route.desIcao}") }
        }
    }
}

@Composable
fun WidgetEditItem(
    widget: WidgetState,
    isFirst: Boolean,
    isLast: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onVisibilityChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(widget.type.title, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = widget.isVisible, onCheckedChange = onVisibilityChange)
                    Spacer(Modifier.width(8.dp))
                    Text(if (widget.isVisible) "Visible" else "Hidden")
                }
            }
            Column {
                IconButton(onClick = onMoveUp, enabled = !isFirst) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Up")
                }
                IconButton(onClick = onMoveDown, enabled = !isLast) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Down")
                }
            }
        }
    }
}