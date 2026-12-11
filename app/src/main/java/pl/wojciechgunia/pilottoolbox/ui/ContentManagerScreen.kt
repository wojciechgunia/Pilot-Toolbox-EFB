package pl.wojciechgunia.pilottoolbox.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import pl.wojciechgunia.pilottoolbox.LocalIsDarkTheme
import pl.wojciechgunia.pilottoolbox.data.ContentPackManager
import pl.wojciechgunia.pilottoolbox.data.ImportedPackFile
import pl.wojciechgunia.pilottoolbox.data.PackCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ContentManagerScreen(
    packManager: ContentPackManager,
    onBackToSettings: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val tableHeaderBg = if (isDark) Color(0xFF1A222E) else MaterialTheme.colorScheme.surfaceVariant
    val rowBg = if (isDark) Color(0xFF131922) else MaterialTheme.colorScheme.surface

    var selectedTab by remember { mutableStateOf(PackCategory.AIRPORTS) }
    var packs by remember { mutableStateOf<List<ImportedPackFile>>(emptyList()) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var pendingUpdateTarget by remember { mutableStateOf<ImportedPackFile?>(null) }
    var pendingDeleteTarget by remember { mutableStateOf<ImportedPackFile?>(null) }

    val scope = rememberCoroutineScope()

    BackHandler(onBack = onBackToSettings)

    fun refreshPacks(category: PackCategory) {
        scope.launch {
            packs = packManager.listPacks(category)
        }
    }

    LaunchedEffect(selectedTab) {
        refreshPacks(selectedTab)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val targetName = pendingUpdateTarget?.fileName
            pendingUpdateTarget = null
            scope.launch {
                val res = packManager.importOrUpdateFromUri(
                    category = selectedTab,
                    sourceUri = uri,
                    targetFileName = targetName
                )
                statusMessage = res.fold(
                    onSuccess = { msg -> msg },
                    onFailure = { err -> "Error: ${err.message}" }
                )
                packs = packManager.listPacks(selectedTab)
            }
        } else {
            pendingUpdateTarget = null
        }
    }

    if (pendingDeleteTarget != null) {
        val toDelete = pendingDeleteTarget!!
        AlertDialog(
            onDismissRequest = { pendingDeleteTarget = null },
            title = { Text("Delete file") },
            text = { Text("Remove ${toDelete.fileName} and reload database?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteTarget = null
                        scope.launch {
                            packManager.deletePack(selectedTab, toDelete.fileName)
                            statusMessage = "Deleted ${toDelete.fileName}"
                            packs = packManager.listPacks(selectedTab)
                        }
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackToSettings) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = "Content Manager",
                style = MaterialTheme.typography.titleLarge
            )
        }
        // 2 zakładki: Airports oraz Checklists
        TabRow(selectedTabIndex = selectedTab.ordinal) {
            PackCategory.entries.forEach { tab ->
                Tab(
                    selected = selectedTab == tab,
                    onClick = {
                        selectedTab = tab
                        statusMessage = null
                    },
                    text = { Text(tab.label) }
                )
            }
        }

        // Przycisk ładowania nowego pliku na górze
        Button(
            onClick = {
                pendingUpdateTarget = null
                filePickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                if (selectedTab == PackCategory.AIRPORTS) "Add airports" else "Add checklists"
            )
        }

        if (statusMessage != null) {
            Text(
                text = statusMessage!!,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Text(
            text = "Loaded files (alphabetical priority — 1st file wins on duplicates):",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Tabelka załadowanych plików z opcjami aktualizacji i usunięcia
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            if (packs.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No ${selectedTab.label.lowercase()} JSON files loaded",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                val hScroll = rememberScrollState()
                val vScroll = rememberScrollState()
                val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(hScroll)
                        .verticalScroll(vScroll)
                ) {
                    // Nagłówek tabeli
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FILE",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(190.dp)
                        )
                        Text(
                            text = if (selectedTab == PackCategory.AIRPORTS) "APT / CHARTS" else "ITEMS",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(120.dp)
                        )
                        Text(
                            text = "UPDATED",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(140.dp)
                        )
                        Text(
                            text = "ACTIONS",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace),
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(170.dp)
                        )
                    }

                    HorizontalDivider()

                    packs.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. ${item.fileName}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(190.dp)
                            )
                            Text(
                                text = if (selectedTab == PackCategory.AIRPORTS) {
                                    "${item.airportsCount} / ${item.chartsCount}"
                                } else {
                                    "${item.checklistsCount}"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                modifier = Modifier.width(120.dp)
                            )
                            Text(
                                text = dateFmt.format(Date(item.lastModifiedMs)),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(140.dp)
                            )
                            Row(
                                modifier = Modifier.width(170.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        pendingUpdateTarget = item
                                        filePickerLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Update", style = MaterialTheme.typography.labelSmall)
                                }

                                IconButton(
                                    onClick = { pendingDeleteTarget = item },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        }
    }
}
