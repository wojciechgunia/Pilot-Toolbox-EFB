package pl.wojciechgunia.pilottoolbox.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import pl.wojciechgunia.pilottoolbox.data.ChecklistData
import pl.wojciechgunia.pilottoolbox.data.PilotDatabase
import com.google.gson.Gson
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import pl.wojciechgunia.pilottoolbox.data.CachedAirportWeather
import pl.wojciechgunia.pilottoolbox.data.ChecklistPhase
import pl.wojciechgunia.pilottoolbox.data.ContentPackManager
import pl.wojciechgunia.pilottoolbox.data.WeatherRepository

enum class AirportTabMode { DEP, DES, OTHER }
enum class WidgetType(val title: String) {
    WEATHER("WEATHER"),
    AIRPORTS("AIRPORTS INFO"),
    CHARTS("CHARTS"),
    CHECKLISTS("CHECKLISTS")
}

enum class AppThemeMode {
    SYSTEM, LIGHT, DARK
}

data class WidgetState(val type: WidgetType, val isVisible: Boolean = true, val order: Int)
data class RouteInfo(val depIcao: String = "", val desIcao: String = "", val selectedAircraft: String? = null)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val routePrefs = application.getSharedPreferences("pilot_toolbox_route_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    var lastRoute: RouteInfo = loadSavedLastRoute()
        private set

    private val weatherRepository = WeatherRepository(application)
    val weatherCacheMap: StateFlow<Map<String, CachedAirportWeather>> = weatherRepository.weatherMap

    private val _recentOtherIcaos = MutableStateFlow<List<String>>(emptyList())
    val recentOtherIcaos = _recentOtherIcaos.asStateFlow()
    private val db = PilotDatabase.getDatabase(application)
    private val airportDao = db.airportDao()
    private val checklistDao = db.checklistDao()

    private val _showRouteDialog = MutableStateFlow(true)
    val showRouteDialog = _showRouteDialog.asStateFlow()

    private val _activeRoute = MutableStateFlow<RouteInfo?>(null)
    val activeRoute = _activeRoute.asStateFlow()

    private val _selectedNavRoute = MutableStateFlow("Home")
    val selectedNavRoute: StateFlow<String> = _selectedNavRoute.asStateFlow()

    private val _isChartViewerOpen = MutableStateFlow(false)
    val isChartViewerOpen: StateFlow<Boolean> = _isChartViewerOpen.asStateFlow()

    private val _closeChartTrigger = MutableStateFlow(0)
    val closeChartTrigger: StateFlow<Int> = _closeChartTrigger.asStateFlow()

    val contentPackManager: ContentPackManager by lazy {
        ContentPackManager(
            context = getApplication<Application>().applicationContext,
            db = db
        )
    }

    // --- STRUMIENIE Z BAZY DANYCH ---

    @OptIn(ExperimentalCoroutinesApi::class)
    val depAirport = _activeRoute.flatMapLatest { route ->
        if (route?.depIcao.isNullOrEmpty()) flowOf(null) else airportDao.getAirportFlow(route!!.depIcao)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val desAirport = _activeRoute.flatMapLatest { route ->
        if (route?.desIcao.isNullOrEmpty()) flowOf(null) else airportDao.getAirportFlow(route!!.desIcao)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allChecklists = checklistDao.getAllChecklists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val activeChecklistEntity = _activeRoute.flatMapLatest { route ->
        if (route?.selectedAircraft.isNullOrEmpty()) flowOf(null) else checklistDao.getChecklistByCode(route!!.selectedAircraft)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Automatyczne parsowanie JSONa do obiektów dla UI
    val parsedChecklist = activeChecklistEntity.map { entity ->
        val json = entity?.checklistJson?.trim().orEmpty()
        if (json.isEmpty()) return@map null
        try {
            if (json.startsWith("[")) {
                val phasesType = object : com.google.gson.reflect.TypeToken<List<ChecklistPhase>>() {}.type
                val phases: List<ChecklistPhase> = gson.fromJson(json, phasesType)
                ChecklistData(phases = phases)
            } else {
                gson.fromJson(json, ChecklistData::class.java)
            }
        } catch (e: Exception) {
            android.util.Log.e("HomeViewModel", "Invalid checklistJson for ${entity?.aircraftCode}: $json", e)
            null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)


    // --- STAN WIDGETÓW (jak poprzednio) ---

    private val _widgets = MutableStateFlow(loadSavedWidgets())
    val widgets = _widgets.asStateFlow()
    private var _tempWidgets = emptyList<WidgetState>()

    private val _isEditMode = MutableStateFlow(false)
    val isEditMode = _isEditMode.asStateFlow()

    private val chartDao = db.chartDao()

    private val _selectedChartIcao = MutableStateFlow("EPPO")
    val selectedChartIcao = _selectedChartIcao.asStateFlow()

    private val _selectedAirportTabMode = MutableStateFlow(AirportTabMode.DEP)
    val selectedAirportTabMode = _selectedAirportTabMode.asStateFlow()

    private val _selectedIcao = MutableStateFlow("EPPO")
    val selectedIcao = _selectedIcao.asStateFlow()

    private val _selectedChartType = MutableStateFlow("GND")
    val selectedChartType = _selectedChartType.asStateFlow()

    private val _otherIcao = MutableStateFlow("")
    val otherIcao = _otherIcao.asStateFlow()

    private val _airportSearchQuery = MutableStateFlow("")
    val airportSearchQuery = _airportSearchQuery.asStateFlow()

    private val _themeMode = MutableStateFlow(loadSavedThemeMode())
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val searchResults = _airportSearchQuery.flatMapLatest { q ->
        val clean = q.trim()
        if (clean.isEmpty()) airportDao.getAllAirports() else airportDao.searchAirports(clean)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Strumień lotniska dla aktualnie wybranego kodu ICAO w zakładkach (Airports / Charts / Weather)
    private val effectiveTargetIcao: StateFlow<String> = combine(
        _selectedAirportTabMode,
        _activeRoute,
        _otherIcao
    ) { mode, route, other ->
        when (mode) {
            AirportTabMode.DEP -> route?.depIcao.orEmpty().trim().uppercase()
            AirportTabMode.DES -> route?.desIcao.orEmpty().trim().uppercase()
            AirportTabMode.OTHER -> other.trim().uppercase()
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val currentAirportWeather: StateFlow<CachedAirportWeather?> = combine(
        effectiveTargetIcao,
        weatherCacheMap
    ) { icao, map ->
        if (icao.length == 4) map[icao.uppercase()] else null
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    @OptIn(ExperimentalCoroutinesApi::class)
    val currentAirportDetails = effectiveTargetIcao.flatMapLatest { icao ->
        if (icao.length == 4) airportDao.getAirportFlow(icao.uppercase()) else flowOf(null)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val chartsForSelectedAirport = effectiveTargetIcao.flatMapLatest { icao ->
        if (icao.length == 4) chartDao.getChartsForAirport(icao.uppercase()) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun loadSavedThemeMode(): AppThemeMode {
        val raw = routePrefs.getString("theme_mode", AppThemeMode.SYSTEM.name) ?: AppThemeMode.SYSTEM.name
        return try {
            AppThemeMode.valueOf(raw)
        } catch (_: Exception) {
            AppThemeMode.SYSTEM
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        routePrefs.edit().putString("theme_mode", mode.name).apply()
    }

    private fun defaultWidgets(): List<WidgetState> = listOf(
        WidgetState(WidgetType.WEATHER, true, 0),
        WidgetState(WidgetType.AIRPORTS, true, 1),
        WidgetState(WidgetType.CHARTS, true, 2),
        WidgetState(WidgetType.CHECKLISTS, true, 3)
    )

    private fun loadSavedWidgets(): List<WidgetState> {
        val rawJson = routePrefs.getString("widgets_json", null)
        if (!rawJson.isNullOrBlank()) {
            return try {
                val type = object : com.google.gson.reflect.TypeToken<List<WidgetState>>() {}.type
                val loaded: List<WidgetState> = gson.fromJson(rawJson, type) ?: emptyList()
                val validTypes = WidgetType.entries.toSet()
                val filtered = loaded.filter { it.type in validTypes }.distinctBy { it.type }
                val missing = WidgetType.entries.filterNot { t -> filtered.any { it.type == t } }
                    .mapIndexed { idx, t -> WidgetState(t, true, filtered.size + idx) }
                (filtered + missing).mapIndexed { idx, w -> w.copy(order = idx) }
            } catch (_: Exception) {
                defaultWidgets()
            }
        }
        return defaultWidgets()
    }

    private fun saveWidgetsToPrefs(list: List<WidgetState>) {
        val normalized = list.mapIndexed { idx, w -> w.copy(order = idx) }
        _widgets.value = normalized
        routePrefs.edit().putString("widgets_json", gson.toJson(normalized)).apply()
    }
    fun requestWeatherForAirport(icao: String, forceRefresh: Boolean = false) {
        val clean = icao.trim().uppercase()
        if (clean.length != 4) return
        viewModelScope.launch {
            weatherRepository.refreshWeatherIfNeeded(clean, forceRefresh = forceRefresh)
        }
    }

    fun selectNavRoute(route: String) {
        _selectedNavRoute.value = route
        if (route != "Charts") {
            _isChartViewerOpen.value = false
        }
    }

    fun setChartViewerOpen(isOpen: Boolean) {
        _isChartViewerOpen.value = isOpen
    }

    fun triggerCloseChartViewer() {
        _closeChartTrigger.value += 1
    }
    private fun loadSavedLastRoute(): RouteInfo {
        val rawJson = routePrefs.getString("last_route_json", null)
        if (!rawJson.isNullOrBlank()) {
            return try {
                gson.fromJson(rawJson, RouteInfo::class.java) ?: RouteInfo("EPWA", "EPKK", "B738")
            } catch (_: Exception) {
                RouteInfo("EPWA", "EPKK", "B738")
            }
        }
        return RouteInfo("EPWA", "EPKK", "B738")
    }

    private fun saveLastRoute(route: RouteInfo) {
        lastRoute = route
        routePrefs.edit().putString("last_route_json", gson.toJson(route)).apply()
    }

    fun selectAirportTab(mode: AirportTabMode) {
        _selectedAirportTabMode.value = mode
        val route = _activeRoute.value
        when (mode) {
            AirportTabMode.DEP -> route?.depIcao?.takeIf { it.length == 4 }?.let { _selectedIcao.value = it }
            AirportTabMode.DES -> route?.desIcao?.takeIf { it.length == 4 }?.let { _selectedIcao.value = it }
            AirportTabMode.OTHER -> _otherIcao.value.takeIf { it.length == 4 }?.let { _selectedIcao.value = it }
        }
    }

    fun onAirportSearchQueryChange(query: String) {
        _airportSearchQuery.value = query
    }

    fun updateRouteAirports(newDep: String, newDes: String) {
        val depClean = newDep.trim().uppercase()
        val desClean = newDes.trim().uppercase()

        val current = _activeRoute.value
        val finalDep = if (depClean.length == 4) depClean else current?.depIcao.orEmpty()
        val finalDes = if (desClean.length == 4) desClean else current?.desIcao.orEmpty()

        val updatedRoute = RouteInfo(
            depIcao = finalDep,
            desIcao = finalDes,
            selectedAircraft = current?.selectedAircraft
        )
        _activeRoute.value = updatedRoute
        saveLastRoute(updatedRoute)

        if (finalDep.length == 4) {
            requestWeatherForAirport(finalDep, forceRefresh = false)
        }
        if (finalDes.length == 4) {
            requestWeatherForAirport(finalDes, forceRefresh = false)
        }

        weatherRepository.pruneCache(
            depIcao = finalDep.takeIf { it.length == 4 },
            desIcao = finalDes.takeIf { it.length == 4 },
            recentOtherIcaos = _recentOtherIcaos.value
        )

        if (_selectedAirportTabMode.value == AirportTabMode.DEP && finalDep.length == 4) {
            _selectedIcao.value = finalDep
        } else if (_selectedAirportTabMode.value == AirportTabMode.DES && finalDes.length == 4) {
            _selectedIcao.value = finalDes
        }
    }

    fun selectOtherAirportFromSearch(icao: String) {
        val clean = icao.trim().uppercase()
        if (clean.length == 4) {
            _otherIcao.value = clean
            _selectedIcao.value = clean
            _selectedAirportTabMode.value = AirportTabMode.OTHER
            _airportSearchQuery.value = ""

            val updatedRecent = (listOf(clean) + _recentOtherIcaos.value.filterNot { it == clean }).take(5)
            _recentOtherIcaos.value = updatedRecent
            weatherRepository.pruneCache(
                depIcao = _activeRoute.value?.depIcao,
                desIcao = _activeRoute.value?.desIcao,
                recentOtherIcaos = updatedRecent
            )
            requestWeatherForAirport(clean)
        }
    }

    fun updateCustomIcao(icao: String) {
        val clean = icao.trim().take(4).uppercase()
        if (clean.length == 4) {
            _selectedIcao.value = clean
        }
    }

    fun openChartsWithContext(mode: AirportTabMode, icao: String, chartType: String? = null) {
        _selectedAirportTabMode.value = mode
        if (icao.length == 4) _selectedIcao.value = icao.uppercase()
        if (chartType != null) _selectedChartType.value = chartType
    }

    fun openWeatherWithContext(mode: AirportTabMode, icao: String) {
        _selectedAirportTabMode.value = mode
        if (icao.length == 4) _selectedIcao.value = icao.uppercase()
    }

    // Reset pojedynczej fazy checklisty (lub całej, jeśli phaseIndex == null)
    fun resetChecklistPhase(phaseIndex: Int) {
        val currentEntity = activeChecklistEntity.value ?: return
        val currentData = parsedChecklist.value ?: return
        if (phaseIndex !in currentData.phases.indices) return

        val updatedPhases = currentData.phases.mapIndexed { pIdx, phase ->
            if (pIdx != phaseIndex) {
                phase
            } else {
                phase.copy(items = phase.items.map { it.copy(state = false) })
            }
        }

        val updatedData = currentData.copy(phases = updatedPhases)
        val updatedJson = Gson().toJson(updatedData)
        val updatedEntity = currentEntity.copy(checklistJson = updatedJson)

        viewModelScope.launch {
            checklistDao.insertAll(listOf(updatedEntity))
        }
    }

    fun resetAllChecklists() {
        viewModelScope.launch {
            val currentEntities = checklistDao.getAllChecklistsOnce()
            val resetEntities = currentEntities.map { entity ->
                val rawJson = entity.checklistJson.trim()
                if (rawJson.isEmpty()) return@map entity
                try {
                    val data = gson.fromJson(rawJson, ChecklistData::class.java)
                    val clearedData = data.copy(
                        phases = data.phases.map { phase ->
                            phase.copy(items = phase.items.map { item -> item.copy(state = false) })
                        }
                    )
                    entity.copy(checklistJson = gson.toJson(clearedData))
                } catch (_: Exception) {
                    entity
                }
            }
            if (resetEntities.isNotEmpty()) {
                checklistDao.insertAll(resetEntities)
            }
        }
    }
    // --- AKCJE TRASY I CHECKLISTY ---

    fun startNewRoute(dep: String, des: String) {
        val depClean = dep.trim().uppercase()
        val desClean = des.trim().uppercase()
        val newRoute = RouteInfo(depClean, desClean, _activeRoute.value?.selectedAircraft)
        _activeRoute.value = newRoute
        saveLastRoute(newRoute)
        resetAllChecklists()
        _selectedAirportTabMode.value = if (depClean.length == 4) AirportTabMode.DEP else AirportTabMode.OTHER
        if (depClean.length == 4) _selectedIcao.value = depClean
        _showRouteDialog.value = false
    }

    fun continueLastRoute() {
        val saved = loadSavedLastRoute()
        lastRoute = saved
        _activeRoute.value = saved
        _selectedAirportTabMode.value = AirportTabMode.DEP
        if (saved.depIcao.length == 4) _selectedIcao.value = saved.depIcao
        _showRouteDialog.value = false
    }

    fun continueWithoutRoute() {
        _activeRoute.value = null
        _showRouteDialog.value = false
    }

    fun setAircraft(aircraft: String) {
        _activeRoute.update { current ->
            val updated = current?.copy(selectedAircraft = aircraft)
            if (updated != null) saveLastRoute(updated)
            updated
        }
    }

    fun toggleChecklistItem(phaseIndex: Int, itemIndex: Int, isChecked: Boolean) {
        val currentEntity = activeChecklistEntity.value ?: return
        val currentData = parsedChecklist.value ?: return

        val updatedPhases = currentData.phases.mapIndexed { pIdx, phase ->
            if (pIdx != phaseIndex) {
                phase
            } else {
                val updatedItems = phase.items.mapIndexed { iIdx, item ->
                    if (iIdx == itemIndex) item.copy(state = isChecked) else item
                }
                phase.copy(items = updatedItems)
            }
        }

        val updatedData = currentData.copy(phases = updatedPhases)
        val updatedJson = Gson().toJson(updatedData)
        val updatedEntity = currentEntity.copy(checklistJson = updatedJson)

        viewModelScope.launch {
            checklistDao.insertAll(listOf(updatedEntity))
        }
    }

    // --- AKCJE EDYCJI WIDGETÓW ---
    fun toggleEditMode(enter: Boolean) {
        if (enter) _tempWidgets = _widgets.value
        _isEditMode.value = enter
    }
    fun saveWidgets() {
        saveWidgetsToPrefs(_widgets.value)
        _isEditMode.value = false
    }
    fun cancelWidgetsEdit() {
        _widgets.value = _tempWidgets
        toggleEditMode(false)
    }
    fun moveWidgetUp(index: Int) {
        if (index > 0) {
            val list = _widgets.value.toMutableList()
            val temp = list[index]; list[index] = list[index - 1]; list[index - 1] = temp
            _widgets.value = list
        }
    }
    fun moveWidgetDown(index: Int) {
        if (index < _widgets.value.size - 1) {
            val list = _widgets.value.toMutableList()
            val temp = list[index]; list[index] = list[index + 1]; list[index + 1] = temp
            _widgets.value = list
        }
    }
    fun toggleWidgetVisibility(index: Int, isVisible: Boolean) {
        val list = _widgets.value.toMutableList()
        list[index] = list[index].copy(isVisible = isVisible)
        _widgets.value = list
    }

    fun selectChartIcao(icao: String) {
        _selectedChartIcao.value = icao.uppercase()
    }

    fun selectChartType(type: String) {
        _selectedChartType.value = type
    }

    fun openChartsFor(icao: String, type: String) {
        _selectedChartIcao.value = icao.uppercase()
        _selectedChartType.value = type
    }

    init {
        viewModelScope.launch {
            while (true) {
                val targets = buildSet {
                    _activeRoute.value?.depIcao?.takeIf { it.length == 4 }?.let { add(it.uppercase()) }
                    _activeRoute.value?.desIcao?.takeIf { it.length == 4 }?.let { add(it.uppercase()) }
                    effectiveTargetIcao.value.takeIf { it.length == 4 }?.let { add(it.uppercase()) }
                }
                targets.forEach { icao ->
                    weatherRepository.refreshWeatherIfNeeded(icao, forceRefresh = false)
                }
                kotlinx.coroutines.delay(60_000L)
            }
        }
    }
}