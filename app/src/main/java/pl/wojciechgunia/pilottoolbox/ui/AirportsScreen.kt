package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Map
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import pl.wojciechgunia.pilottoolbox.data.PilotDatabase.Companion.parseFrequencyEntries
import pl.wojciechgunia.pilottoolbox.data.PilotDatabase.Companion.parseIlsEntries

@Composable
fun AirportsScreen(
    viewModel: HomeViewModel,
    onNavigateToCharts: (AirportTabMode, String) -> Unit,
    onNavigateToWeather: (AirportTabMode, String) -> Unit
) {
    val activeRoute by viewModel.activeRoute.collectAsState()
    val selectedMode by viewModel.selectedAirportTabMode.collectAsState()
    val otherIcao by viewModel.otherIcao.collectAsState()
    val searchQuery by viewModel.airportSearchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val airport by viewModel.currentAirportDetails.collectAsState()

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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (airport == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedMode == AirportTabMode.OTHER && otherIcao.length != 4) {
                            "Search and select an airport"
                        } else {
                            "No airport data found"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val apt = airport!!
                val ilsEntries = remember(apt.ils) { parseIlsEntries(apt.ils) }
                val frequencyEntries = remember(apt.frequencies) { parseFrequencyEntries(apt.frequencies) }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${apt.icao} — ${apt.fullName}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider()
                        AirportInfoRow("City", apt.city)
                        AirportInfoRow("Country", apt.country)
                        if (apt.elevation.isNotBlank()) {
                            AirportInfoRow("Elevation", apt.elevation)
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "RUNWAYS",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider()
                        apt.runways.split(",").map { it.trim() }.filter { it.isNotEmpty() }.forEach { rwy ->
                            Text(
                                text = rwy,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                if (ilsEntries.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "ILS",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider()
                            ilsEntries.forEach { ils ->
                                AirportInfoRow(
                                    label = "RWY ${ils.runway} — ${ils.category}",
                                    value = "${ils.frequency} MHz"
                                )
                            }
                        }
                    }
                }

                if (frequencyEntries.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "FREQUENCIES",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            HorizontalDivider()
                            frequencyEntries.forEach { freq ->
                                AirportInfoRow(
                                    label = freq.station,
                                    value = "${freq.frequency} MHz"
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { onNavigateToCharts(selectedMode, apt.icao) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Charts (${apt.icao})")
                    }
                    Button(
                        onClick = { onNavigateToWeather(selectedMode, apt.icao) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Cloud, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Weather (${apt.icao})")
                    }
                }
            }
        }
    }
}

@Composable
private fun AirportInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}