package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun SettingsScreen(
    viewModel: HomeViewModel,
    onNavigateToHomeEdit: () -> Unit,
    onOpenContentManager: () -> Unit
) {
    val themeMode by viewModel.themeMode.collectAsState()
    val activeRoute by viewModel.activeRoute.collectAsState()

    var depInput by remember(activeRoute?.depIcao) {
        mutableStateOf(activeRoute?.depIcao ?: viewModel.lastRoute.depIcao)
    }
    var desInput by remember(activeRoute?.desIcao) {
        mutableStateOf(activeRoute?.desIcao ?: viewModel.lastRoute.desIcao)
    }
    var savedBanner by remember { mutableStateOf(false) }

    val canSaveRoute = (depInput.isBlank() || depInput.length == 4) &&
            (desInput.isBlank() || desInput.length == 4) &&
            (depInput.length == 4 || desInput.length == 4)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 2. Formularz zmiany lotniska DEP / DES ze wspólnym SAVE
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FlightTakeoff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Change route (DEP / DES)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = depInput,
                    onValueChange = {
                        depInput = it.filter { ch -> ch.isLetterOrDigit() }.take(4).uppercase()
                        savedBanner = false
                    },
                    label = { Text("DEP ICAO") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = desInput,
                    onValueChange = {
                        desInput = it.filter { ch -> ch.isLetterOrDigit() }.take(4).uppercase()
                        savedBanner = false
                    },
                    label = { Text("DES ICAO") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        viewModel.updateRouteAirports(depInput, desInput)
                        savedBanner = true
                    },
                    enabled = canSaveRoute,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("LOAD")
                }

                if (savedBanner) {
                    Text(
                        text = "Route changed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // 1. Tryb wyświetlania
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Display mode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                val modes = listOf(
                    AppThemeMode.SYSTEM to "System",
                    AppThemeMode.LIGHT to "Light mode",
                    AppThemeMode.DARK to "Dark mode"
                )

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    modes.forEachIndexed { index, (mode, label) ->
                        SegmentedButton(
                            selected = themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        // 3. Przycisk przejścia na ustawienia ekranu głównego
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Home screen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = {
                        viewModel.toggleEditMode(true)
                        onNavigateToHomeEdit()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.DashboardCustomize,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Home screen settings")
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Content Manager",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = onOpenContentManager,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Content Manager")
                    }
                }
            }
        }
    }
}