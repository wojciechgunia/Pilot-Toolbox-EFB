package pl.wojciechgunia.pilottoolbox.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import pl.wojciechgunia.pilottoolbox.data.ChecklistData
import pl.wojciechgunia.pilottoolbox.data.PilotDatabase
import com.google.gson.Gson
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class WidgetType(val title: String) {
    WEATHER("POGODA (METAR/TAF)"),
    AIRPORTS("INFORMACJE O LOTNISKU"),
    CHARTS("MAPY I PODEJŚCIA (CHARTS)"),
    CHECKLISTS("CHECKLISTY")
}

data class WidgetState(val type: WidgetType, val isVisible: Boolean = true, val order: Int)
data class RouteInfo(val depIcao: String = "", val desIcao: String = "", val selectedAircraft: String? = null)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PilotDatabase.getDatabase(application)
    private val airportDao = db.airportDao()
    private val checklistDao = db.checklistDao()

    private val _showRouteDialog = MutableStateFlow(true)
    val showRouteDialog = _showRouteDialog.asStateFlow()

    val lastRoute = RouteInfo("EPWA", "EPKK", "B738") // Przykładowa poprzednia trasa

    private val _activeRoute = MutableStateFlow<RouteInfo?>(null)
    val activeRoute = _activeRoute.asStateFlow()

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
        if (entity == null) null else Gson().fromJson(entity.checklistJson, ChecklistData::class.java)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)


    // --- STAN WIDGETÓW (jak poprzednio) ---

    private val _widgets = MutableStateFlow(
        listOf(
            WidgetState(WidgetType.WEATHER, true, 0),
            WidgetState(WidgetType.AIRPORTS, true, 1),
            WidgetState(WidgetType.CHARTS, true, 2),
            WidgetState(WidgetType.CHECKLISTS, true, 3)
        )
    )
    val widgets = _widgets.asStateFlow()
    private var _tempWidgets = emptyList<WidgetState>()

    private val _isEditMode = MutableStateFlow(false)
    val isEditMode = _isEditMode.asStateFlow()

    private val chartDao = db.chartDao()

    private val _selectedChartIcao = MutableStateFlow("EPPO")
    val selectedChartIcao = _selectedChartIcao.asStateFlow()

    private val _selectedChartType = MutableStateFlow("GND")
    val selectedChartType = _selectedChartType.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val chartsForSelectedAirport = _selectedChartIcao.flatMapLatest { icao ->
        if (icao.length == 4) chartDao.getChartsForAirport(icao.uppercase()) else flowOf(emptyList())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- AKCJE TRASY I CHECKLISTY ---

    fun startNewRoute(dep: String, des: String) {
        _activeRoute.value = RouteInfo(dep.uppercase(), des.uppercase())
        _showRouteDialog.value = false
    }

    fun continueLastRoute() {
        _activeRoute.value = lastRoute
        _showRouteDialog.value = false
    }

    fun continueWithoutRoute() {
        _activeRoute.value = null
        _showRouteDialog.value = false
    }

    fun setAircraft(aircraft: String) {
        _activeRoute.update { it?.copy(selectedAircraft = aircraft) }
    }

    fun toggleChecklistItem(phaseIndex: Int, itemIndex: Int, isChecked: Boolean) {
        val currentEntity = activeChecklistEntity.value ?: return
        val currentData = parsedChecklist.value ?: return

        // Zmiana stanu w modelu
        currentData.phases[phaseIndex].items[itemIndex].state = isChecked

        // Zapis zaktualizowanego JSON-a do bazy w tle (zapamiętuje się trwale)
        val updatedJson = Gson().toJson(currentData)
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
    fun saveWidgets() { toggleEditMode(false) }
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
}