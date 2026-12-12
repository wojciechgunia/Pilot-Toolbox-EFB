package pl.wojciechgunia.pilottoolbox.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun ChecklistsScreen(viewModel: HomeViewModel) {
    val activeRoute by viewModel.activeRoute.collectAsState()
    val allChecklists by viewModel.allChecklists.collectAsState()
    val checklistData by viewModel.parsedChecklist.collectAsState()

    var aircraftDropdownExpanded by remember { mutableStateOf(false) }
    var phaseDropdownExpanded by remember { mutableStateOf(false) }
    var currentPhaseIndex by remember { mutableIntStateOf(0) }

    val selectedAircraftCode = activeRoute?.selectedAircraft
        ?: allChecklists.firstOrNull()?.aircraftCode.orEmpty()

    LaunchedEffect(selectedAircraftCode) {
        currentPhaseIndex = 0
    }

    val phases = checklistData?.phases.orEmpty()
    val currentPhase = phases.getOrNull(currentPhaseIndex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Select samolotu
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
                    Text(
                        text = if (selectedAircraftCode.isNotEmpty()) {
                            val full = allChecklists.find { it.aircraftCode == selectedAircraftCode }?.aircraftFullName
                            "Aircraft: $selectedAircraftCode${if (full != null) " ($full)" else ""}"
                        } else {
                            "Select Aircraft"
                        }
                    )
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }
            }
            DropdownMenu(
                expanded = aircraftDropdownExpanded,
                onDismissRequest = { aircraftDropdownExpanded = false },
                modifier = Modifier.fillMaxWidth(0.88f)
            ) {
                allChecklists.forEach { entity ->
                    DropdownMenuItem(
                        text = { Text("${entity.aircraftCode} — ${entity.aircraftFullName}") },
                        onClick = {
                            viewModel.setAircraft(entity.aircraftCode)
                            aircraftDropdownExpanded = false
                        }
                    )
                }
            }
        }

        // 2. Select listy / fazy
        if (phases.isNotEmpty()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { phaseDropdownExpanded = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Checklist: ${currentPhase?.name ?: ""}"
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }
                DropdownMenu(
                    expanded = phaseDropdownExpanded,
                    onDismissRequest = { phaseDropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.88f)
                ) {
                    phases.forEachIndexed { idx, phase ->
                        DropdownMenuItem(
                            text = { Text(phase.name) },
                            onClick = {
                                currentPhaseIndex = idx
                                phaseDropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // 3. Lista zadań, komentarzy i odstępów dla wybranej fazy
        if (currentPhase != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${currentPhase.name} — $selectedAircraftCode",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))

                    currentPhase.items.forEachIndexed { itemIndex, item ->
                        when {
                            // Odstęp wierszowy {"space": "1"} / {"space": "2"}
                            !item.space.isNullOrBlank() -> {
                                val lines = item.space.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                Spacer(modifier = Modifier.height((lines * 16).dp))
                            }

                            // Komentarz {"comment": "...", "align": "left/center/right"}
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

                            // Standardowy wiersz z checkboxem — task i action po równe 50% (weight(1f))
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
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = { currentPhaseIndex-- },
                            enabled = currentPhaseIndex > 0
                        ) {
                            Text("PREVIOUS")
                        }
                        TextButton(
                            onClick = { currentPhaseIndex++ },
                            enabled = currentPhaseIndex < phases.size - 1
                        ) {
                            Text("NEXT")
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    OutlinedButton(
                        onClick = { viewModel.resetChecklistPhase(currentPhaseIndex) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("RESET")
                    }
                }
            }
        } else {
            Text(
                text = "No checklist available.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}