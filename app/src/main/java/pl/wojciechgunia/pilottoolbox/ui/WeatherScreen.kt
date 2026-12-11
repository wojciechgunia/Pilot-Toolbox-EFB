package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun WeatherScreen(viewModel: HomeViewModel) {
    val activeRoute by viewModel.activeRoute.collectAsState()
    val selectedMode by viewModel.selectedAirportTabMode.collectAsState()
    val otherIcao by viewModel.otherIcao.collectAsState()
    val searchQuery by viewModel.airportSearchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val currentAirport by viewModel.currentAirportDetails.collectAsState()
    val currentWeather by viewModel.currentAirportWeather.collectAsState()

    var selectedReportTab by remember { mutableIntStateOf(0) }
    val reportTabs = listOf("METAR", "TAF")

    Column(modifier = Modifier.fillMaxSize()) {
        RouteAirportTabRow(
            activeRoute = activeRoute,
            selectedMode = selectedMode,
            otherIcao = otherIcao,
            onSelectMode = { viewModel.selectAirportTab(it) }
        )

        if (selectedMode == AirportTabMode.OTHER) {
            OtherAirportSearchSection(
                searchQuery = searchQuery,
                searchResults = searchResults,
                onQueryChange = { viewModel.onAirportSearchQueryChange(it) },
                onSelectAirport = { icao -> viewModel.selectOtherAirportFromSearch(icao) }
            )
        }

        TabRow(selectedTabIndex = selectedReportTab) {
            reportTabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedReportTab == index,
                    onClick = { selectedReportTab = index },
                    text = { Text(title) }
                )
            }
        }

        val targetIcao = when (selectedMode) {
            AirportTabMode.DEP -> activeRoute?.depIcao.orEmpty().trim().uppercase()
            AirportTabMode.DES -> activeRoute?.desIcao.orEmpty().trim().uppercase()
            AirportTabMode.OTHER -> otherIcao.trim().uppercase()
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            if (targetIcao.length != 4) {
                Text(
                    text = "Select or search a 4-letter ICAO airport",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (selectedReportTab == 0) {
                MetarGraphicalPanel(
                    cached = currentWeather,
                    airport = currentAirport,
                    onRefresh = { viewModel.requestWeatherForAirport(targetIcao, forceRefresh = true) }
                )
            } else {
                TafHourlyTablePanel(
                    cached = currentWeather,
                    onRefresh = { viewModel.requestWeatherForAirport(targetIcao, forceRefresh = true) }
                )
            }
        }
    }
}