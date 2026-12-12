package com.github.ljarka.toad.data.trip

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.github.ljarka.toad.service.TripRecordingService
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class TripStatus { IDLE, RECORDING, PAUSED, ENDED }

/** Snapshot of the trip session shared between the recording service and the UI. */
data class TripSession(
    val status: TripStatus = TripStatus.IDLE,
    val tripId: String? = null,
    /** Epoch ms when recording started. */
    val startedAt: Long = 0L,
    /** Accumulated time spent paused (epoch ms). */
    val pausedMillis: Long = 0L,
    /** Epoch ms when the current pause began (0 when not paused). */
    val pauseStartedAt: Long = 0L,
    /** Epoch ms when the trip was stopped (0 while not ended). */
    val endedAt: Long = 0L,
    /** Running distance in meters, updated by the service on each fix. */
    val distanceM: Double = 0.0,
) {
    /** Elapsed recording time in ms, excluding pauses. */
    fun elapsedMillis(now: Long): Long = when (status) {
        TripStatus.RECORDING -> now - startedAt - pausedMillis
        TripStatus.PAUSED -> pauseStartedAt - startedAt - pausedMillis
        TripStatus.ENDED -> endedAt - startedAt - pausedMillis
        TripStatus.IDLE -> 0L
    }.coerceAtLeast(0L)
}

/**
 * Single source of truth for the trip session (T-013). The UI sends commands here;
 * [TripRecordingService] performs the transitions and updates [session].
 */
@Singleton
class TripRecordingManager @Inject constructor() {
    private val _session = MutableStateFlow(TripSession())
    val session: StateFlow<TripSession> = _session.asStateFlow()

    private val _selectedPlan = MutableStateFlow<PlannedRoute?>(null)

    /** Plan the next/current trip follows (T-017); shown as a dashed overlay, saved as `planned_trip_id`. */
    val selectedPlan: StateFlow<PlannedRoute?> = _selectedPlan.asStateFlow()

    fun selectPlan(plan: PlannedRoute?) {
        _selectedPlan.value = plan
    }

    fun start(context: Context) {
        if (_session.value.status == TripStatus.RECORDING || _session.value.status == TripStatus.PAUSED) return
        val tripId = UUID.randomUUID().toString()
        sendCommand(context, TripRecordingService.ACTION_START, tripId)
    }

    fun pause(context: Context) = sendCommand(context, TripRecordingService.ACTION_PAUSE)

    fun resume(context: Context) = sendCommand(context, TripRecordingService.ACTION_RESUME)

    fun stop(context: Context) = sendCommand(context, TripRecordingService.ACTION_STOP)

    /** Called after the ENDED trip (and its plan id) has been handed over to the detail screen. */
    fun reset() {
        _session.value = TripSession()
        _selectedPlan.value = null
    }

    internal fun update(transform: (TripSession) -> TripSession) {
        _session.update(transform)
    }

    private fun sendCommand(context: Context, action: String, tripId: String? = null) {
        val intent = Intent(context, TripRecordingService::class.java).apply {
            this.action = action
            tripId?.let { putExtra(TripRecordingService.EXTRA_TRIP_ID, it) }
        }
        ContextCompat.startForegroundService(context, intent)
    }
}
