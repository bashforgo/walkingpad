package dev.bashforgo.walkingpad.app.ui.statistics

import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.app.statistics.PeriodSize
import dev.bashforgo.walkingpad.app.statistics.workoutRow
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class SummaryViewModelTest {
    /** A Saturday: the last 7 days are from 2026-11-08, the 7 before from 2026-11-01. */
    private val today = LocalDate.parse("2026-11-14")

    private fun summaryUiStateOf(
        workouts: List<Workout>,
        periodSize: PeriodSize = PeriodSize.WEEK,
        anchor: LocalDate = today,
    ) = summaryUiState(
        workouts,
        SummarySelection(periodSize, anchor),
        today,
        DayOfWeek.MONDAY,
        UnitSystem.METRIC,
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

        assertEquals(1, summaryUiState.summary.numberOfWorkouts)
        assertEquals(1, summaryUiState.comparedSummary?.numberOfWorkouts)
    }

    @Test
    fun `compares with nothing when the compared days have no workouts`() {
        val summaryUiState = summaryUiStateOf(listOf(workoutOn("2026-11-13")))

        assertNull(summaryUiState.comparedSummary)
        assertNull(summaryUiState.comparedDateRange)
    }

    @Test
    fun `compares today with all of yesterday`() {
        val summaryUiState = summaryUiStateOf(
            listOf(workoutOn("2026-11-14"), workoutOn("2026-11-13")),
            PeriodSize.DAY,
        )

        assertEquals(1, summaryUiState.comparedSummary?.numberOfWorkouts)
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
        assertFalse(thisWeek.isBestOfAllIndicatorShown)
        assertTrue(lastWeek.isBestOfAllIndicatorShown)
    }

    @Test
    fun `shows no best of all in all time, where each best is`() {
        val summaryUiState = summaryUiStateOf(listOf(workoutOn("2026-11-13")), PeriodSize.TOTAL)

        assertFalse(summaryUiState.isBestOfAllIndicatorShown)
    }

    @Test
    fun `shows the previous period only with workouts before it`() {
        val workouts = listOf(workoutOn("2026-11-03"))

        assertTrue(summaryUiStateOf(workouts).canShowPrevious)
        assertFalse(summaryUiStateOf(workouts, anchor = today.minusDays(7)).canShowPrevious)
        assertFalse(summaryUiStateOf(workouts, PeriodSize.TOTAL).canShowPrevious)
    }

    @Test
    fun `shows the next period only before today's`() {
        val workouts = listOf(workoutOn("2026-11-03"))

        assertFalse(summaryUiStateOf(workouts).canShowNext)
        assertTrue(summaryUiStateOf(workouts, anchor = today.minusDays(7)).canShowNext)
    }
}
