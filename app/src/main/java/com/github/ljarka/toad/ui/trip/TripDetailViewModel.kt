package com.github.ljarka.toad.ui.trip

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.ljarka.toad.data.supabase.MapPhotoDto
import com.github.ljarka.toad.data.trip.PlannedTripRepository
import com.github.ljarka.toad.data.trip.TripRepository
import com.github.ljarka.toad.data.trip.TripRouteUtils
import com.github.ljarka.toad.data.trip.TripWaypointDao
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TripDetailState(
    val waypoints: List<TripWaypointEntity> = emptyList(),
    val distanceM: Double = 0.0,
    val durationMillis: Long = 0L,
    val elevationGainM: Double = 0.0,
    val photos: List<MapPhotoDto> = emptyList(),
    /** Plan the trip followed (T-017), (lat, lon); empty without a plan. */
    val planPoints: List<Pair<Double, Double>> = emptyList(),
    /** "Zgodność z planem" percent; null without a plan. */
    val planCompliancePercent: Int? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val errorMessage: String? = null,
)

/** Finished-trip detail (T-013): static route, stats, save to Supabase. */
@HiltViewModel
class TripDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tripWaypointDao: TripWaypointDao,
    private val tripRepository: TripRepository,
    private val plannedTripRepository: PlannedTripRepository,
) : ViewModel() {

    val tripId: String = checkNotNull(savedStateHandle["tripId"])

    /** Optional `?planId=` (T-017): the plan selected when the trip was recorded. */
    private val planId: String? = savedStateHandle.get<String>("planId")?.takeIf { it.isNotBlank() }

    private val _state = MutableStateFlow(TripDetailState())
    val state: StateFlow<TripDetailState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val waypoints = tripWaypointDao.getWaypoints(tripId)
            val photos = runCatching { tripRepository.getPhotosForTrip(tripId) }.getOrDefault(emptyList())
            _state.update {
                it.copy(
                    waypoints = waypoints,
                    photos = photos,
                    distanceM = TripRouteUtils.totalDistanceM(waypoints),
                    durationMillis = if (waypoints.size >= 2) {
                        waypoints.last().ts - waypoints.first().ts
                    } else {
                        0L
                    },
                    elevationGainM = TripRouteUtils.elevationGainM(waypoints),
                )
            }
            val plan = planId?.let { plannedTripRepository.fetchPlan(it).getOrNull() } ?: return@launch
            _state.update {
                it.copy(
                    planPoints = plan.points,
                    planCompliancePercent = TripRouteUtils.planCompliancePercent(
                        waypoints.map { w -> w.lat to w.lon },
                        plan.points,
                    ),
                )
            }
        }
    }

    private val _selectedPhoto = MutableStateFlow<MapPhotoDto?>(null)
    val selectedPhoto: StateFlow<MapPhotoDto?> = _selectedPhoto.asStateFlow()

    fun selectPhoto(photo: MapPhotoDto) {
        _selectedPhoto.value = photo
    }

    fun clearPhoto() {
        _selectedPhoto.value = null
    }

    fun save() {
        if (_state.value.isSaving || _state.value.saved) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            tripRepository.saveTrip(tripId, plannedTripId = planId).fold(
                onSuccess = { _state.update { it.copy(isSaving = false, saved = true) } },
                onFailure = { e ->
                    _state.update {
                        it.copy(isSaving = false, errorMessage = e.message ?: "Błąd zapisu wycieczki")
                    }
                },
            )
        }
    }

    fun onErrorShown() {
        _state.update { it.copy(errorMessage = null) }
    }
}
