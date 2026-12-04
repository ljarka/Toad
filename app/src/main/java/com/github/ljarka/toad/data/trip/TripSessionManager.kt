package com.github.ljarka.toad.data.trip

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TripSessionManager @Inject constructor() {
    enum class TripState { IDLE, RECORDING, PAUSED, ENDED }

    private val _state = MutableStateFlow(TripState.IDLE)
    val state: StateFlow<TripState> = _state.asStateFlow()

    private val _currentTripId = MutableStateFlow<String?>(null)
    val currentTripId: StateFlow<String?> = _currentTripId.asStateFlow()

    private val _startTimeMs = MutableStateFlow(0L)
    val startTimeMs: StateFlow<Long> = _startTimeMs.asStateFlow()

    fun startTrip(tripId: String) {
        _currentTripId.value = tripId
        _startTimeMs.value = System.currentTimeMillis()
        _state.value = TripState.RECORDING
    }

    fun pause() { _state.value = TripState.PAUSED }
    fun resume() { _state.value = TripState.RECORDING }
    fun end() { _state.value = TripState.ENDED }

    fun reset() {
        _state.value = TripState.IDLE
        _currentTripId.value = null
        _startTimeMs.value = 0L
    }
}
