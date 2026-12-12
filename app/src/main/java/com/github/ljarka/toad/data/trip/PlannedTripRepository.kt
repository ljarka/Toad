package com.github.ljarka.toad.data.trip

import com.github.ljarka.toad.data.supabase.AuthRepository
import com.github.ljarka.toad.data.supabase.PlannedTripDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** A saved pre-trip route sketch (T-017). [points] are ordered (lat, lon) waypoints. */
data class PlannedRoute(
    val id: String,
    val title: String?,
    val points: List<Pair<Double, Double>>,
    val createdAt: String?,
) {
    val lengthM: Double get() = TripRouteUtils.polylineLengthM(points)
}

/** CRUD for the owner's `planned_trips` (T-017, `0009_planned_trips.sql`; owner-only RLS). */
@Singleton
class PlannedTripRepository @Inject constructor(
    private val supabase: SupabaseClient,
    private val authRepository: AuthRepository,
) {
    suspend fun fetchMyPlans(): Result<List<PlannedRoute>> = runCatching {
        val userId = authRepository.currentUserOrNull()?.userId ?: error("Not authenticated")
        supabase.from(TABLE)
            .select(Columns.raw("id,title,route,created_at")) {
                filter { eq("user_id", userId) }
                order("created_at", Order.DESCENDING)
                limit(50)
            }
            .decodeList<PlannedTripDto>()
            .mapNotNull { it.toPlannedRoute() }
    }

    suspend fun fetchPlan(planId: String): Result<PlannedRoute> = runCatching {
        supabase.from(TABLE)
            .select(Columns.raw("id,title,route,created_at")) { filter { eq("id", planId) } }
            .decodeList<PlannedTripDto>()
            .firstNotNullOfOrNull { it.toPlannedRoute() }
            ?: error("Nie znaleziono planu")
    }

    suspend fun createPlan(title: String?, points: List<Pair<Double, Double>>): Result<PlannedRoute> = runCatching {
        val userId = authRepository.currentUserOrNull()?.userId ?: error("Not authenticated")
        val route = TripRouteUtils.pointsToLineStringEwkt(points)
            ?: error("Plan potrzebuje co najmniej 2 punktów")
        val id = UUID.randomUUID().toString()
        val cleanTitle = title?.trim()?.takeIf { it.isNotEmpty() }
        supabase.from(TABLE).insert(
            buildJsonObject {
                put("id", id)
                put("user_id", userId)
                cleanTitle?.let { put("title", it) }
                put("route", route)
            },
        )
        PlannedRoute(id = id, title = cleanTitle, points = points, createdAt = null)
    }

    suspend fun deletePlan(planId: String): Result<Unit> = runCatching {
        supabase.from(TABLE).delete { filter { eq("id", planId) } }
        Unit
    }

    private fun PlannedTripDto.toPlannedRoute(): PlannedRoute? {
        val planId = id ?: return null
        val points = TripRouteUtils.parseRoute(route)
        if (points.size < 2) return null
        return PlannedRoute(id = planId, title = title, points = points, createdAt = createdAt)
    }

    private companion object {
        const val TABLE = "planned_trips"
    }
}
