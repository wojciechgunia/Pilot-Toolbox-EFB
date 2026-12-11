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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pl.wojciechgunia.pilottoolbox.LocalIsDarkTheme
import pl.wojciechgunia.pilottoolbox.data.ChartEntity
import java.io.File
import java.net.URL

@Composable
fun ChartsScreen(viewModel: HomeViewModel) {
    val activeRoute by viewModel.activeRoute.collectAsState()
    val selectedMode by viewModel.selectedAirportTabMode.collectAsState()
    val otherIcao by viewModel.otherIcao.collectAsState()
    val searchQuery by viewModel.airportSearchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val selectedType by viewModel.selectedChartType.collectAsState()
    val charts by viewModel.chartsForSelectedAirport.collectAsState()
    val currentAirport by viewModel.currentAirportDetails.collectAsState()

    var selectedChart by remember { mutableStateOf<ChartEntity?>(null) }
    val closeChartTrigger by viewModel.closeChartTrigger.collectAsState()

    LaunchedEffect(closeChartTrigger) {
        if (closeChartTrigger > 0) {
            selectedChart = null
        }
    }

    LaunchedEffect(selectedChart) {
        viewModel.setChartViewerOpen(selectedChart != null)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.setChartViewerOpen(false)
        }
    }

    val chartTypes = listOf("GND", "SID", "STAR", "APP", "GEN")
    val filteredCharts = charts.filter { it.type.equals(selectedType, ignoreCase = true) }

    if (selectedChart != null) {
        PdfChartViewer(
            chart = selectedChart!!,
            onClose = { selectedChart = null }
        )
        return
    }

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

        val selectedTypeIndex = chartTypes.indexOf(selectedType).coerceAtLeast(0)
        TabRow(selectedTabIndex = selectedTypeIndex) {
            chartTypes.forEach { type ->
                Tab(
                    selected = selectedType == type,
                    onClick = { viewModel.selectChartType(type) },
                    text = { Text(type) }
                )
            }
        }

        val targetCode = when (selectedMode) {
            AirportTabMode.DEP -> activeRoute?.depIcao.orEmpty().trim().uppercase()
            AirportTabMode.DES -> activeRoute?.desIcao.orEmpty().trim().uppercase()
            AirportTabMode.OTHER -> otherIcao.trim().uppercase()
        }

        if (filteredCharts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (targetCode.length == 4) {
                        "No $selectedType charts for $targetCode"
                    } else {
                        "Select an airport to view charts"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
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
                            Icon(
                                Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(chart.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${chart.airportIcao} • ${chart.type}",
                                    style = MaterialTheme.typography.labelMedium
                                )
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
    val isDark = LocalIsDarkTheme.current
    var bitmaps by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
            errorMsg = "Failed to load PDF: ${e.localizedMessage}"
        } finally {
            isLoading = false
        }
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color.Black else Color.White)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                errorMsg != null -> Text(
                    errorMsg!!,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(16.dp)
                )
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

private suspend fun downloadAndRenderPdf(
    context: Context,
    urlString: String,
    fileName: String
): List<Bitmap> = withContext(Dispatchers.IO) {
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