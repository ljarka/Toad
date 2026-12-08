package com.github.ljarka.toad.data.trip

import com.github.ljarka.toad.data.supabase.AuthRepository
import com.github.ljarka.toad.data.supabase.MapPhotoDto
import com.github.ljarka.toad.data.supabase.TripDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Persists finished trips to Supabase (T-013). Waypoints stay local in Room. */
@Singleton
class TripRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository,
    private val tripWaypointDao: TripWaypointDao,
) {
    /**
     * Creates the `trips` row early (T-015) so photos uploaded mid-trip satisfy the
     * `mushroom_photos.trip_id` FK. No-op when the row already exists.
     */
    suspend fun ensureTrip(tripId: String): Result<Unit> = runCatching {
        val userId = authRepository.currentUserOrNull()?.userId
            ?: error("Not authenticated")
        val existing = supabase.from("trips").select {
            filter { eq("id", tripId) }
        }.decodeList<TripDto>()
        if (existing.isEmpty()) {
            val startedAt = tripWaypointDao.getWaypoints(tripId).firstOrNull()?.ts
                ?: System.currentTimeMillis()
            supabase.from("trips").insert(
                TripDto(
                    id = tripId,
                    userId = userId,
                    startedAt = Instant.ofEpochMilli(startedAt).toString(),
                    isPublic = false,
                ),
            )
        }
        Unit
    }

    /**
     * Saves the recorded route of [tripId] to the `trips` table (insert, or update when
     * [ensureTrip] already created the row for mid-trip photos).
     * Requires `0004_trip_distance.sql` applied (adds `distance_m`).
     */
    suspend fun saveTrip(tripId: String, title: String? = null): Result<Unit> = runCatching {
        val userId = authRepository.currentUserOrNull()?.userId
            ?: error("Not authenticated")
        val waypoints = tripWaypointDao.getWaypoints(tripId)
        require(waypoints.size >= 2) { "Za mało punktów trasy (min. 2)" }

        val route = TripRouteUtils.toLineStringEwkt(waypoints)
        val distanceM = TripRouteUtils.totalDistanceM(waypoints)
        val endedAt = Instant.ofEpochMilli(waypoints.last().ts).toString()
        val existing = supabase.from("trips").select {
            filter { eq("id", tripId) }
        }.decodeList<TripDto>()
        if (existing.isEmpty()) {
            supabase.from("trips").insert(
                TripDto(
                    id = tripId,
                    userId = userId,
                    title = title?.takeIf { it.isNotBlank() },
                    startedAt = Instant.ofEpochMilli(waypoints.first().ts).toString(),
                    endedAt = endedAt,
                    route = route,
                    distanceM = distanceM,
                    isPublic = false,
                ),
            )
        } else {
            supabase.from("trips").update(
                buildJsonObject {
                    put("route", route)
                    put("distance_m", distanceM)
                    put("ended_at", endedAt)
                    title?.takeIf { it.isNotBlank() }?.let { put("title", it) }
                },
            ) {
                filter { eq("id", tripId) }
            }
        }
        Unit
    }.recoverCatching { e ->
        // 42501 = missing table GRANTs for the API role (see 0005_api_grants.sql), not an RLS violation.
        if (e is PostgrestRestException && e.statusCode == 42501) {
            error("Brak uprawnień do zapisu wycieczki w bazie — zastosuj migrację 0005_api_grants.sql w Supabase SQL Editor")
        }
        throw e
    }

    /** Photos attached to a trip (T-015), ordered by taken_at; RLS applies (security invoker). */
    suspend fun getPhotosForTrip(tripId: String): List<MapPhotoDto> =
        supabase.postgrest.rpc(
            "photos_for_trip",
            buildJsonObject { put("trip", tripId) },
        ).decodeList()
}
