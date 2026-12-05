package com.github.ljarka.toad.ui.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.ljarka.toad.data.car.CarLocation
import com.github.ljarka.toad.data.car.CarLocationRepository
import com.github.ljarka.toad.data.location.CurrentLocationProvider
import com.github.ljarka.toad.data.location.CurrentLocationResult
import com.github.ljarka.toad.data.probability.ProbabilityRepository
import com.github.ljarka.toad.data.supabase.MapPhotoDto
import com.github.ljarka.toad.data.supabase.MapRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SelectedPin(
    val id: String,
    val speciesName: String,
    val username: String,
    val takenAt: String?,
    val caption: String?,
)

/** Car pin as seen by the UI: [Loading] until DataStore answers, so "no pin" is never assumed early. */
sealed interface CarPinState {
    data object Loading : CarPinState
    data class Ready(val location: CarLocation?) : CarPinState
}

/** One-shot car feedback for the snackbar; consumed via [MapViewModel.consumeCarMessage]. */
enum class CarMessage { NO_PERMISSION, NO_FIX }

data class HeatmapPoint(val lat: Double, val lon: Double, val weight: Float)

data class MapUiState(
    val photos: List<MapPhotoDto> = emptyList(),
    val selectedPin: SelectedPin? = null,
    val isLoading: Boolean = false,
    val showHeatmap: Boolean = false,
    val heatmapPoints: List<HeatmapPoint> = emptyList(),
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val mapRepository: MapRepository,
    private val probabilityRepository: ProbabilityRepository,
    private val carLocationRepository: CarLocationRepository,
    private val currentLocationProvider: CurrentLocationProvider,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapUiState())
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

    /** Car pin (T-014), persisted in DataStore across restarts. */
    val carPin: StateFlow<CarPinState> = carLocationRepository.carLocation
        .map<CarLocation?, CarPinState> { CarPinState.Ready(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CarPinState.Loading,
        )

    private val _carLocating = MutableStateFlow(false)
    /** True while the FAB shortcut waits for a fresh GPS fix. */
    val carLocating: StateFlow<Boolean> = _carLocating.asStateFlow()

    private val _carMessage = MutableStateFlow<CarMessage?>(null)
    val carMessage: StateFlow<CarMessage?> = _carMessage.asStateFlow()

    fun hasLocationPermission(): Boolean = currentLocationProvider.hasPermission()

    fun saveCar(lat: Double, lon: Double) {
        viewModelScope.launch { carLocationRepository.save(lat, lon) }
    }

    fun deleteCar() {
        viewModelScope.launch { carLocationRepository.clear() }
    }

    /** FAB shortcut: save a *fresh* current position (never a stale cached fix). */
    fun saveCarAtCurrentLocation() {
        if (_carLocating.value) return
        _carLocating.value = true
        viewModelScope.launch {
            try {
                when (val result = currentLocationProvider.currentLocation()) {
                    is CurrentLocationResult.Fix -> carLocationRepository.save(result.lat, result.lon)
                    CurrentLocationResult.NoPermission -> _carMessage.value = CarMessage.NO_PERMISSION
                    CurrentLocationResult.NoFix -> _carMessage.value = CarMessage.NO_FIX
                }
            } finally {
                _carLocating.value = false
            }
        }
    }

    fun reportLocationPermissionDenied() {
        _carMessage.value = CarMessage.NO_PERMISSION
    }

    fun consumeCarMessage() {
        _carMessage.value = null
    }

    private var loadJob: Job? = null
    private var heatmapJob: Job? = null
    private var lastViewport: Viewport? = null

    private data class Viewport(
        val swLon: Double, val swLat: Double,
        val neLon: Double, val neLat: Double,
    )

    fun onViewportChanged(swLon: Double, swLat: Double, neLon: Double, neLat: Double) {
        val vp = Viewport(swLon, swLat, neLon, neLat)
        if (vp == lastViewport) return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            delay(500)
            lastViewport = vp
            _uiState.update { it.copy(isLoading = true) }
            runCatching {
                mapRepository.fetchPhotosInBbox(swLon, swLat, neLon, neLat)
            }.onSuccess { photos ->
                _uiState.update { it.copy(photos = photos, isLoading = false) }
            }.onFailure {
                _uiState.update { it.copy(isLoading = false) }
            }
            if (_uiState.value.showHeatmap) loadHeatmap(vp)
        }
    }

    fun toggleHeatmap() {
        val newState = !_uiState.value.showHeatmap
        _uiState.update { it.copy(showHeatmap = newState) }
        if (newState) {
            lastViewport?.let { loadHeatmap(it) }
        } else {
            heatmapJob?.cancel()
            _uiState.update { it.copy(heatmapPoints = emptyList()) }
        }
    }

    private fun loadHeatmap(vp: Viewport) {
        heatmapJob?.cancel()
        heatmapJob = viewModelScope.launch {
            val grid = generate3x3Grid(vp)
            val points = grid.mapNotNull { (lat, lon) ->
                runCatching { probabilityRepository.getProbability(lat, lon) }
                    .getOrNull()
                    ?.let { HeatmapPoint(lat, lon, it.score / 100f) }
            }
            _uiState.update { it.copy(heatmapPoints = points) }
        }
    }

    private fun generate3x3Grid(vp: Viewport): List<Pair<Double, Double>> =
        listOf(0.25, 0.5, 0.75).flatMap { latFrac ->
            listOf(0.25, 0.5, 0.75).map { lonFrac ->
                Pair(
                    vp.swLat + (vp.neLat - vp.swLat) * latFrac,
                    vp.swLon + (vp.neLon - vp.swLon) * lonFrac,
                )
            }
        }

    fun selectPin(pin: SelectedPin) {
        _uiState.update { it.copy(selectedPin = pin) }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPin = null) }
    }
}
