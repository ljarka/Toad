package com.github.ljarka.toad.data.forest

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DailyForestCatalogTest {

    @Test
    fun `catalog provides 10 unique predefined forest scenes`() {
        assertEquals(10, DailyForestCatalog.scenes.size)
        assertEquals(10, DailyForestCatalog.scenes.map { it.id }.toSet().size)
    }

    @Test
    fun `daily scene rotates deterministically across 10 consecutive days`() {
        val start = LocalDate.of(2026, 12, 1)
        val picked = (0L until 10L).map { DailyForestCatalog.sceneForDate(start.plusDays(it)).id }
        assertEquals(10, picked.toSet().size)
        assertEquals(picked.first(), DailyForestCatalog.sceneForDate(start.plusDays(10)).id)
        assertNotEquals(picked[0], picked[1])
    }

    @Test
    fun `sceneById falls back to today when id is unknown`() {
        assertEquals("forest_stream", DailyForestCatalog.sceneById("forest_stream").id)
        assertEquals(DailyForestCatalog.sceneForDate().id, DailyForestCatalog.sceneById("unknown").id)
    }
}
