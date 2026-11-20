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

class StreakTest {
    /** A Friday. */
    private val today = LocalDate.parse("2026-11-20")

    private val october =
        Period.of(PeriodSize.MONTH, LocalDate.parse("2026-10-01"), today, DayOfWeek.MONDAY)

    /** The last 30 days, today's month. */
    private val recentMonth = Period.of(PeriodSize.MONTH, today, today, DayOfWeek.MONDAY)

    private fun workoutOn(date: String) = workoutRow(Instant.parse("${date}T12:00:00Z"))

    private fun streakOf(first: String, last: String) =
        Streak(LocalDate.parse(first)..LocalDate.parse(last))

    @Test
    fun `splits workout days into streaks at each day without one, oldest first`() {
        val dates = listOf("2026-11-10", "2026-11-03", "2026-11-04", "2026-11-04", "2026-11-06")

        assertEquals(
            listOf(
                streakOf("2026-11-03", "2026-11-04"),
                streakOf("2026-11-06", "2026-11-06"),
                streakOf("2026-11-10", "2026-11-10"),
            ),
            streaksOf(dates.map(::workoutOn)),
        )
    }

    @Test
    fun `takes each workout's day at its zone offset`() {
        val lateNight =
            workoutRow(Instant.parse("2026-11-04T23:30:00Z"), zoneOffset = ZoneOffset.ofHours(1))

        assertEquals(
            listOf(streakOf("2026-11-04", "2026-11-05")),
            streaksOf(listOf(workoutOn("2026-11-04"), lateNight)),
        )
    }

    @Test
    fun `counts a streak's days, both ends included`() {
        assertEquals(40, streakOf("2026-10-12", "2026-11-20").numberOfDays)
    }

    @Test
    fun `keeps a streak current through the day after its last`() {
        assertTrue(streakOf("2026-11-10", "2026-11-19").isCurrentOn(today))
        assertFalse(streakOf("2026-11-10", "2026-11-18").isCurrentOn(today))
    }

    @Test
    fun `shows the longest streak overlapping a past period whole, past its edges`() {
        val running = streakOf("2026-10-12", "2026-11-20")
        val streaks = listOf(streakOf("2026-09-25", "2026-10-02"), running)

        val periodStreaks = PeriodStreaks.of(streaks, october, today)

        assertEquals(PeriodStreaks(running, current = null), periodStreaks)
    }

    @Test
    fun `takes the most recent of the longest streaks`() {
        val latest = streakOf("2026-10-08", "2026-10-09")
        val streaks = listOf(streakOf("2026-10-05", "2026-10-06"), latest)

        assertEquals(latest, PeriodStreaks.of(streaks, october, today)?.longest)
    }

    @Test
    fun `shows the current streak too where the period holds today`() {
        val longest = streakOf("2026-11-01", "2026-11-10")
        val current = streakOf("2026-11-18", "2026-11-19")

        val periodStreaks = PeriodStreaks.of(listOf(longest, current), recentMonth, today)

        assertEquals(PeriodStreaks(longest, current), periodStreaks)
    }

    @Test
    fun `shows the longest ever and the current one in all time`() {
        val longest = streakOf("2026-01-01", "2026-03-01")
        val current = streakOf("2026-11-20", "2026-11-20")

        val periodStreaks = PeriodStreaks.of(listOf(longest, current), Period.AllTime, today)

        assertEquals(PeriodStreaks(longest, current), periodStreaks)
    }

    @Test
    fun `shows no current streak once a day passed without a workout`() {
        val streaks = listOf(streakOf("2026-11-10", "2026-11-18"))

        assertNull(PeriodStreaks.of(streaks, Period.AllTime, today)?.current)
    }

    @Test
    fun `shows no streak in a period none overlaps`() {
        assertNull(PeriodStreaks.of(listOf(streakOf("2026-11-10", "2026-11-18")), october, today))
    }
}
