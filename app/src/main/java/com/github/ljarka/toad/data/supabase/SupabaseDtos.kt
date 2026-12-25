package com.github.ljarka.toad.data.supabase

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Postgrest DTO for `profiles` table (`0001_initial_schema.sql`).
 */
@Serializable
data class ProfileDto(
    val id: String,
    val username: String,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
)

/**
 * Lightweight DTOs for the home feed join query (T-008).
 */
@Serializable
data class FeedProfileDto(
    val username: String,
    @SerialName("avatar_url")
    val avatarUrl: String? = null,
)

@Serializable
data class FeedSpeciesDto(
    @SerialName("name_pl")
    val namePl: String? = null,
    val edibility: String? = null,
)

@Serializable
data class FeedPhotoDto(
    val id: String? = null,
    @SerialName("user_id")
    val userId: String,
    @SerialName("storage_path")
    val storagePath: String,
    val caption: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
    val profiles: FeedProfileDto? = null,
    val species: FeedSpeciesDto? = null,
)

/**
 * DTO for `photos_in_bbox` RPC result (T-010).
 */
@Serializable
data class MapPhotoDto(
    val id: String,
    val lat: Double,
    val lon: Double,
    @SerialName("storage_path")
    val storagePath: String? = null,
    val caption: String? = null,
    @SerialName("species_id")
    val speciesId: Int? = null,
    @SerialName("species_name_pl")
    val speciesNamePl: String? = null,
    val username: String? = null,
    @SerialName("taken_at")
    val takenAt: String? = null,
)

/**
 * Postgrest DTO for `trips` table (`0001_initial_schema.sql`, `0004_trip_distance.sql`).
 * `route` is EWKT (`SRID=4326;LINESTRING(lon lat, ...)`) accepted by PostGIS via Postgrest.
 */
@Serializable
data class TripDto(
    val id: String,
    @SerialName("user_id")
    val userId: String,
    val title: String? = null,
    @SerialName("started_at")
    val startedAt: String,
    @SerialName("ended_at")
    val endedAt: String? = null,
    val route: String? = null,
    @SerialName("distance_m")
    val distanceM: Double? = null,
    @SerialName("is_public")
    val isPublic: Boolean = false,
    /** T-017: plan this trip followed (`0009_planned_trips.sql`). */
    @SerialName("planned_trip_id")
    val plannedTripId: String? = null,
)

/**
 * Postgrest DTO for `planned_trips` (T-017, `0009_planned_trips.sql`). `route` is EWKT on insert and
 * hex EWKB on select (decode with `TripRouteUtils.parseRoute`). `user_id` defaults to `auth.uid()`.
 */
@Serializable
data class PlannedTripDto(
    val id: String? = null,
    val title: String? = null,
    val route: String? = null,
    @SerialName("created_at")
    val createdAt: String? = null,
)

/**
 * Postgrest DTO for `mushroom_photos` table (`0001_initial_schema.sql`).
 */
@Serializable
data class MushroomPhotoDto(
    val id: String? = null,
    @SerialName("user_id")
    val userId: String,
    @SerialName("trip_id")
    val tripId: String? = null,
    @SerialName("species_id")
    val speciesId: Int? = null,
    /** Exact point on insert; a DB trigger keeps it owner-only and stores a blurred one here (ADR-0009). */
    val location: String,
    @SerialName("storage_path")
    val storagePath: String,
    val caption: String? = null,
    @SerialName("is_public")
    val isPublic: Boolean = true,
    @SerialName("taken_at")
    val takenAt: String,
    @SerialName("created_at")
    val createdAt: String? = null,
)

/**
 * DTOs for the trip history list query (T-016).
 */
@Serializable
data class TripPhotoCountDto(val count: Int = 0)

@Serializable
data class TripSummaryDto(
    val id: String,
    val title: String? = null,
    @SerialName("started_at") val startedAt: String,
    @SerialName("ended_at") val endedAt: String? = null,
    @SerialName("distance_m") val distanceM: Double? = null,
    val route: String? = null,
    @SerialName("is_public") val isPublic: Boolean = false,
    @SerialName("planned_trip_id") val plannedTripId: String? = null,
    @SerialName("mushroom_photos") val mushroomPhotos: List<TripPhotoCountDto> = emptyList(),
) {
    val photoCount: Int get() = mushroomPhotos.firstOrNull()?.count ?: 0
}
