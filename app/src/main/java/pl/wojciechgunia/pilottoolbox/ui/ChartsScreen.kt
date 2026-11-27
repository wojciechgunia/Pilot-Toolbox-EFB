package pl.wojciechgunia.pilottoolbox.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import pl.wojciechgunia.pilottoolbox.data.ChartEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

@Composable
fun ChartsScreen(viewModel: HomeViewModel) {
    val activeRoute by viewModel.activeRoute.collectAsState()
    val selectedIcao by viewModel.selectedChartIcao.collectAsState()
    val selectedType by viewModel.selectedChartType.collectAsState()
    val charts by viewModel.chartsForSelectedAirport.collectAsState()

    var selectedChart by remember { mutableStateOf<ChartEntity?>(null) }
    var customIcaoMode by remember { mutableStateOf(false) }
    var customIcaoInput by remember { mutableStateOf("") }

    val chartTypes = listOf("GND", "SID", "STAR", "APP", "GEN")
    val filteredCharts = charts.filter { it.type.equals(selectedType, ignoreCase = true) }

    // Jeśli wybrano konkretny chart, pokaż pełnoekranowy podgląd PDF
    if (selectedChart != null) {
        PdfChartViewer(
            chart = selectedChart!!,
            onClose = { selectedChart = null }
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // 1. Wybór lotniska (DEP / DES / Inne)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!activeRoute?.depIcao.isNullOrEmpty()) {
                FilterChip(
                    selected = !customIcaoMode && selectedIcao == activeRoute?.depIcao,
                    onClick = {
                        customIcaoMode = false
                        viewModel.selectChartIcao(activeRoute!!.depIcao)
                    },
                    label = { Text("DEP: ${activeRoute!!.depIcao}") }
                )
            }
            if (!activeRoute?.desIcao.isNullOrEmpty()) {
                FilterChip(
                    selected = !customIcaoMode && selectedIcao == activeRoute?.desIcao,
                    onClick = {
                        customIcaoMode = false
                        viewModel.selectChartIcao(activeRoute!!.desIcao)
                    },
                    label = { Text("DES: ${activeRoute!!.desIcao}") }
                )
            }
            FilterChip(
                selected = customIcaoMode,
                onClick = { customIcaoMode = true },
                label = { Text("Inne") }
            )
        }

        // Pole na własne 4-znakowe ICAO
        if (customIcaoMode) {
            OutlinedTextField(
                value = customIcaoInput,
                onValueChange = { input ->
                    val clean = input.take(4).uppercase()
                    customIcaoInput = clean
                    if (clean.length == 4) {
                        viewModel.selectChartIcao(clean)
                    }
                },
                label = { Text("Kod ICAO (np. EPPO)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        // 2. Zakładki typów chartów
        val selectedTabIndex = chartTypes.indexOf(selectedType).coerceAtLeast(0)
        TabRow(selectedTabIndex = selectedTabIndex) {
            chartTypes.forEach { type ->
                Tab(
                    selected = selectedType == type,
                    onClick = { viewModel.selectChartType(type) },
                    text = { Text(type) }
                )
            }
        }

        // 3. Lista chartów dla wybranego lotniska i typu
        if (filteredCharts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Brak chartów $selectedType dla $selectedIcao",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredCharts) { chart ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedChart = chart },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(chart.name, style = MaterialTheme.typography.titleMedium)
                                Text("${chart.airportIcao} • ${chart.type}", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfChartViewer(chart: ChartEntity, onClose: () -> Unit) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    var bitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Macierz inwersji kolorów dla trybu ciemnego (ciemne tło, jasna treść)
    val darkModeFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix(
                floatArrayOf(
                    -1f, 0f, 0f, 0f, 255f,
                    0f, -1f, 0f, 0f, 255f,
                    0f, 0f, -1f, 0f, 255f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    LaunchedEffect(chart.url) {
        isLoading = true
        errorMsg = null
        try {
            bitmaps = downloadAndRenderPdf(context, chart.url, "chart_${chart.id}.pdf")
        } catch (e: Exception) {
            errorMsg = "Błąd ładowania PDF: ${e.localizedMessage}"
        } finally {
            isLoading = false
        }
    }

    // Stan zoomu i przesuwania
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Column(modifier = Modifier.fillMaxSize().background(if (isDark) Color.Black else Color.White)) {
        // Pasek powrotu
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Wróć")
            }
            Text(
                text = "${chart.airportIcao} - ${chart.name}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> CircularProgressIndicator()
                errorMsg != null -> Text(errorMsg!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    ) {
                        items(bitmaps) { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = chart.name,
                                contentScale = ContentScale.FillWidth,
                                colorFilter = if (isDark) darkModeFilter else null,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun downloadAndRenderPdf(context: Context, urlString: String, fileName: String): List<Bitmap> =
    withContext(Dispatchers.IO) {
        val file = File(context.cacheDir, fileName)
        if (!file.exists()) {
            URL(urlString).openStream().use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
        }

        val renderedPages = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        // Skalujemy 2x dla ostrego tekstu na ekranach wysokiej rozdzielczości
                        val width = page.width * 2
                        val height = page.height * 2
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bitmap)
                        canvas.drawColor(AndroidColor.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        renderedPages.add(bitmap)
                    }
                }
            }
        }
        renderedPages
    }
