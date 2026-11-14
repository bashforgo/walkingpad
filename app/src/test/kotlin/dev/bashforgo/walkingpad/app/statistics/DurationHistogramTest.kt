package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.WorkoutSource
import dev.bashforgo.walkingpad.app.statistics.DurationHistogram.Bin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class DurationHistogramTest {
    private val startedAt = Instant.parse("2026-11-14T12:00:00Z")

    private fun histogramOf(durations: List<Duration>) = DurationHistogram.of(
        durations.map { duration -> workoutRow(startedAt, duration = duration) },
    )

    @Test
    fun `bins every 15 min up to 2 h, then the cooldown`() {
        val histogram = histogramOf(emptyList())

        assertEquals(Bin.Range(0.minutes, 15.minutes, 0), histogram.bins.first())
        assertEquals(Bin.Range(105.minutes, 2.hours, 0), histogram.rangeBins.last())
        assertEquals(Bin.Cooldown(2.hours, 0), histogram.bins.last())
    }

    @Test
    fun `bins each workout by its 15 min, starts included`() {
        val durations = listOf(0.seconds, 14.minutes + 59.seconds, 15.minutes, 44.minutes)

        val numbersOfWorkouts = histogramOf(durations).bins.map(Bin::numberOfWorkouts)

        assertEquals(listOf(2, 1, 1, 0, 0, 0, 0, 0, 0), numbersOfWorkouts)
    }

    @Test
    fun `puts workouts of 2 h or more in the cooldown bin, and just under in the one before`() {
        val histogram = histogramOf(listOf(2.hours - 1.seconds, 2.hours, 2.hours + 3.seconds))

        assertEquals(1, histogram.rangeBins.last().numberOfWorkouts)
        assertEquals(2, histogram.cooldownBin.numberOfWorkouts)
    }

    @Test
    fun `counts synced records`() {
        val record = workoutRow(startedAt).copy(source = WorkoutSource.RECORD)

        assertEquals(1, DurationHistogram.of(listOf(record)).bins.sumOf(Bin::numberOfWorkouts))
    }

    @Test
    fun `finds the most common bin, the shortest on a tie`() {
        val mostCommon = histogramOf(listOf(10.minutes, 31.minutes, 32.minutes)).mostCommonBin
        val tie = histogramOf(listOf(10.minutes, 31.minutes)).mostCommonBin

        assertEquals(30.minutes, mostCommon.start)
        assertEquals(0.minutes, tie.start)
    }
}
