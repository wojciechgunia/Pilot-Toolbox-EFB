package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.wojciechgunia.pilottoolbox.R
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.automirrored.filled.FactCheck

data class MenuItem(val title: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(viewModel: HomeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val configuration = LocalConfiguration.current
    // smallestScreenWidthDp rozróżnia telefon od tabletu niezależnie od obrotu ekranu
    val isTablet = configuration.smallestScreenWidthDp >= 600

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val selectedRoute by viewModel.selectedNavRoute.collectAsState()
    val isChartViewerOpen by viewModel.isChartViewerOpen.collectAsState()

    val isEditMode by viewModel.isEditMode.collectAsState()

    val menuItems = listOf(
        MenuItem("Home", Icons.Default.Home),
        MenuItem("Airports", Icons.Default.ConnectingAirports),
        MenuItem("Charts", Icons.Default.Map),
        MenuItem("Checklists", Icons.AutoMirrored.Filled.FactCheck),
        MenuItem("Weather", Icons.Default.Cloud),
        MenuItem("Calculators", Icons.Default.Calculate)
    )
    BackHandler(
        enabled = isEditMode || (selectedRoute == "Charts" && isChartViewerOpen) || selectedRoute != "Home"
    ) {
        when {
            isEditMode -> viewModel.cancelWidgetsEdit()
            selectedRoute == "Charts" && isChartViewerOpen -> viewModel.triggerCloseChartViewer()
            selectedRoute != "Home" -> viewModel.selectNavRoute("Home")
        }
    }

    val menuContent: @Composable (ColumnScope.() -> Unit) = {
        Spacer(Modifier.height(16.dp))
        menuItems.forEach { item ->
            NavigationDrawerItem(
                icon = { Icon(item.icon, contentDescription = null) },
                label = { Text(item.title) },
                selected = selectedRoute == item.title,
                onClick = {
                    viewModel.selectNavRoute(item.title)
                    scope.launch { drawerState.close() }
                },
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
        NavigationDrawerItem(
            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
            label = { Text("Settings") },
            selected = selectedRoute == "Settings",
            onClick = {
                viewModel.selectNavRoute("Settings")
                scope.launch { drawerState.close() }
            },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding).padding(bottom = 16.dp)
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isTablet,
        drawerContent = {
            if (!isTablet) {
                ModalDrawerSheet {
                    Spacer(Modifier.height(16.dp))
                    Text("PilotToolbox", modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.titleLarge)
                    HorizontalDivider()
                    menuContent()
                }
            }
        }
    ) {
        Row(Modifier.fillMaxSize()) {
            if (isTablet) {
                NavigationRail(
                    Modifier.fillMaxHeight(),
                    header = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_pilot_toolbox_logo),
                            contentDescription = "PilotToolbox Logo",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(52.dp).padding(2.dp),
                        )
                    }
                ) {
                    menuItems.forEach { item ->
                        NavigationRailItem(
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(item.title) },
                            selected = selectedRoute == item.title,
                            onClick = { viewModel.selectNavRoute(item.title) }
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    NavigationRailItem(
                        icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                        label = { Text("Settings") },
                        selected = selectedRoute == "Settings",
                        onClick = { viewModel.selectNavRoute("Settings") }
                    )
                }
            }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            if (!isEditMode) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "PilotToolbox",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        },
                        navigationIcon = {
                            if (isEditMode) {
                                IconButton(onClick = { viewModel.cancelWidgetsEdit() }) {
                                    Icon(Icons.Default.Close, contentDescription = "Cancel")
                                }
                            } else if (!isTablet) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                    Icon(Icons.Default.Menu, contentDescription = "Menu")
                                }
                            }
                        },
                        actions = {
                            if (isEditMode) {
                                TextButton(onClick = { viewModel.saveWidgets() }) {
                                    Text("SAVE")
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            ) { paddingValues ->
                Box(modifier = Modifier.padding(paddingValues).fillMaxSize()) {
                    when (selectedRoute) {
                        "Home" -> HomeScreen(
                            viewModel = viewModel,
                            onNavigateToCharts = { icao, type ->
                                val mode = when (icao.uppercase()) {
                                    viewModel.activeRoute.value?.depIcao?.uppercase() -> AirportTabMode.DEP
                                    viewModel.activeRoute.value?.desIcao?.uppercase() -> AirportTabMode.DES
                                    else -> AirportTabMode.OTHER
                                }
                                viewModel.openChartsWithContext(mode, icao, type)
                                viewModel.selectNavRoute("Charts")
                            }
                        )
                        "Airports" -> AirportsScreen(
                            viewModel = viewModel,
                            onNavigateToCharts = { mode, icao ->
                                viewModel.openChartsWithContext(mode, icao)
                                viewModel.selectNavRoute("Charts")
                            },
                            onNavigateToWeather = { mode, icao ->
                                viewModel.openWeatherWithContext(mode, icao)
                                viewModel.selectNavRoute("Weather")
                            }
                        )
                        "Charts" -> ChartsScreen(viewModel = viewModel)
                        "Weather" -> WeatherScreen(viewModel = viewModel)
                        "Checklists" -> ChecklistsScreen(viewModel = viewModel)
                        "Settings" -> SettingsScreen(
                            viewModel = viewModel,
                            onNavigateToHomeEdit = { viewModel.selectNavRoute("Home")},
                            onOpenContentManager = { viewModel.selectNavRoute("Content Manager") }
                        )
                        "Content Manager" -> ContentManagerScreen(
                            packManager = viewModel.contentPackManager,
                            onBackToSettings = { viewModel.selectNavRoute("Settings") }
                        )
                        "Calculators" -> CalculatorsScreen(viewModel = viewModel)
                        else -> CenterText("Screen: $selectedRoute")
                    }
                }
            }
        }
    }
}

@Composable
fun CenterText(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(text) }
}