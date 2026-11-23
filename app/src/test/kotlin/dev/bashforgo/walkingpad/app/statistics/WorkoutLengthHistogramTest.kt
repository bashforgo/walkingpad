package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.history.database.WorkoutSource
import dev.bashforgo.walkingpad.app.statistics.WorkoutLengthHistogram.Bin
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class WorkoutLengthHistogramTest {
    private val startedAt = Instant.parse("2026-11-14T12:00:00Z")

    private fun histogramOf(
        workouts: List<Workout>,
        measure: Measure = Measure.Duration,
        hourlyCeilings: HourlyCeilings = HourlyCeilings(),
        unitSystem: UnitSystem = UnitSystem.METRIC,
        workoutsByPeriod: Map<Period, List<Workout>> = emptyMap(),
    ) = WorkoutLengthHistogram.of(
        workouts,
        workoutsByPeriod,
        measure,
        hourlyCeilings,
        unitSystem,
    )

    private fun workoutsLasting(durations: List<Duration>) =
        durations.map { duration -> workoutRow(startedAt, duration = duration) }

    private fun workoutsCovering(meters: List<UInt>) =
        meters.map { distance -> workoutRow(startedAt, distance = Distance(distance)) }

    @Test
    fun `bins durations every 15 min up to 2 h, then the top bin`() {
        val histogram = histogramOf(emptyList())

        assertEquals(8, histogram.rangeBins.size)
        assertEquals(rangeBin(Measure.Duration, 0, 900, 0), histogram.bins.first())
        assertEquals(rangeBin(Measure.Duration, 6300, 7200, 0), histogram.rangeBins.last())
        assertEquals(topBin(Measure.Duration, 7200, 0), histogram.topBin)
    }

    @Test
    fun `bins each workout by its bin, starts included`() {
        val durations = listOf(0.seconds, 14.minutes + 59.seconds, 15.minutes, 40.minutes)

        val numbersOfWorkouts = histogramOf(workoutsLasting(durations)).bins
            .map(Bin::numberOfWorkouts)

        assertEquals(listOf(2, 1, 1, 0, 0, 0, 0, 0, 0), numbersOfWorkouts)
    }

    @Test
    fun `puts workouts of 2 h or more in the top bin, and just under in the one before`() {
        val histogram =
            histogramOf(workoutsLasting(listOf(2.hours - 1.seconds, 2.hours, 2.hours + 3.seconds)))

        assertEquals(1, histogram.rangeBins.last().numberOfWorkouts)
        assertEquals(2, histogram.topBin.numberOfWorkouts)
    }

    @Test
    fun `tops out at two hours of the ceiling, the last bin shorter`() {
        val histogram =
            histogramOf(
                workoutsCovering(listOf(8599u, 8600u)),
                Measure.Distance,
                HourlyCeilings(meters = 4300),
            )

        assertEquals(rangeBin(Measure.Distance, 8000, 8600, 1), histogram.rangeBins.last())
        assertEquals(topBin(Measure.Distance, 8600, 1), histogram.topBin)
    }

    @Test
    fun `bins distance by half a mile in imperial`() {
        val histogram = histogramOf(emptyList(), Measure.Distance, unitSystem = UnitSystem.IMPERIAL)

        assertEquals(rangeBin(Measure.Distance, 0, 805, 0), histogram.bins.first())
    }

    @Test
    fun `tops out at two hours of a non-default ceiling`() {
        val histogram =
            histogramOf(emptyList(), Measure.Steps, HourlyCeilings(numberOfSteps = 5000))

        assertEquals(10, histogram.rangeBins.size)
        assertEquals(topBin(Measure.Steps, 10_000, 0), histogram.topBin)
    }

    @Test
    fun `counts synced records`() {
        val record = workoutRow(startedAt).copy(source = WorkoutSource.RECORD)

        assertEquals(1, histogramOf(listOf(record)).bins.sumOf(Bin::numberOfWorkouts))
    }

    @Test
    fun `finds the most common bin, the one of the most on a tie`() {
        val mostCommonBin =
            histogramOf(workoutsLasting(listOf(5.minutes, 6.minutes, 31.minutes))).mostCommonBin
        val tieBin = histogramOf(workoutsLasting(listOf(5.minutes, 31.minutes))).mostCommonBin
        val topTieBin = histogramOf(workoutsLasting(listOf(5.minutes, 2.hours))).mostCommonBin

        assertEquals(0, mostCommonBin.start.value)
        assertEquals(1800, tieBin.start.value)
        assertIs<Bin.Top>(topTieBin)
    }

    @Test
    fun `takes the tallest bin of any period, its own included`() {
        val workouts = workoutsLasting(listOf(5.minutes, 6.minutes))
        val otherPeriod = workoutsLasting(listOf(5.minutes, 6.minutes, 7.minutes))

        val histogram =
            histogramOf(workouts, workoutsByPeriod = mapOf(Period.AllTime to otherPeriod))

        assertEquals(3, histogram.tallestBinOfAnyPeriod.numberOfWorkouts)
        assertEquals(2, histogramOf(workouts).tallestBinOfAnyPeriod.numberOfWorkouts)
    }

    @Test
    fun `refuses a range bin across two measures`() {
        assertFailsWith<IllegalArgumentException> {
            Bin.Range(Amount(Measure.Steps, 0), Amount(Measure.Distance, 805), 0)
        }
    }

    @Test
    fun `refuses bins of another measure than the histogram's`() {
        val stepsBin = topBin(Measure.Steps, 10_000, 0)

        assertFailsWith<IllegalArgumentException> {
            WorkoutLengthHistogram(Measure.Distance, emptyList(), stepsBin, stepsBin)
        }
    }

    @Test
    fun `refuses a tallest bin of another measure than the histogram's`() {
        val distanceBin = topBin(Measure.Distance, 8600, 0)
        val stepsBin = topBin(Measure.Steps, 10_000, 0)

        assertFailsWith<IllegalArgumentException> {
            WorkoutLengthHistogram(Measure.Distance, emptyList(), distanceBin, stepsBin)
        }
    }

    private fun rangeBin(measure: Measure, start: Long, end: Long, numberOfWorkouts: Int) =
        Bin.Range(Amount(measure, start), Amount(measure, end), numberOfWorkouts)

    private fun topBin(measure: Measure, start: Long, numberOfWorkouts: Int) =
        Bin.Top(Amount(measure, start), numberOfWorkouts)
}
