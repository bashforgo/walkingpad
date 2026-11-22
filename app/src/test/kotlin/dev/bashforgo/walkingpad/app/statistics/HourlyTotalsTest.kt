package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Snapshot
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Mode
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class HourlyTotalsTest {
    /** 13:40 to 15:10, 6 km: 1.3 km by 14:00, 5.3 km by 15:00. */
    private val workout = workoutRow(
        Instant.parse("2026-11-14T13:40:00Z"),
        duration = 90.minutes,
        distance = Distance(6000u),
    )

    private fun hourBoundary(at: String, meters: UInt?) = HourBoundary(
        Instant.parse("2026-11-14T$at"),
        meters?.let { snapshotMeters -> snapshotOf(Distance(snapshotMeters)) },
    )

    private fun snapshotOf(distance: Distance) = Snapshot(
        id = 0,
        workoutId = 0,
        at = Instant.parse("2026-11-14T00:00:00Z"),
        beltState = BeltState.RUNNING,
        speed = Speed(4.0),
        mode = Mode.MANUAL,
        errorCode = ErrorCode.NONE,
        duration = 30.minutes,
        distance = distance,
        numberOfSteps = 0u,
        voltage = null,
        electricCurrent = null,
    )

    private fun distancesOf(vararg workoutHourBoundaries: WorkoutHourBoundaries) =
        HourlyTotals.of(workoutHourBoundaries.toList(), Measure.Distance, HourlyCeilings())

    private fun totalsOf(numberOfWorkoutDays: Int, vararg totalsByHour: Pair<Int, Long>) =
        HourlyTotals(
            Measure.Distance,
            List(24) { hour -> totalsByHour.toMap()[hour] ?: 0 },
            numberOfWorkoutDays,
            hourlyCeiling = 4000,
        )

    private fun levelsOf(hourlyTotals: HourlyTotals) = hourlyTotals.cells.map(LevelCell::level)

    private fun heightsOf(hourlyTotals: HourlyTotals) = hourlyTotals.cells.map(LevelCell::height)

    @Test
    fun `splits a workout among hours at its counters before each hour boundary`() {
        val hourBoundaries =
            listOf(hourBoundary("14:00:00Z", 1300u), hourBoundary("15:00:00Z", 5300u))

        val hourlyTotals = distancesOf(WorkoutHourBoundaries(workout, hourBoundaries))

        assertEquals(listOf(1300L, 4000L, 700L), hourlyTotals.values.subList(13, 16))
    }

    @Test
    fun `counts a workout inside one hour whole in it`() {
        val shortWorkout = workoutRow(Instant.parse("2026-11-14T13:10:00Z"), duration = 20.minutes)

        val hourlyTotals = distancesOf(WorkoutHourBoundaries(shortWorkout, emptyList()))

        assertEquals(2000, hourlyTotals.values[13])
        assertEquals(2000, hourlyTotals.values.sum())
    }

    @Test
    fun `counts the counters before an hour boundary with no snapshot as 0`() {
        val hourBoundaries =
            listOf(hourBoundary("14:00:00Z", null), hourBoundary("15:00:00Z", 5300u))

        val hourlyTotals = distancesOf(WorkoutHourBoundaries(workout, hourBoundaries))

        assertEquals(listOf(0L, 5300L, 700L), hourlyTotals.values.subList(13, 16))
    }

    @Test
    fun `places each hour at its workout's zone offset`() {
        val shortWorkout = workoutRow(
            Instant.parse("2026-11-14T03:40:00Z"),
            zoneOffset = ZoneOffset.ofHoursMinutes(5, 30),
            duration = 10.minutes,
        )

        val hourlyTotals = distancesOf(WorkoutHourBoundaries(shortWorkout, emptyList()))

        assertEquals(2000, hourlyTotals.values[9])
    }

    @Test
    fun `counts a workout across midnight on the workout day it started, its amounts in both`() {
        val morning = workoutRow(Instant.parse("2026-11-13T08:00:00Z"))
        val evening = workoutRow(Instant.parse("2026-11-13T23:50:00Z"), duration = 20.minutes)
        val beforeMidnight = snapshotOf(Distance(500u)).copy(duration = 10.minutes)
        val acrossMidnight = WorkoutHourBoundaries(
            evening,
            listOf(HourBoundary(Instant.parse("2026-11-14T00:00:00Z"), beforeMidnight)),
        )

        val hourlyTotals = distancesOf(WorkoutHourBoundaries(morning, emptyList()), acrossMidnight)

        assertEquals(1, hourlyTotals.numberOfWorkoutDays)
        assertEquals(listOf(500L, 1500L), listOf(hourlyTotals.values[23], hourlyTotals.values[0]))
    }

    @Test
    fun `takes the measure's hourly ceiling`() {
        val hourlyTotals = HourlyTotals.of(emptyList(), Measure.Steps, HourlyCeilings())

        assertEquals(6000, hourlyTotals.hourlyCeiling)
    }

    @Test
    fun `shades each hour by the quarter of its ceiling a day reaches, the darkest past it`() {
        val hourlyTotals = totalsOf(
            2,
            1 to 2000L,
            2 to 2002L,
            3 to 6000L,
            4 to 6002L,
            5 to 8000L,
            6 to 20_000L,
        )

        assertEquals(listOf(0, 1, 2, 3, 4, 4, 4), levelsOf(hourlyTotals).take(7))
    }

    @Test
    fun `gives any amount at least the first shade`() {
        assertEquals(1, levelsOf(totalsOf(1, 9 to 1L))[9])
    }

    @Test
    fun `finds the busiest hour, the earliest on a tie, and its workout day's average`() {
        val hourlyTotals = totalsOf(2, 8 to 100L, 14 to 3000L, 19 to 3000L)

        assertEquals(14, hourlyTotals.busiestHour)
        assertEquals(Amount(Measure.Distance, 1500), hourlyTotals.dailyAverageOf(14))
    }

    @Test
    fun `has no busiest hour and no shade with no workout day`() {
        val hourlyTotals = totalsOf(0, 9 to 100L)

        assertNull(hourlyTotals.busiestHour)
        assertEquals(List(24) { 0 }, levelsOf(hourlyTotals))
        assertEquals(List(24) { 0f }, heightsOf(hourlyTotals))
    }

    @Test
    fun `takes each hour's height against the busiest hour's, a quarter at least`() {
        val hourlyTotals = totalsOf(3, 9 to 4000L, 10 to 2000L, 11 to 100L)

        assertEquals(listOf(0f, 1f, 0.5f, 0.25f), heightsOf(hourlyTotals).subList(8, 12))
    }

    @Test
    fun `gives a negative hour no height and no shade`() {
        val hourlyTotals = totalsOf(1, 9 to -100L, 10 to 500L)

        assertEquals(0f, heightsOf(hourlyTotals)[9])
        assertEquals(0, levelsOf(hourlyTotals)[9])
    }

    @Test
    fun `takes heights from the period's shape, the shades from the amount on a workout day`() {
        val bigWeek = totalsOf(7, 9 to 28_000L, 10 to 14_000L)
        val quietWeek = totalsOf(7, 9 to 7000L, 10 to 3500L)

        assertEquals(heightsOf(bigWeek), heightsOf(quietWeek))
        assertEquals(listOf(4, 2), levelsOf(bigWeek).subList(9, 11))
        assertEquals(listOf(1, 1), levelsOf(quietWeek).subList(9, 11))
    }
}
