package com.github.ljarka.toad.ui.trip

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.ljarka.toad.data.supabase.MapPhotoDto
import com.github.ljarka.toad.data.trip.PlannedRoute
import com.github.ljarka.toad.data.trip.PlannedTripRepository
import com.github.ljarka.toad.data.trip.TripRecordingManager
import com.github.ljarka.toad.data.trip.TripRepository
import com.github.ljarka.toad.data.trip.TripSession
import com.github.ljarka.toad.data.trip.TripStatus
import com.github.ljarka.toad.data.trip.TripWaypointDao
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Active trip screen state (T-013): session from the service + live waypoints from Room. */
@HiltViewModel
class TripViewModel @Inject constructor(
    private val tripRecordingManager: TripRecordingManager,
    private val tripRepository: TripRepository,
    private val plannedTripRepository: PlannedTripRepository,
    tripWaypointDao: TripWaypointDao,
) : ViewModel() {

    val session: StateFlow<TripSession> = tripRecordingManager.session

    /** Plan the trip follows (T-017), shown as a dashed line while recording. */
    val selectedPlan: StateFlow<PlannedRoute?> = tripRecordingManager.selectedPlan

    private val _plans = MutableStateFlow<List<PlannedRoute>>(emptyList())

    /** The user's saved plans for the start-screen picker (T-017). */
    val plans: StateFlow<List<PlannedRoute>> = _plans.asStateFlow()

    private val _plansLoading = MutableStateFlow(false)
    val plansLoading: StateFlow<Boolean> = _plansLoading.asStateFlow()

    fun loadPlans() {
        viewModelScope.launch {
            _plansLoading.value = true
            plannedTripRepository.fetchMyPlans().onSuccess { list ->
                _plans.value = list
                // Drop a selection whose plan was deleted elsewhere.
                val selected = selectedPlan.value
                if (selected != null && list.none { it.id == selected.id }) tripRecordingManager.selectPlan(null)
            }
            _plansLoading.value = false
        }
    }

    fun selectPlan(plan: PlannedRoute?) = tripRecordingManager.selectPlan(plan)

    fun deletePlan(plan: PlannedRoute) {
        viewModelScope.launch {
            plannedTripRepository.deletePlan(plan.id).onSuccess {
                if (selectedPlan.value?.id == plan.id) tripRecordingManager.selectPlan(null)
                _plans.value = _plans.value.filterNot { it.id == plan.id }
            }
        }
    }

    private val _photos = MutableStateFlow<List<MapPhotoDto>>(emptyList())

    /** Photos attached to the active trip (T-015); polled while recording, refreshed on demand. */
    val photos: StateFlow<List<MapPhotoDto>> = _photos.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                val current = session.value
                if (current.tripId != null &&
                    (current.status == TripStatus.RECORDING || current.status == TripStatus.PAUSED)
                ) {
                    runCatching { _photos.value = tripRepository.getPhotosForTrip(current.tripId) }
                }
                delay(15_000L)
            }
        }
    }

    fun refreshPhotos() {
        val tripId = session.value.tripId ?: return
        viewModelScope.launch {
            runCatching { _photos.value = tripRepository.getPhotosForTrip(tripId) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val waypoints: StateFlow<List<TripWaypointEntity>> = session
        .map { it.tripId }
        .distinctUntilChanged()
        .flatMapLatest { tripId ->
            if (tripId == null) flowOf(emptyList()) else tripWaypointDao.observeWaypoints(tripId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun start(context: Context) = tripRecordingManager.start(context)

    fun pause(context: Context) = tripRecordingManager.pause(context)

    fun resume(context: Context) = tripRecordingManager.resume(context)

    fun stop(context: Context) = tripRecordingManager.stop(context)

    fun reset() = tripRecordingManager.reset()
}
