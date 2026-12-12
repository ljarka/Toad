package com.github.ljarka.toad.ui.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.ljarka.toad.data.location.CurrentLocationProvider
import com.github.ljarka.toad.data.location.CurrentLocationResult
import com.github.ljarka.toad.data.trip.PlannedTripRepository
import com.github.ljarka.toad.data.trip.TripRecordingManager
import com.github.ljarka.toad.data.trip.TripRouteUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TripPlanState(
    /** Ordered (lat, lon) waypoints. */
    val points: List<Pair<Double, Double>> = emptyList(),
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val errorMessage: String? = null,
) {
    val lengthM: Double get() = TripRouteUtils.polylineLengthM(points)
    val canSave: Boolean get() = points.size >= 2 && !isSaving
}

/** Plan editor (T-017): tap to append, drag to move, undo/clear, save → selected plan. */
@HiltViewModel
class TripPlanViewModel @Inject constructor(
    private val plannedTripRepository: PlannedTripRepository,
    private val tripRecordingManager: TripRecordingManager,
    currentLocationProvider: CurrentLocationProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(TripPlanState())
    val state: StateFlow<TripPlanState> = _state.asStateFlow()

    private val _userPosition = MutableStateFlow<Pair<Double, Double>?>(null)

    /** Fresh user position (lat, lon) for the initial camera; null until known or without permission. */
    val userPosition: StateFlow<Pair<Double, Double>?> = _userPosition.asStateFlow()

    init {
        viewModelScope.launch {
            (currentLocationProvider.currentLocation() as? CurrentLocationResult.Fix)?.let {
                _userPosition.value = it.lat to it.lon
            }
        }
    }

    fun addPoint(lat: Double, lon: Double) {
        _state.update { it.copy(points = it.points + (lat to lon)) }
    }

    fun movePoint(index: Int, lat: Double, lon: Double) {
        _state.update { s ->
            if (index !in s.points.indices) s
            else s.copy(points = s.points.toMutableList().also { it[index] = lat to lon })
        }
    }

    fun undo() {
        _state.update { it.copy(points = it.points.dropLast(1)) }
    }

    fun clear() {
        _state.update { it.copy(points = emptyList()) }
    }

    fun save(title: String?) {
        val current = _state.value
        if (!current.canSave) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            plannedTripRepository.createPlan(title, current.points).fold(
                onSuccess = { plan ->
                    tripRecordingManager.selectPlan(plan)
                    _state.update { it.copy(isSaving = false, saved = true) }
                },
                onFailure = { e ->
                    _state.update { it.copy(isSaving = false, errorMessage = e.message ?: "Błąd zapisu planu") }
                },
            )
        }
    }

    fun onErrorShown() {
        _state.update { it.copy(errorMessage = null) }
    }
}
