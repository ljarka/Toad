package com.github.ljarka.toad.data.trip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T-017: route decoding as PostgREST returns it + plan compliance. */
class TripPlanGeometryTest {

    // Real `trips.route` value from Supabase (hex EWKB, SRID 4326, little endian).
    private val ewkbHex = "0102000020E61000000500000000000000000035409A99999999194A40C74B378941003540" +
        "DB48ECEDA9194A402C5078F6820035407D3F355EBA194A4054E3A59BC40035406F1283C0CA194A401B2FDD24" +
        "06013540B0C1D514DB194A40"

    @Test
    fun `decodes hex EWKB linestring to lat lon pairs`() {
        val points = TripRouteUtils.parseRoute(ewkbHex)
        assertEquals(5, points.size)
        assertEquals(52.2, points.first().first, 1e-9)
        assertEquals(21.0, points.first().second, 1e-9)
        assertEquals(52.201998333333336, points.last().first, 1e-9)
        assertEquals(21.004, points.last().second, 1e-9)
    }

    @Test
    fun `parseRoute still accepts EWKT and JSON-quoted hex`() {
        val ewkt = TripRouteUtils.parseRoute("SRID=4326;LINESTRING(21 52.2,21.001 52.2005)")
        assertEquals(listOf(52.2 to 21.0, 52.2005 to 21.001), ewkt)
        assertEquals(5, TripRouteUtils.parseRoute("\"$ewkbHex\"").size)
    }

    @Test
    fun `parseRoute returns empty for null, blank, garbage and non-linestring`() {
        assertTrue(TripRouteUtils.parseRoute(null).isEmpty())
        assertTrue(TripRouteUtils.parseRoute("  ").isEmpty())
        assertTrue(TripRouteUtils.parseRoute("0102000020E6100000FF").isEmpty())
        // A POINT (type 1) is not a route.
        assertTrue(TripRouteUtils.parseRoute("0101000020E6100000F91C45C34F0D35403382A0B620204A40").isEmpty())
    }

    @Test
    fun `big endian WKB with Z is decoded`() {
        // 00 | 80000002 (LineString Z) | 2 points | (21, 52, 100), (21.001, 52.001, 110)
        fun d(v: Double) = java.lang.Long.toHexString(java.lang.Double.doubleToLongBits(v)).padStart(16, '0')
        val hex = "00" + "80000002" + "00000002" + d(21.0) + d(52.0) + d(100.0) + d(21.001) + d(52.001) + d(110.0)
        assertEquals(listOf(52.0 to 21.0, 52.001 to 21.001), TripRouteUtils.parseRoute(hex))
    }

    @Test
    fun `points round trip through EWKT`() {
        val pts = listOf(52.1 to 21.1, 52.2 to 21.2, 52.3 to 21.15)
        val ewkt = TripRouteUtils.pointsToLineStringEwkt(pts)!!
        assertEquals("SRID=4326;LINESTRING(21.1 52.1,21.2 52.2,21.15 52.3)", ewkt)
        assertEquals(pts, TripRouteUtils.parseRoute(ewkt))
        assertNull(TripRouteUtils.pointsToLineStringEwkt(listOf(52.0 to 21.0)))
    }

    @Test
    fun `distance to segment uses perpendicular and endpoint distances`() {
        val a = 52.0 to 21.0
        val b = 52.0 to 21.01 // ~685 m east
        // 0.0009° north of the segment middle ≈ 100 m
        val perp = TripRouteUtils.distanceToSegmentM(52.0009 to 21.005, a, b)
        assertEquals(100.0, perp, 1.0)
        // Beyond the end: distance to endpoint b
        val beyond = TripRouteUtils.distanceToSegmentM(52.0 to 21.02, a, b)
        assertEquals(TripRouteUtils.distanceM(52.0, 21.02, 52.0, 21.01), beyond, 1.0)
    }

    @Test
    fun `compliance counts track points within tolerance`() {
        val plan = listOf(52.0 to 21.0, 52.0 to 21.01)
        val track = listOf(
            52.0 to 21.0,      // on plan
            52.0003 to 21.004, // ~33 m off
            52.0008 to 21.008, // ~89 m off
            52.002 to 21.009,  // ~222 m off
        )
        assertEquals(75, TripRouteUtils.planCompliancePercent(track, plan))
        assertEquals(100, TripRouteUtils.planCompliancePercent(track, plan, toleranceM = 300.0))
    }

    @Test
    fun `compliance is null without enough data`() {
        assertNull(TripRouteUtils.planCompliancePercent(emptyList(), listOf(52.0 to 21.0, 52.1 to 21.0)))
        assertNull(TripRouteUtils.planCompliancePercent(listOf(52.0 to 21.0), listOf(52.0 to 21.0)))
    }

    @Test
    fun `polyline length sums segments`() {
        val pts = listOf(52.0 to 21.0, 52.001 to 21.0, 52.002 to 21.0)
        assertEquals(222.4, TripRouteUtils.polylineLengthM(pts), 1.0)
    }
}
