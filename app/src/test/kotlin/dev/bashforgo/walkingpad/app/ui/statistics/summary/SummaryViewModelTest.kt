package dev.bashforgo.walkingpad.app.ui.statistics.summary

import dev.bashforgo.walkingpad.app.generic.Loadable
import dev.bashforgo.walkingpad.app.history.Bout
import dev.bashforgo.walkingpad.app.history.counters
import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.HourlyCeilings
import dev.bashforgo.walkingpad.app.statistics.HourlyTotals
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.statistics.Period
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.WorkoutHourBoundaries
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram.Bin
import dev.bashforgo.walkingpad.app.statistics.settings.StatisticsSettingsState
import dev.bashforgo.walkingpad.app.statistics.storedSegmentedWorkouts
import dev.bashforgo.walkingpad.app.statistics.workoutRow
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.UnitSystem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class SummaryViewModelTest {
    /** A Saturday: the last 7 days are from 2026-11-08, the 7 before from 2026-11-01. */
    private val today = LocalDate.parse("2026-11-14")

    private val summaryDisplay =
        SummaryDisplay(UnitSystem.METRIC, StatisticsSettingsState(), DayOfWeek.MONDAY)

    private fun periodOf(periodSize: PeriodSize, anchor: LocalDate = today) =
        Period.of(periodSize, anchor, today, DayOfWeek.MONDAY)

    /** With [workoutHourBoundaries] read for the period shown. */
    private fun summaryUiStateOf(
        workouts: List<Workout>,
        periodSize: PeriodSize = PeriodSize.WEEK,
        anchor: LocalDate = today,
        workoutHourBoundaries: List<WorkoutHourBoundaries> = emptyList(),
        summaryDisplay: SummaryDisplay = this.summaryDisplay,
    ): SummaryUiState {
        val period = periodOf(periodSize, anchor)
        return summaryUiState(
            storedSegmentedWorkouts(workouts),
            period,
            today,
            summaryDisplay,
            PeriodHourBoundaries(period, workoutHourBoundaries),
        )
    }

    /** The Summary of [periodSize] of [workout] alone, with its stored [bouts]. */
    private fun summaryUiStateOf(
        workout: Workout,
        bouts: List<Bout>,
        periodSize: PeriodSize,
        summaryDisplay: SummaryDisplay = this.summaryDisplay,
    ) = summaryUiState(
        storedSegmentedWorkouts(listOf(workout), bouts = mapOf(workout.id to bouts)),
        periodOf(periodSize),
        today,
        summaryDisplay,
        periodHourBoundaries = null,
    )

    private fun workoutOn(date: String, distance: Distance = Distance(2000u)) =
        workoutRow(Instant.parse("${date}T12:00:00Z"), distance = distance)

    @Test
    fun `counts each workout on the local day it started`() {
        val startedAt = Instant.parse("2026-11-07T23:30:00Z")
        val summaryUiState = summaryUiStateOf(
            listOf(
                workoutRow(startedAt, zoneOffset = ZoneOffset.ofHours(2)),
                workoutRow(startedAt, zoneOffset = ZoneOffset.UTC),
            ),
        )

        assertEquals(1, summaryUiState.summaries.current.numberOfWorkouts)
        assertEquals(1, summaryUiState.summaries.previous?.numberOfWorkouts)
    }

    @Test
    fun `takes the best workout by the measure set`() {
        val longest = workoutRow(Instant.parse("2026-11-12T12:00:00Z"), duration = 50.minutes)
        val workouts = listOf(longest, workoutOn("2026-11-13", Distance(4990u)))

        val summaryUiState = summaryUiState(
            storedSegmentedWorkouts(workouts),
            periodOf(PeriodSize.WEEK),
            today,
            summaryDisplay.copy(
                statisticsSettingsState = StatisticsSettingsState(
                    bestWorkoutMeasure = Measure.Duration,
                ),
            ),
            periodHourBoundaries = null,
        )

        assertEquals(longest, summaryUiState.bestWorkout?.workout)
        assertEquals(Measure.Duration, summaryUiState.bestWorkout?.measure)
    }

    @Test
    fun `compares with nothing when the compared days have no workouts`() {
        val summaryUiState = summaryUiStateOf(listOf(workoutOn("2026-11-13")))

        assertNull(summaryUiState.summaries.previous)
        assertNull(summaryUiState.comparedDateRange)
    }

    @Test
    fun `compares today with all of yesterday`() {
        val summaryUiState = summaryUiStateOf(
            listOf(workoutOn("2026-11-14"), workoutOn("2026-11-13")),
            PeriodSize.DAY,
        )

        assertEquals(1, summaryUiState.summaries.previous?.numberOfWorkouts)
        assertEquals(today.minusDays(1)..today.minusDays(1), summaryUiState.comparedDateRange)
    }

    @Test
    fun `has no best workout in a day`() {
        val summaryUiState = summaryUiStateOf(listOf(workoutOn("2026-11-14")), PeriodSize.DAY)

        assertNull(summaryUiState.bestWorkout)
    }

    @Test
    fun `shows the best workout as the best of all only when it is`() {
        val best = workoutOn("2026-11-13", Distance(4990u))
        val earlierBest = workoutOn("2026-11-03", Distance(5000u))

        val workouts = listOf(best, workoutOn("2026-11-12"), earlierBest)

        val thisWeek = summaryUiStateOf(workouts)
        val lastWeek = summaryUiStateOf(workouts, anchor = today.minusWeeks(1))

        assertEquals(best, thisWeek.bestWorkout?.workout)
        assertFalse(thisWeek.isBestWorkoutOfAllIndicatorShown)
        assertTrue(lastWeek.isBestWorkoutOfAllIndicatorShown)
    }

    @Test
    fun `shows no best of all in all time, where each best is`() {
        val summaryUiState = summaryUiStateOf(listOf(workoutOn("2026-11-13")), PeriodSize.TOTAL)

        assertFalse(summaryUiState.isBestWorkoutOfAllIndicatorShown)
    }

    @Test
    fun `takes the best bout by the best workout's measure, in a day too`() {
        val workout = workoutOn("2026-11-14").copy(id = 1)
        val farthest = Bout(
            workout.startedAt,
            workout.startedAt + 10.minutes,
            counters(seconds = 600, meters = 900, numberOfSteps = 0),
            durationAtStart = Duration.ZERO,
        )
        val longest = Bout(
            farthest.endedAt,
            farthest.endedAt + 20.minutes,
            counters(seconds = 1200, meters = 800, numberOfSteps = 0),
            farthest.counters.duration,
        )
        val durationDisplay = summaryDisplay.copy(
            statisticsSettingsState = StatisticsSettingsState(
                bestWorkoutMeasure = Measure.Duration,
            ),
        )
        val bouts = listOf(farthest, longest)

        val summaryUiState = summaryUiStateOf(workout, bouts, PeriodSize.DAY)
        val byDuration = summaryUiStateOf(workout, bouts, PeriodSize.DAY, durationDisplay)

        assertEquals(farthest, summaryUiState.bestBout?.bout)
        assertEquals(longest, byDuration.bestBout?.bout)
    }

    @Test
    fun `shows no best bout of all in all time, where each best is`() {
        val workout = workoutOn("2026-11-13").copy(id = 1)
        val bout = Bout(
            workout.startedAt,
            workout.startedAt + 10.minutes,
            counters(seconds = 600, meters = 900, numberOfSteps = 0),
            durationAtStart = Duration.ZERO,
        )

        val thisWeek = summaryUiStateOf(workout, listOf(bout), PeriodSize.WEEK)
        val allTime = summaryUiStateOf(workout, listOf(bout), PeriodSize.TOTAL)

        assertTrue(thisWeek.isBestBoutOfAllIndicatorShown)
        assertFalse(allTime.isBestBoutOfAllIndicatorShown)
    }

    @Test
    fun `shows the previous period only with workouts before it`() {
        val workouts = listOf(workoutOn("2026-11-03"))

        assertTrue(summaryUiStateOf(workouts).canShowPrevious)
        assertFalse(summaryUiStateOf(workouts, anchor = today.minusDays(7)).canShowPrevious)
        assertFalse(summaryUiStateOf(workouts, PeriodSize.TOTAL).canShowPrevious)
    }

    @Test
    fun `has no workout length histogram in a day`() {
        val summaryUiState = summaryUiStateOf(listOf(workoutOn("2026-11-14")), PeriodSize.DAY)

        assertNull(summaryUiState.workoutLengthHistogram)
    }

    @Test
    fun `bins the period's workouts in the workout length histogram`() {
        val workouts = listOf(workoutOn("2026-11-14"), workoutOn("2026-11-01"))

        assertEquals(
            1,
            summaryUiStateOf(workouts).workoutLengthHistogram?.bins?.sumOf(Bin::numberOfWorkouts),
        )
    }

    @Test
    fun `takes the tallest bin of any period of the same size`() {
        val weekBefore = List(3) { workoutOn("2026-10-28") }
        val workouts = listOf(workoutOn("2026-11-14")) + weekBefore

        val histogram = summaryUiStateOf(workouts).workoutLengthHistogram

        assertEquals(3, histogram?.tallestBinOfAnyPeriod?.numberOfWorkouts)
    }

    @Test
    fun `has no daily totals in a day`() {
        val summaryUiState = summaryUiStateOf(listOf(workoutOn("2026-11-14")), PeriodSize.DAY)

        assertNull(summaryUiState.dailyTotals)
    }

    @Test
    fun `takes the daily totals in the shaded chart's measure, against the daily ceiling`() {
        val stepsDisplay = summaryDisplay.copy(
            statisticsSettingsState = StatisticsSettingsState(
                shadedChartMeasure = Measure.Steps,
                dailyCeilingHours = 90.minutes,
            ),
        )

        val summaryUiState =
            summaryUiStateOf(listOf(workoutOn("2026-11-14")), summaryDisplay = stepsDisplay)

        val dailyTotals = summaryUiState.dailyTotals
        assertEquals(Amount(Measure.Steps, 9000), dailyTotals?.dailyCeiling)
        assertEquals(3000, dailyTotals?.values?.get(today))
    }

    @Test
    fun `has no hourly totals with no workout day`() {
        val summaryUiState = summaryUiStateOf(listOf(workoutOn("2026-11-14")))

        assertNull(summaryUiState.hourlyTotals)
    }

    @Test
    fun `takes the hourly totals in the shaded chart's measure`() {
        val workout = workoutOn("2026-11-14")
        val stepsDisplay = summaryDisplay.copy(
            statisticsSettingsState = StatisticsSettingsState(shadedChartMeasure = Measure.Steps),
        )

        val summaryUiState = summaryUiStateOf(
            listOf(workout),
            workoutHourBoundaries = listOf(WorkoutHourBoundaries(workout, emptyList())),
            summaryDisplay = stepsDisplay,
        )

        val hourlyTotals = summaryUiState.hourlyTotals
        assertTrue(hourlyTotals is Loadable.Loaded)
        assertEquals(Measure.Steps, hourlyTotals.value.measure)
        assertEquals(3000, hourlyTotals.value.values[12])
    }

    @Test
    fun `shows the last period's hourly totals until the period's are read`() {
        val workout = workoutOn("2026-11-14")
        val workoutHourBoundaries = listOf(WorkoutHourBoundaries(workout, emptyList()))
        val lastPeriodHourBoundaries =
            PeriodHourBoundaries(periodOf(PeriodSize.DAY), workoutHourBoundaries)

        val summaryUiState = summaryUiState(
            storedSegmentedWorkouts(listOf(workout)),
            periodOf(PeriodSize.WEEK),
            today,
            summaryDisplay,
            lastPeriodHourBoundaries,
        )

        val expected = HourlyTotals.of(workoutHourBoundaries, Measure.Distance, HourlyCeilings())
        assertEquals(Loadable.Loading(expected), summaryUiState.hourlyTotals)
    }

    @Test
    fun `shows no hourly totals until the first are read`() {
        val summaryUiState =
            summaryUiState(
                storedSegmentedWorkouts(emptyList()),
                periodOf(PeriodSize.WEEK),
                today,
                summaryDisplay,
                periodHourBoundaries = null,
            )

        val expected = HourlyTotals.of(emptyList(), Measure.Distance, HourlyCeilings())
        assertEquals(Loadable.Loading(expected), summaryUiState.hourlyTotals)
    }

    @Test
    fun `shows the next period only before today's`() {
        val workouts = listOf(workoutOn("2026-11-03"))

        assertFalse(summaryUiStateOf(workouts).canShowNext)
        assertTrue(summaryUiStateOf(workouts, anchor = today.minusDays(7)).canShowNext)
    }
}
