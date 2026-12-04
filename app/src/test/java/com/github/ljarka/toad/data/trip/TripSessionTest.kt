package com.github.ljarka.toad.data.trip

import org.junit.Assert.assertEquals
import org.junit.Test

class TripSessionTest {

    @Test
    fun `idle session has zero elapsed time`() {
        assertEquals(0L, TripSession().elapsedMillis(now = 10_000L))
    }

    @Test
    fun `recording elapsed excludes accumulated pauses`() {
        val session = TripSession(
            status = TripStatus.RECORDING,
            startedAt = 1_000L,
            pausedMillis = 2_000L,
        )
        assertEquals(7_000L, session.elapsedMillis(now = 10_000L))
    }

    @Test
    fun `paused elapsed freezes at pause start`() {
        val session = TripSession(
            status = TripStatus.PAUSED,
            startedAt = 1_000L,
            pauseStartedAt = 6_000L,
            pausedMillis = 1_000L,
        )
        assertEquals(4_000L, session.elapsedMillis(now = 99_000L))
    }

    @Test
    fun `ended elapsed uses endedAt and excludes final pause`() {
        val session = TripSession(
            status = TripStatus.ENDED,
            startedAt = 1_000L,
            endedAt = 20_000L,
            pausedMillis = 5_000L,
        )
        assertEquals(14_000L, session.elapsedMillis(now = 99_000L))
    }

    @Test
    fun `elapsed never goes negative`() {
        val session = TripSession(
            status = TripStatus.RECORDING,
            startedAt = 10_000L,
            pausedMillis = 50_000L,
        )
        assertEquals(0L, session.elapsedMillis(now = 11_000L))
    }
}
