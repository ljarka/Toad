package com.github.ljarka.toad.ui.trip

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.ljarka.toad.data.trip.TripRepository
import com.github.ljarka.toad.data.trip.TripSessionManager
import com.github.ljarka.toad.data.trip.TripWaypointDao
import com.github.ljarka.toad.data.trip.TripWaypointEntity
import com.github.ljarka.toad.service.TripRecordingService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class TripViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val session: TripSessionManager,
    private val dao: TripWaypointDao,
    private val repository: TripRepository,
) : ViewModel() {

    val tripState: StateFlow<TripSessionManager.TripState> = session.state

    @OptIn(ExperimentalCoroutinesApi::class)
    val waypoints: StateFlow<List<TripWaypointEntity>> = session.currentTripId
        .flatMapLatest { tripId ->
            if (tripId != null) dao.getWaypointsFlow(tripId) else flowOf(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun startRecording() {
        val tripId = UUID.randomUUID().toString()
        context.startForegroundService(
            Intent(context, TripRecordingService::class.java).apply {
                action = TripRecordingService.ACTION_START
                putExtra(TripRecordingService.EXTRA_TRIP_ID, tripId)
            },
        )
    }

    fun pause() {
        context.startService(
            Intent(context, TripRecordingService::class.java).apply {
                action = TripRecordingService.ACTION_PAUSE
            },
        )
    }

    fun resume() {
        context.startService(
            Intent(context, TripRecordingService::class.java).apply {
                action = TripRecordingService.ACTION_RESUME
            },
        )
    }

    fun stopRecording() {
        val tripId = session.currentTripId.value
        val startMs = session.startTimeMs.value
        context.startService(
            Intent(context, TripRecordingService::class.java).apply {
                action = TripRecordingService.ACTION_STOP
            },
        )
        if (tripId != null) {
            viewModelScope.launch {
                repository.saveTrip(tripId, startMs)
                session.reset()
            }
        }
    }
}
