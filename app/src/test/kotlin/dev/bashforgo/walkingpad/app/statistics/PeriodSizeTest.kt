package dev.bashforgo.walkingpad.app.statistics

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PeriodSizeTest {
    private val today = LocalDate.parse("2026-11-14")
    private val anchor = LocalDate.parse("2026-10-14")

    @Test
    fun `moves the anchor to the same place in the period before`() {
        assertEquals(LocalDate.parse("2026-10-13"), PeriodSize.DAY.anchorBefore(anchor))
        assertEquals(LocalDate.parse("2026-10-07"), PeriodSize.WEEK.anchorBefore(anchor))
        assertEquals(LocalDate.parse("2026-09-14"), PeriodSize.MONTH.anchorBefore(anchor))
    }

    @Test
    fun `moves the anchor to the same place in the period after`() {
        assertEquals(LocalDate.parse("2026-10-15"), PeriodSize.DAY.anchorAfter(anchor, today))
        assertEquals(LocalDate.parse("2026-10-21"), PeriodSize.WEEK.anchorAfter(anchor, today))
        assertEquals(LocalDate.parse("2026-11-14"), PeriodSize.MONTH.anchorAfter(anchor, today))
    }

    @Test
    fun `clips the day of the month to a shorter month`() {
        val february = PeriodSize.MONTH.anchorBefore(LocalDate.parse("2026-03-31"))

        assertEquals(LocalDate.parse("2026-02-28"), february)
        assertEquals(LocalDate.parse("2026-03-28"), PeriodSize.MONTH.anchorAfter(february, today))
    }

    @Test
    fun `never moves the anchor past today`() {
        val anchor = LocalDate.parse("2026-10-20")

        assertEquals(today, PeriodSize.MONTH.anchorAfter(anchor, today))
    }

    @Test
    fun `opens a day of a period in the next smaller size, a day in none`() {
        assertEquals(
            listOf(null, PeriodSize.DAY, PeriodSize.WEEK, PeriodSize.MONTH),
            PeriodSize.entries.map(PeriodSize::smaller),
        )
    }

    @Test
    fun `keeps the anchor for all time`() {
        assertEquals(anchor, PeriodSize.TOTAL.anchorBefore(anchor))
        assertEquals(anchor, PeriodSize.TOTAL.anchorAfter(anchor, today))
    }
}
