package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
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

        val displayIcao = currentAirport?.icao
            ?: if (selectedMode == AirportTabMode.OTHER && otherIcao.length == 4) otherIcao else "ICAO"

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${reportTabs[selectedReportTab]} — $displayIcao",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Weather API integration coming soon.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}