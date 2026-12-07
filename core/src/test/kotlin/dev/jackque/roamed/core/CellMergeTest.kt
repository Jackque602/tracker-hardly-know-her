package dev.jackque.roamed.core

import dev.jackque.roamed.core.model.CellRecord
import dev.jackque.roamed.core.model.CellSource
import dev.jackque.roamed.core.model.mergedWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CellMergeTest {

    private fun cell(
        firstSeen: Long = 1_000L,
        lastSeen: Long = 2_000L,
        visits: Int = 1,
        source: CellSource = CellSource.GROUND,
    ) = CellRecord(x = 10, y = 20, firstSeen, lastSeen, visits, source)

    @Test
    fun `the earlier first visit wins, whichever phone it came from`() {
        val here = cell(firstSeen = 5_000L, lastSeen = 6_000L)
        val imported = cell(firstSeen = 1_000L, lastSeen = 2_000L)
        assertEquals(1_000L, here.mergedWith(imported).firstSeen)
        assertEquals(1_000L, imported.mergedWith(here).firstSeen, "and it must not depend on order")
    }

    @Test
    fun `the later last visit wins`() {
        val here = cell(firstSeen = 1_000L, lastSeen = 2_000L)
        val imported = cell(firstSeen = 5_000L, lastSeen = 9_000L)
        assertEquals(9_000L, here.mergedWith(imported).lastSeen)
        assertEquals(9_000L, imported.mergedWith(here).lastSeen)
    }

    @Test
    fun `an unknown date never swallows a real one`() {
        // A track imported without timestamps stores zero. Taken as a minimum it would date the
        // square to 1970 and drop it out of every yearly figure.
        val dated = cell(firstSeen = 1_788_267_600_000L)
        val undated = cell(firstSeen = 0L, lastSeen = 0L)
        assertEquals(1_788_267_600_000L, dated.mergedWith(undated).firstSeen)
        assertEquals(1_788_267_600_000L, undated.mergedWith(dated).firstSeen)
        assertEquals(0L, undated.mergedWith(undated).firstSeen, "two unknowns stay unknown")
    }

    @Test
    fun `ground beats air from either side`() {
        val flown = cell(source = CellSource.AIR)
        val driven = cell(source = CellSource.GROUND)
        assertEquals(CellSource.GROUND, flown.mergedWith(driven).source)
        assertEquals(CellSource.GROUND, driven.mergedWith(flown).source)
        assertEquals(CellSource.AIR, flown.mergedWith(flown).source, "two flights are still a flight")
    }

    @Test
    fun `merging is idempotent, so importing the same file twice changes nothing`() {
        val here = cell(firstSeen = 1_000L, lastSeen = 9_000L, visits = 4, source = CellSource.AIR)
        val imported = cell(firstSeen = 500L, lastSeen = 3_000L, visits = 7)
        val once = here.mergedWith(imported)
        assertEquals(once, once.mergedWith(imported), "a second import must be a no-op")
        assertEquals(once, once.mergedWith(once))
    }

    @Test
    fun `visits take the higher count rather than piling up`() {
        assertEquals(7, cell(visits = 4).mergedWith(cell(visits = 7)).visits)
        assertEquals(7, cell(visits = 7).mergedWith(cell(visits = 4)).visits)
    }

    @Test
    fun `merging two different squares is a bug, not a silent guess`() {
        val a = CellRecord(1, 1, 0L, 0L, 1)
        val b = CellRecord(2, 2, 0L, 0L, 1)
        assertFailsWith<IllegalArgumentException> { a.mergedWith(b) }
    }
}
