package com.github.ljarka.toad.data.trip

import com.github.ljarka.toad.data.supabase.AuthRepository
import com.github.ljarka.toad.data.supabase.TripDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@Singleton
class TripRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository,
    private val dao: TripWaypointDao,
) {
    suspend fun saveTrip(tripId: String, startTimeMs: Long): Result<Unit> = runCatching {
        val userId = authRepository.currentUserOrNull()?.userId
            ?: error("Not authenticated")
        val waypoints = dao.getWaypoints(tripId)
        val distanceM = calculateDistance(waypoints)
        val durationMs = System.currentTimeMillis() - startTimeMs

        supabase.from("trips").insert(
            TripDto(
                id = tripId,
                userId = userId,
                route = buildLineString(waypoints),
                distanceM = distanceM,
                durationMs = durationMs,
            ),
        )

        dao.deleteByTripId(tripId)
    }

    private fun buildLineString(waypoints: List<TripWaypointEntity>): String? {
        if (waypoints.size < 2) return null
        val coords = waypoints.joinToString(",") { "${it.lon} ${it.lat}" }
        return "LINESTRING($coords)"
    }

    private fun calculateDistance(waypoints: List<TripWaypointEntity>): Double {
        var total = 0.0
        for (i in 1 until waypoints.size) {
            total += haversineM(
                waypoints[i - 1].lat, waypoints[i - 1].lon,
                waypoints[i].lat, waypoints[i].lon,
            )
        }
        return total
    }

    private fun haversineM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * asin(sqrt(a))
    }
}
