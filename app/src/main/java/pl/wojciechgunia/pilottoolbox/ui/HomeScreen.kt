package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pl.wojciechgunia.pilottoolbox.data.AirportEntity
import pl.wojciechgunia.pilottoolbox.data.ChecklistData
import pl.wojciechgunia.pilottoolbox.data.ChecklistEntity

@Composable
fun HomeScreen(viewModel: HomeViewModel,
               onNavigateToCharts: (String, String) -> Unit) {
    val showDialog by viewModel.showRouteDialog.collectAsState()
    val isEditMode by viewModel.isEditMode.collectAsState()
    val widgets by viewModel.widgets.collectAsState()

    // Stany pobrane z bazy
    val activeRoute by viewModel.activeRoute.collectAsState()
    val depAirport by viewModel.depAirport.collectAsState()
    val desAirport by viewModel.desAirport.collectAsState()
    val allChecklists by viewModel.allChecklists.collectAsState()
    val parsedChecklist by viewModel.parsedChecklist.collectAsState()

    // TEN BLOK ODPOWIADA ZA POKAZANIE POPUPA:
    if (showDialog) {
        RouteSetupDialog(
            lastRoute = viewModel.lastRoute,
            onStartRoute = { dep, des -> viewModel.startNewRoute(dep, des) },
            onContinueLast = { viewModel.continueLastRoute() },
            onContinueNoRoute = { viewModel.continueWithoutRoute() }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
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
            itemsIndexed(visibleWidgets) { _, widget ->
                WidgetContainer(
                    title = widget.type.title,
                    onEditClicked = { viewModel.toggleEditMode(true) }
                ) {
                    when (widget.type) {
                        WidgetType.WEATHER -> WeatherWidgetContent(activeRoute)
                        WidgetType.AIRPORTS -> AirportsWidgetContent(activeRoute, depAirport, desAirport)
                        WidgetType.CHARTS -> ChartsWidgetContent(activeRoute, onNavigateToCharts)
                        WidgetType.CHECKLISTS -> ChecklistsWidgetContent(activeRoute, allChecklists, parsedChecklist, viewModel)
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
            // Ciemniejsza belka nagłówka widgetu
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
fun WeatherWidgetContent(route: RouteInfo?) {
    if (route == null || route.depIcao.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.WbCloudy, contentDescription = "No Route", modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Dep ${route.depIcao}", "Arr ${route.desIcao}")

    Column {
        TabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, title ->
                Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Air, contentDescription = "Wind")
                Text("240/15KT")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Thermostat, contentDescription = "Temp")
                Text("12°C")
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Speed, contentDescription = "QNH")
                Text("1013 hPa")
            }
            // Zamiast tekstu VFR może być zielony badge
            Badge(containerColor = Color(0xFF00E676)) {
                Text("VFR", modifier = Modifier.padding(4.dp), color = Color.Black)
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
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("TWR: ${currentApt.freqTwr}", style = MaterialTheme.typography.bodyMedium)
                    Text("APP: ${currentApt.freqApp}", style = MaterialTheme.typography.bodyMedium)
                    Text("GND: ${currentApt.freqGnd}", style = MaterialTheme.typography.bodyMedium)
                    Text("DEL: ${currentApt.freqDel}", style = MaterialTheme.typography.bodyMedium)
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
            Icon(Icons.Default.FactCheck, contentDescription = "No Route", modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    if (route.selectedAircraft == null) {
        // Wybór samolotu (wyświetla nazwy z bazy Room)
        var expanded by remember { mutableStateOf(false) }
        var tempSelection by remember { mutableStateOf(allChecklists.firstOrNull()?.aircraftCode ?: "") }

        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Box {
                OutlinedButton(onClick = { expanded = true }) {
                    Text(if (tempSelection.isNotEmpty()) tempSelection else "Wybierz samolot")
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
        // Interaktywna checklista z bazy
        var currentPhaseIndex by remember { mutableIntStateOf(0) }
        val phase = checklistData.phases.getOrNull(currentPhaseIndex)

        if (phase != null) {
            Column {
                Text("${phase.name} - ${route.selectedAircraft}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))

                phase.items.forEachIndexed { itemIndex, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = item.state,
                            onCheckedChange = { isChecked ->
                                viewModel.toggleChecklistItem(currentPhaseIndex, itemIndex, isChecked)
                            }
                        )
                        Text(item.task, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text(item.action, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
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

// Komponent dla Trybu Edycji Listy Widgetów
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