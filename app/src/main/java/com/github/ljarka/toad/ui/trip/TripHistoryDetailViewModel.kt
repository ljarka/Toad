package com.github.ljarka.toad.ui.trip

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.ljarka.toad.data.supabase.MapPhotoDto
import com.github.ljarka.toad.data.trip.PlannedTripRepository
import com.github.ljarka.toad.data.trip.TripRepository
import com.github.ljarka.toad.data.trip.TripRouteUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TripHistoryDetailState(
    val title: String? = null,
    val routePoints: List<Pair<Double, Double>> = emptyList(),
    val distanceM: Double? = null,
    val durationMillis: Long? = null,
    val isPublic: Boolean = false,
    val photos: List<MapPhotoDto> = emptyList(),
    /** Plan the trip followed (T-017); empty when none or deleted. */
    val planPoints: List<Pair<Double, Double>> = emptyList(),
    val planCompliancePercent: Int? = null,
    val isLoading: Boolean = false,
    val isUpdating: Boolean = false,
    val deleted: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val errorMessage: String? = null,
)

/** History trip detail (T-016): loads route from Supabase, share toggle, delete. */
@HiltViewModel
class TripHistoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tripRepository: TripRepository,
    private val plannedTripRepository: PlannedTripRepository,
) : ViewModel() {

    val tripId: String = checkNotNull(savedStateHandle["tripId"])

    private val _state = MutableStateFlow(TripHistoryDetailState())
    val state: StateFlow<TripHistoryDetailState> = _state.asStateFlow()

    private val _selectedPhoto = MutableStateFlow<MapPhotoDto?>(null)
    val selectedPhoto: StateFlow<MapPhotoDto?> = _selectedPhoto.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            var planId: String? = null
            tripRepository.fetchTrip(tripId).fold(
                onSuccess = { dto ->
                    planId = dto.plannedTripId
                    // PostgREST returns geography as hex EWKB; parseRoute handles both encodings.
                    val points = TripRouteUtils.parseRoute(dto.route)
                    val durationMs = if (dto.startedAt.isNotBlank() && dto.endedAt != null) {
                        try {
                            java.time.Instant.parse(dto.endedAt).toEpochMilli() -
                                java.time.Instant.parse(dto.startedAt).toEpochMilli()
                        } catch (_: Exception) { null }
                    } else null
                    _state.update {
                        it.copy(
                            isLoading = false,
                            title = dto.title,
                            routePoints = points,
                            distanceM = dto.distanceM,
                            durationMillis = durationMs,
                            isPublic = dto.isPublic,
                        )
                    }
                },
                onFailure = { e ->
                    _state.update { it.copy(isLoading = false, errorMessage = e.message ?: "Błąd ładowania") }
                },
            )
            runCatching { tripRepository.getPhotosForTrip(tripId) }.onSuccess { photos ->
                _state.update { it.copy(photos = photos) }
            }
            val plan = planId?.let { plannedTripRepository.fetchPlan(it).getOrNull() } ?: return@launch
            _state.update {
                it.copy(
                    planPoints = plan.points,
                    planCompliancePercent = TripRouteUtils.planCompliancePercent(it.routePoints, plan.points),
                )
            }
        }
    }

    fun setPublic(isPublic: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isUpdating = true) }
            tripRepository.setPublic(tripId, isPublic).fold(
                onSuccess = { _state.update { it.copy(isPublic = isPublic, isUpdating = false) } },
                onFailure = { e ->
                    _state.update { it.copy(isUpdating = false, errorMessage = e.message ?: "Błąd aktualizacji") }
                },
            )
        }
    }

    fun promptDelete() {
        _state.update { it.copy(showDeleteConfirm = true) }
    }

    fun cancelDelete() {
        _state.update { it.copy(showDeleteConfirm = false) }
    }

    fun confirmDelete() {
        viewModelScope.launch {
            _state.update { it.copy(showDeleteConfirm = false, isUpdating = true) }
            tripRepository.deleteTrip(tripId).fold(
                onSuccess = { _state.update { it.copy(deleted = true, isUpdating = false) } },
                onFailure = { e ->
                    _state.update { it.copy(isUpdating = false, errorMessage = e.message ?: "Błąd usuwania") }
                },
            )
        }
    }

    fun selectPhoto(photo: MapPhotoDto) { _selectedPhoto.value = photo }
    fun clearPhoto() { _selectedPhoto.value = null }

    fun onErrorShown() {
        _state.update { it.copy(errorMessage = null) }
    }
}
