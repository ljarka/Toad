package com.github.ljarka.toad.data.trip

import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** Pure geometry helpers for trip routes (T-013); unit-tested on the JVM. */
object TripRouteUtils {
    private const val EARTH_RADIUS_M = 6_371_000.0

    /** Great-circle distance between two fixes in meters (haversine). */
    fun distanceM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_M * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Total walked distance over an ordered waypoint list, in meters. */
    fun totalDistanceM(waypoints: List<TripWaypointEntity>): Double {
        var total = 0.0
        for (i in 1 until waypoints.size) {
            val prev = waypoints[i - 1]
            val next = waypoints[i]
            total += distanceM(prev.lat, prev.lon, next.lat, next.lon)
        }
        return total
    }

    /** Sum of positive altitude deltas (meters); ignores fixes without altitude. */
    fun elevationGainM(waypoints: List<TripWaypointEntity>): Double {
        var gain = 0.0
        var prevAlt: Double? = null
        for (waypoint in waypoints) {
            val alt = waypoint.alt
            if (alt != null) {
                if (prevAlt != null) gain += max(0.0, alt - prevAlt)
                prevAlt = alt
            }
        }
        return gain
    }

    /**
     * EWKT LineString for the Supabase `trips.route` geography column.
     * Keeps at most [maxPoints] evenly spaced waypoints (first and last always kept);
     * returns null when fewer than 2 fixes were recorded.
     */
    fun toLineStringEwkt(waypoints: List<TripWaypointEntity>, maxPoints: Int = 500): String? {
        if (waypoints.size < 2) return null
        val sampled = downsample(waypoints, maxPoints)
        val coords = sampled.joinToString(",") { "${it.lon} ${it.lat}" }
        return "SRID=4326;LINESTRING($coords)"
    }

    internal fun downsample(waypoints: List<TripWaypointEntity>, maxPoints: Int): List<TripWaypointEntity> {
        if (waypoints.size <= maxPoints || maxPoints < 2) return waypoints
        val step = (waypoints.size - 1).toDouble() / (maxPoints - 1)
        return (0 until maxPoints).map { waypoints[(it * step).toInt()] }
    }

    /**
     * Parses an EWKT LineString (`SRID=4326;LINESTRING(lon lat, ...)`) back to a list of
     * (lat, lon) pairs for rendering a saved trip from Supabase (T-016).
     */
    fun parseLineStringEwkt(ewkt: String): List<Pair<Double, Double>> {
        val start = ewkt.indexOf('(').takeIf { it >= 0 } ?: return emptyList()
        val end = ewkt.lastIndexOf(')').takeIf { it > start } ?: return emptyList()
        return ewkt.substring(start + 1, end)
            .split(',')
            .mapNotNull { pair ->
                val parts = pair.trim().split(' ')
                if (parts.size < 2) return@mapNotNull null
                val lon = parts[0].toDoubleOrNull() ?: return@mapNotNull null
                val lat = parts[1].toDoubleOrNull() ?: return@mapNotNull null
                Pair(lat, lon)
            }
    }

    /** "850 m" / "1.2 km" for notification and stats. */
    fun formatDistance(meters: Double): String =
        if (meters < 1000) "${meters.toInt()} m" else String.format(Locale.US, "%.1f km", meters / 1000)

    /** "HH:MM:SS" for notification and stats. */
    fun formatDuration(millis: Long): String {
        val totalSeconds = millis / 1000
        val h = totalSeconds / 3600
        val m = (totalSeconds % 3600) / 60
        val s = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }
}
