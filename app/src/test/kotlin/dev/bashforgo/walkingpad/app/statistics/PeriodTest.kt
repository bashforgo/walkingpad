package dev.bashforgo.walkingpad.app.statistics

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class PeriodTest {
    /** A Saturday. */
    private val today = LocalDate.parse("2026-11-14")

    private fun periodOf(size: PeriodSize, anchor: LocalDate = today) =
        Period.of(size, anchor, today, DayOfWeek.MONDAY)

    private fun dateRangeOf(first: String, last: String) =
        LocalDate.parse(first)..LocalDate.parse(last)

    @Test
    fun `takes a workout's period by the local day it started on`() {
        val lateNight = workoutRow(
            Instant.parse("2026-11-01T23:30:00Z"),
            zoneOffset = ZoneOffset.ofHours(1),
        )

        assertEquals(
            Period.Calendar(PeriodSize.WEEK, dateRangeOf("2026-11-02", "2026-11-08")),
            Period.of(PeriodSize.WEEK, lateNight, today, DayOfWeek.MONDAY),
        )
    }

    @Test
    fun `takes the week holding today as the last 7 days, compared with the 7 before`() {
        val period = periodOf(PeriodSize.WEEK)

        assertEquals(
            Period.Recent(PeriodSize.WEEK, dateRangeOf("2026-11-08", "2026-11-14")),
            period,
        )
        assertEquals(dateRangeOf("2026-11-01", "2026-11-07"), period.comparedDateRange)
    }

    @Test
    fun `takes the month holding today as the last 30 days, compared with the 30 before`() {
        val period = periodOf(PeriodSize.MONTH, anchor = LocalDate.parse("2026-11-02"))

        assertEquals(
            Period.Recent(PeriodSize.MONTH, dateRangeOf("2026-10-16", "2026-11-14")),
            period,
        )
        assertEquals(dateRangeOf("2026-09-16", "2026-10-15"), period.comparedDateRange)
    }

    @Test
    fun `compares today with all of yesterday`() {
        val period = periodOf(PeriodSize.DAY)

        assertEquals(Period.Recent(PeriodSize.DAY, today..today), period)
        assertEquals(dateRangeOf("2026-11-13", "2026-11-13"), period.comparedDateRange)
    }

    @Test
    fun `compares an earlier day with the day before`() {
        val period = periodOf(PeriodSize.DAY, anchor = LocalDate.parse("2026-11-10"))

        assertEquals(
            Period.Calendar(PeriodSize.DAY, dateRangeOf("2026-11-10", "2026-11-10")),
            period,
        )
        assertEquals(dateRangeOf("2026-11-09", "2026-11-09"), period.comparedDateRange)
    }

    @Test
    fun `starts an earlier week on the first day of the week, compared with the week before`() {
        val period = periodOf(PeriodSize.WEEK, anchor = LocalDate.parse("2026-11-04"))

        assertEquals(
            Period.Calendar(PeriodSize.WEEK, dateRangeOf("2026-11-02", "2026-11-08")),
            period,
        )
        assertEquals(dateRangeOf("2026-10-26", "2026-11-01"), period.comparedDateRange)
    }

    @Test
    fun `starts a week on Sunday where the week does`() {
        val period = Period.of(
            PeriodSize.WEEK,
            LocalDate.parse("2026-11-04"),
            today,
            DayOfWeek.SUNDAY,
        )

        assertEquals(
            Period.Calendar(PeriodSize.WEEK, dateRangeOf("2026-11-01", "2026-11-07")),
            period,
        )
    }

    @Test
    fun `compares an earlier month with the calendar month before`() {
        val period = periodOf(PeriodSize.MONTH, anchor = LocalDate.parse("2026-10-14"))

        assertEquals(
            Period.Calendar(PeriodSize.MONTH, dateRangeOf("2026-10-01", "2026-10-31")),
            period,
        )
        assertEquals(dateRangeOf("2026-09-01", "2026-09-30"), period.comparedDateRange)
    }

    @Test
    fun `holds every day in all time, compared with nothing`() {
        val period = periodOf(PeriodSize.TOTAL)

        assertEquals(Period.AllTime, period)
        assertTrue(LocalDate.parse("2001-01-01") in period)
        assertNull(period.comparedDateRange)
    }

    @Test
    fun `overlaps any date range that shares a day with it`() {
        val period = periodOf(PeriodSize.MONTH, anchor = LocalDate.parse("2026-10-14"))

        assertTrue(period.overlaps(dateRangeOf("2026-09-25", "2026-10-01")))
        assertTrue(period.overlaps(dateRangeOf("2026-10-31", "2026-11-20")))
        assertFalse(period.overlaps(dateRangeOf("2026-09-25", "2026-09-30")))
        assertFalse(period.overlaps(dateRangeOf("2026-11-01", "2026-11-20")))
        assertTrue(Period.AllTime.overlaps(dateRangeOf("2001-01-01", "2001-01-01")))
    }
}
