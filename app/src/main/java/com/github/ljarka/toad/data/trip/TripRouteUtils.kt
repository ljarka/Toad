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

    /**
     * Parses a route as PostgREST returns it: `geography` columns come back as hex EWKB
     * (e.g. `0102000020E6100000…`), while locally built values are EWKT. Returns (lat, lon) pairs.
     */
    fun parseRoute(value: String?): List<Pair<Double, Double>> {
        val trimmed = value?.trim()?.removeSurrounding("\"") ?: return emptyList()
        if (trimmed.isEmpty()) return emptyList()
        return if (HEX_REGEX.matches(trimmed)) parseLineStringEwkbHex(trimmed) else parseLineStringEwkt(trimmed)
    }

    /** Decodes a hex (E)WKB LineString (either byte order, optional SRID/Z/M) to (lat, lon) pairs. */
    fun parseLineStringEwkbHex(hex: String): List<Pair<Double, Double>> {
        if (hex.length % 2 != 0) return emptyList()
        val bytes = ByteArray(hex.length / 2) { i -> hex.substring(i * 2, i * 2 + 2).toInt(16).toByte() }
        return runCatching {
            val buf = java.nio.ByteBuffer.wrap(bytes)
            buf.order(if (buf.get().toInt() == 1) java.nio.ByteOrder.LITTLE_ENDIAN else java.nio.ByteOrder.BIG_ENDIAN)
            val type = buf.int
            val hasZ = type and 0x80000000.toInt() != 0
            val hasM = type and 0x40000000 != 0
            if (type and 0x20000000 != 0) buf.int // SRID
            // ISO WKB encodes Z/M as 1000/2000/3000 offsets instead of flags.
            val baseType = (type and 0x0FFFFFFF) % 1000
            val isoDims = (type and 0x0FFFFFFF) / 1000
            if (baseType != 2) return emptyList()
            val extra = (if (hasZ || isoDims == 1 || isoDims == 3) 1 else 0) +
                (if (hasM || isoDims == 2 || isoDims == 3) 1 else 0)
            val n = buf.int
            List(n) {
                val lon = buf.double
                val lat = buf.double
                repeat(extra) { buf.double }
                Pair(lat, lon)
            }
        }.getOrDefault(emptyList())
    }

    /** EWKT LineString from (lat, lon) pairs (planned routes, T-017); null when fewer than 2 points. */
    fun pointsToLineStringEwkt(points: List<Pair<Double, Double>>): String? {
        if (points.size < 2) return null
        return "SRID=4326;LINESTRING(" + points.joinToString(",") { (lat, lon) -> "$lon $lat" } + ")"
    }

    /** Length of a (lat, lon) polyline in meters. */
    fun polylineLengthM(points: List<Pair<Double, Double>>): Double =
        points.zipWithNext().sumOf { (a, b) -> distanceM(a.first, a.second, b.first, b.second) }

    /**
     * Distance in meters from point [p] to segment [a]–[b] (all (lat, lon)); local equirectangular
     * projection around [p], accurate to well under a meter at trip scales.
     */
    fun distanceToSegmentM(p: Pair<Double, Double>, a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
        val mPerDegLat = Math.toRadians(1.0) * EARTH_RADIUS_M
        val mPerDegLon = mPerDegLat * cos(Math.toRadians(p.first))
        val ax = (a.second - p.second) * mPerDegLon
        val ay = (a.first - p.first) * mPerDegLat
        val bx = (b.second - p.second) * mPerDegLon
        val by = (b.first - p.first) * mPerDegLat
        val dx = bx - ax
        val dy = by - ay
        val len2 = dx * dx + dy * dy
        val t = if (len2 == 0.0) 0.0 else (-(ax * dx + ay * dy) / len2).coerceIn(0.0, 1.0)
        val cx = ax + t * dx
        val cy = ay + t * dy
        return sqrt(cx * cx + cy * cy)
    }

    /**
     * "Zgodność z planem" (T-017): percent of [track] points within [toleranceM] of the [plan]
     * polyline. Null when either is too short to compare.
     */
    fun planCompliancePercent(
        track: List<Pair<Double, Double>>,
        plan: List<Pair<Double, Double>>,
        toleranceM: Double = PLAN_TOLERANCE_M,
    ): Int? {
        if (track.isEmpty() || plan.size < 2) return null
        val segments = plan.zipWithNext()
        val near = track.count { p -> segments.any { (a, b) -> distanceToSegmentM(p, a, b) <= toleranceM } }
        return Math.round(near * 100.0 / track.size).toInt()
    }

    const val PLAN_TOLERANCE_M = 100.0
    private val HEX_REGEX = Regex("^[0-9a-fA-F]{18,}$")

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
