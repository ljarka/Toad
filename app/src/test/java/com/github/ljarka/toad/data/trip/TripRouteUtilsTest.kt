package com.github.ljarka.toad.data.trip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TripRouteUtilsTest {

    private fun waypoint(lat: Double, lon: Double, ts: Long, alt: Double? = null) =
        TripWaypointEntity(tripId = "trip-1", lat = lat, lon = lon, alt = alt, ts = ts)

    @Test
    fun `haversine distance Warsaw to Krakow is about 252 km`() {
        val d = TripRouteUtils.distanceM(52.2297, 21.0122, 50.0647, 19.9450)
        assertTrue("distance=$d", d in 250_000.0..255_000.0)
    }

    @Test
    fun `distance between identical points is zero`() {
        assertEquals(0.0, TripRouteUtils.distanceM(52.0, 21.0, 52.0, 21.0), 1e-9)
    }

    @Test
    fun `total distance sums consecutive segments`() {
        val waypoints = listOf(
            waypoint(52.0, 21.0, 0),
            waypoint(52.001, 21.0, 1_000),
            waypoint(52.002, 21.0, 2_000),
        )
        val total = TripRouteUtils.totalDistanceM(waypoints)
        val segment = TripRouteUtils.distanceM(52.0, 21.0, 52.001, 21.0)
        assertEquals(2 * segment, total, 1e-6)
    }

    @Test
    fun `elevation gain counts only positive deltas and skips nulls`() {
        val waypoints = listOf(
            waypoint(52.0, 21.0, 0, alt = 100.0),
            waypoint(52.0, 21.0, 1, alt = null),
            waypoint(52.0, 21.0, 2, alt = 110.0),
            waypoint(52.0, 21.0, 3, alt = 105.0),
            waypoint(52.0, 21.0, 4, alt = 120.0),
        )
        assertEquals(25.0, TripRouteUtils.elevationGainM(waypoints), 1e-9)
    }

    @Test
    fun `EWKT linestring uses lon lat order and SRID 4326`() {
        val waypoints = listOf(
            waypoint(52.0, 21.0, 0),
            waypoint(52.5, 21.5, 1_000),
        )
        assertEquals(
            "SRID=4326;LINESTRING(21.0 52.0,21.5 52.5)",
            TripRouteUtils.toLineStringEwkt(waypoints),
        )
    }

    @Test
    fun `fewer than two waypoints yields no linestring`() {
        assertNull(TripRouteUtils.toLineStringEwkt(emptyList()))
        assertNull(TripRouteUtils.toLineStringEwkt(listOf(waypoint(52.0, 21.0, 0))))
    }

    @Test
    fun `downsampling keeps first and last and honors max points`() {
        val waypoints = (0 until 1000).map { waypoint(52.0 + it * 0.0001, 21.0, it.toLong()) }
        val ewkt = TripRouteUtils.toLineStringEwkt(waypoints, maxPoints = 100)
        val coords = ewkt!!.removePrefix("SRID=4326;LINESTRING(").removeSuffix(")").split(",")
        assertEquals(100, coords.size)
        assertEquals("21.0 52.0", coords.first())
        assertEquals("21.0 ${52.0 + 999 * 0.0001}", coords.last())
    }

    @Test
    fun `distance formatting switches to km at 1000 m`() {
        assertEquals("850 m", TripRouteUtils.formatDistance(850.0))
        assertEquals("1.2 km", TripRouteUtils.formatDistance(1234.0))
    }

    @Test
    fun `duration formatting is HH MM SS`() {
        assertEquals("00:14:33", TripRouteUtils.formatDuration((14 * 60 + 33) * 1000L))
        assertEquals("02:14:05", TripRouteUtils.formatDuration((2 * 3600 + 14 * 60 + 5) * 1000L))
    }
}
