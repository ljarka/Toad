package com.github.ljarka.toad.data.trip

import com.github.ljarka.toad.data.supabase.AuthRepository
import com.github.ljarka.toad.data.supabase.TripDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Persists finished trips to Supabase (T-013). Waypoints stay local in Room. */
@Singleton
class TripRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository,
    private val tripWaypointDao: TripWaypointDao,
) {
    /**
     * Saves the recorded route of [tripId] to the `trips` table.
     * Requires `0004_trip_distance.sql` applied (adds `distance_m`).
     */
    suspend fun saveTrip(tripId: String, title: String? = null): Result<Unit> = runCatching {
        val userId = authRepository.currentUserOrNull()?.userId
            ?: error("Not authenticated")
        val waypoints = tripWaypointDao.getWaypoints(tripId)
        require(waypoints.size >= 2) { "Za mało punktów trasy (min. 2)" }

        supabase.from("trips").insert(
            TripDto(
                id = tripId,
                userId = userId,
                title = title?.takeIf { it.isNotBlank() },
                startedAt = Instant.ofEpochMilli(waypoints.first().ts).toString(),
                endedAt = Instant.ofEpochMilli(waypoints.last().ts).toString(),
                route = TripRouteUtils.toLineStringEwkt(waypoints),
                distanceM = TripRouteUtils.totalDistanceM(waypoints),
                isPublic = false,
            ),
        )
    }
}
