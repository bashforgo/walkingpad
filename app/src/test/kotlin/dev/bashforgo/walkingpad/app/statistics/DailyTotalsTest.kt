package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.units.Distance
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class DailyTotalsTest {
    /** A Friday. */
    private val today = LocalDate.parse("2026-11-20")

    /** Two full hours of distance, at the default hourly ceiling. */
    private val dailyCeiling = Amount(Measure.Distance, 8000)

    private fun workoutOn(date: String, meters: UInt = 2000u) =
        workoutRow(Instant.parse("${date}T12:00:00Z"), distance = Distance(meters))

    private fun periodOf(size: PeriodSize, anchor: String) =
        Period.of(size, LocalDate.parse(anchor), today, DayOfWeek.MONDAY)

    private fun dailyTotalsOf(workouts: List<Workout>, period: Period): DailyTotals =
        checkNotNull(DailyTotals.of(workouts, period, today, DayOfWeek.MONDAY, dailyCeiling))

    private fun dateOf(date: String): LocalDate = LocalDate.parse(date)

    @Test
    fun `has none in a day`() {
        val day = periodOf(PeriodSize.DAY, "2026-11-20")

        assertNull(DailyTotals.of(emptyList(), day, today, DayOfWeek.MONDAY, dailyCeiling))
    }

    @Test
    fun `lays out a week, a month and all time by their size`() {
        assertEquals(
            listOf(DailyTotals.Layout.WEEK, DailyTotals.Layout.MONTH, DailyTotals.Layout.ALL_TIME),
            listOf(PeriodSize.WEEK, PeriodSize.MONTH, PeriodSize.TOTAL).map { periodSize ->
                dailyTotalsOf(emptyList(), periodOf(periodSize, "2026-11-20")).layout
            },
        )
    }

    @Test
    fun `sums each day's workouts in the period, synced ones too`() {
        val workouts = listOf(
            workoutOn("2026-11-09", 1500u),
            workoutOn("2026-11-09", 2500u).copy(source = WorkoutSource.RECORD),
            workoutOn("2026-11-12"),
            workoutOn("2026-11-16"),
        )

        val dailyTotals = dailyTotalsOf(workouts, periodOf(PeriodSize.WEEK, "2026-11-09"))

        assertEquals(
            mapOf(dateOf("2026-11-09") to 4000L, dateOf("2026-11-12") to 2000L),
            dailyTotals.values,
        )
        assertEquals(2, dailyTotals.numberOfWorkoutDays)
    }

    @Test
    fun `shades a day by the step of its daily ceiling it reaches`() {
        val workouts = listOf(workoutOn("2026-11-09", 1u), workoutOn("2026-11-10", 8000u))

        val dailyTotals = dailyTotalsOf(workouts, periodOf(PeriodSize.WEEK, "2026-11-09"))

        assertEquals(
            listOf(1, 4, 0),
            listOf("2026-11-09", "2026-11-10", "2026-11-11").map { date ->
                dailyTotals.cellOf(dateOf(date)).level
            },
        )
    }

    @Test
    fun `shades each day absolutely, its height against the busiest day's, a quarter at least`() {
        val workouts = listOf(
            workoutOn("2026-11-09", 4000u),
            workoutOn("2026-11-10", 2000u),
            workoutOn("2026-11-11", 100u),
        )

        val dailyTotals = dailyTotalsOf(workouts, periodOf(PeriodSize.WEEK, "2026-11-09"))

        assertEquals(
            listOf(LevelCell(2, 1f), LevelCell(1, 0.5f), LevelCell(1, 0.25f), LevelCell(0, 0f)),
            dailyTotals.cells.take(4),
        )
    }

    @Test
    fun `has no height and no shade with no workout day`() {
        val dailyTotals = dailyTotalsOf(emptyList(), periodOf(PeriodSize.WEEK, "2026-11-09"))

        assertEquals(List(7) { LevelCell(0, 0f) }, dailyTotals.cells)
    }

    @Test
    fun `lays out a calendar month in weeks from the first day of the week`() {
        val weeks = dailyTotalsOf(emptyList(), periodOf(PeriodSize.MONTH, "2026-10-14")).weeks

        assertEquals(5, weeks.size)
        assertEquals(listOf(null, null, null) + dateOf("2026-10-01"), weeks.first().take(4))
        assertEquals(dateOf("2026-10-31"), weeks.last()[5])
        assertNull(weeks.last()[6])
    }

    @Test
    fun `takes the last 7 days in date order for the week holding today`() {
        val dates = dailyTotalsOf(emptyList(), periodOf(PeriodSize.WEEK, "2026-11-20")).dates

        assertEquals(dateOf("2026-11-14")..dateOf("2026-11-20"), dates.first()..dates.last())
        assertEquals(7, dates.size)
    }

    @Test
    fun `takes the latest 53 weeks up to today for all time`() {
        val dailyTotals = dailyTotalsOf(emptyList(), Period.AllTime)

        assertEquals(dateOf("2025-11-17")..today, dailyTotals.dateRange)
        assertEquals(53, dailyTotals.weeks.size)
    }

    @Test
    fun `labels every third month counting back from today's, each at its week`() {
        val dailyTotals = dailyTotalsOf(emptyList(), Period.AllTime)

        assertEquals(
            mapOf(
                49 to dateOf("2026-11-01"),
                36 to dateOf("2026-08-01"),
                23 to dateOf("2026-05-01"),
                10 to dateOf("2026-02-01"),
            ),
            dailyTotals.labeledMonthStartsByWeek,
        )
    }

    @Test
    fun `takes the streaks the period shows`() {
        val workouts = listOf(workoutOn("2026-11-01"), workoutOn("2026-11-02"))

        val dailyTotals = dailyTotalsOf(workouts, periodOf(PeriodSize.WEEK, "2026-11-02"))

        val streak = Streak(dateOf("2026-11-01")..dateOf("2026-11-02"))
        assertEquals(streak, dailyTotals.streaks?.longest)
    }
}
