package com.github.ljarka.toad.data.location

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FreshestLocationTest {

    private val now = 10_000_000_000_000L // 10 000 s of uptime, in nanos
    private fun minutesAgo(min: Long) = now - min * 60 * 1_000_000_000L
    private val maxAge = CurrentLocationProvider.MAX_FIX_AGE_MS

    @Test
    fun `stale GPS fix is ignored even when it is the only one`() {
        assertNull(freshest(listOf("gps" to minutesAgo(180)), now, maxAge))
    }

    @Test
    fun `newer network fix wins over older but fresh GPS fix`() {
        val picked = freshest(listOf("gps" to minutesAgo(1), "network" to minutesAgo(0)), now, maxAge)
        assertEquals("network", picked)
    }

    @Test
    fun `fresh fix is picked when the other provider is stale`() {
        val picked = freshest(listOf("gps" to minutesAgo(600), "network" to minutesAgo(1)), now, maxAge)
        assertEquals("network", picked)
    }

    @Test
    fun `fix from before a reboot (future timestamp) is ignored`() {
        assertNull(freshest(listOf("gps" to now + 1_000), now, maxAge))
    }

    @Test
    fun `no candidates gives null`() {
        assertNull(freshest(emptyList<Pair<String, Long>>(), now, maxAge))
    }
}
