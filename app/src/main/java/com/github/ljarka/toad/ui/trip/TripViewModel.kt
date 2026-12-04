package com.github.ljarka.toad.ui.trip

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.ljarka.toad.data.trip.TripRecordingManager
import com.github.ljarka.toad.data.trip.TripSession
import com.github.ljarka.toad.data.trip.TripWaypointDao
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Active trip screen state (T-013): session from the service + live waypoints from Room. */
@HiltViewModel
class TripViewModel @Inject constructor(
    private val tripRecordingManager: TripRecordingManager,
    tripWaypointDao: TripWaypointDao,
) : ViewModel() {

    val session: StateFlow<TripSession> = tripRecordingManager.session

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
