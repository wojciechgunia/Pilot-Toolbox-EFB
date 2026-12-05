package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import pl.wojciechgunia.pilottoolbox.data.AirportEntity

@Composable
fun RouteAirportTabRow(
    activeRoute: RouteInfo?,
    selectedMode: AirportTabMode,
    otherIcao: String,
    onSelectMode: (AirportTabMode) -> Unit
) {
    val hasDep = !activeRoute?.depIcao.isNullOrEmpty()
    val hasDes = !activeRoute?.desIcao.isNullOrEmpty()

    val tabs = remember(hasDep, hasDes) {
        buildList {
            if (hasDep) add(AirportTabMode.DEP)
            if (hasDes) add(AirportTabMode.DES)
            add(AirportTabMode.OTHER)
        }
    }

    val effectiveMode = when {
        selectedMode == AirportTabMode.DEP && !hasDep -> if (hasDes) AirportTabMode.DES else AirportTabMode.OTHER
        selectedMode == AirportTabMode.DES && !hasDes -> if (hasDep) AirportTabMode.DEP else AirportTabMode.OTHER
        else -> selectedMode
    }

    val selectedIndex = tabs.indexOf(effectiveMode).coerceAtLeast(0)
    val otherLabel = if (otherIcao.length == 4) "Other:$otherIcao" else "Other"

    TabRow(selectedTabIndex = selectedIndex) {
        tabs.forEach { mode ->
            when (mode) {
                AirportTabMode.DEP -> {
                    val code = activeRoute!!.depIcao
                    Tab(
                        selected = effectiveMode == AirportTabMode.DEP,
                        onClick = { onSelectMode(AirportTabMode.DEP) },
                        text = { Text("DEP: $code") }
                    )
                }
                AirportTabMode.DES -> {
                    val code = activeRoute!!.desIcao
                    Tab(
                        selected = effectiveMode == AirportTabMode.DES,
                        onClick = { onSelectMode(AirportTabMode.DES) },
                        text = { Text("DES: $code") }
                    )
                }
                AirportTabMode.OTHER -> {
                    Tab(
                        selected = effectiveMode == AirportTabMode.OTHER,
                        onClick = { onSelectMode(AirportTabMode.OTHER) },
                        text = { Text(otherLabel) }
                    )
                }
            }
        }
    }
}

@Composable
fun OtherAirportSearchSection(
    searchQuery: String,
    searchResults: List<AirportEntity>,
    onQueryChange: (String) -> Unit,
    onSelectAirport: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            singleLine = true,
            label = { Text("Search airport (ICAO, city, name)") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Clear")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth()
        )

        // Pokazuj listę wyników tylko gdy użytkownik coś wpisze
        if (searchQuery.isNotBlank()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (searchResults.isEmpty()) {
                    Text(
                        text = "No matching airports found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        searchResults.take(6).forEachIndexed { index, apt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectAirport(apt.icao) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${apt.icao} — ${apt.fullName}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${apt.city}, ${apt.country}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (index < searchResults.take(6).lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}