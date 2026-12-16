package com.example.turnipcrossing

import com.example.turnipcrossing.domain.CountSpan
import com.example.turnipcrossing.domain.PriceRules
import com.example.turnipcrossing.domain.countWindow
import com.example.turnipcrossing.domain.isoDateInWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PriceRulesTest {
    @Test
    fun maxIgnoresEmptySlots() {
        assertEquals(480, PriceRules.maxOf(listOf(90, null, 480, null)))
        assertNull(PriceRules.maxOf(listOf(null, null)))
    }

    @Test
    fun statsOverlapOnPurpose() {
        val stats = PriceRules.stats(listOf(499, 500, 599, 600, 660, null))
        assertEquals(4, stats.atLeast500)
        assertEquals(2, stats.atLeast600)
        assertEquals(2, stats.from500to599)
    }

    @Test
    fun weekStartsOnSunday() {
        val window = countWindow(
            CountSpan.WEEK,
            LocalDate.of(2026, 12, 16),
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2026, 12, 16),
        )
        assertEquals(LocalDate.of(2026, 12, 13), window?.start)
        assertEquals(LocalDate.of(2026, 12, 19), window?.endInclusive)
        assertTrue(isoDateInWindow("2026-12-13", window))
        assertTrue(isoDateInWindow("2026-12-19", window))
        assertFalse(isoDateInWindow("2026-12-12", window))
        assertFalse(isoDateInWindow("2026-12-20", window))
    }

    @Test
    fun rangeIncludesBothEnds() {
        val window = countWindow(
            CountSpan.RANGE,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 3, 10),
            LocalDate.of(2026, 2, 1),
        )
        assertEquals(LocalDate.of(2026, 2, 1), window?.start)
        assertEquals(LocalDate.of(2026, 3, 10), window?.endInclusive)
        assertTrue(isoDateInWindow("2026-02-01", window))
        assertTrue(isoDateInWindow("2026-03-10", window))
        assertFalse(isoDateInWindow("not-a-date", window))
        assertTrue(isoDateInWindow("not-a-date", null))
    }
}
