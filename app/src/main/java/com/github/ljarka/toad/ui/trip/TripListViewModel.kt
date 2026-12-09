package com.github.ljarka.toad.ui.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.github.ljarka.toad.data.supabase.TripSummaryDto
import com.github.ljarka.toad.data.trip.TripRepository
import com.github.ljarka.toad.data.trip.TripRouteUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class TripListState(
    val trips: List<TripSummaryDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

/** Trip history list (T-016): loads the user's saved trips from Supabase. */
@HiltViewModel
class TripListViewModel @Inject constructor(
    private val tripRepository: TripRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TripListState())
    val state: StateFlow<TripListState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            tripRepository.fetchMyTrips().fold(
                onSuccess = { trips -> _state.update { it.copy(trips = trips, isLoading = false) } },
                onFailure = { e ->
                    _state.update { it.copy(isLoading = false, errorMessage = e.message ?: "Błąd ładowania") }
                },
            )
        }
    }

    fun onErrorShown() {
        _state.update { it.copy(errorMessage = null) }
    }
}

internal fun TripSummaryDto.formattedDate(): String = try {
    val instant = Instant.parse(startedAt)
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale("pl"))
    formatter.format(instant.atZone(ZoneId.systemDefault()))
} catch (_: Exception) {
    startedAt.take(10)
}

internal fun TripSummaryDto.durationFormatted(): String {
    val end = endedAt ?: return "—"
    return try {
        val startMs = Instant.parse(startedAt).toEpochMilli()
        val endMs = Instant.parse(end).toEpochMilli()
        TripRouteUtils.formatDuration(endMs - startMs)
    } catch (_: Exception) {
        "—"
    }
}

internal fun TripSummaryDto.distanceFormatted(): String =
    distanceM?.let { TripRouteUtils.formatDistance(it) } ?: "—"
