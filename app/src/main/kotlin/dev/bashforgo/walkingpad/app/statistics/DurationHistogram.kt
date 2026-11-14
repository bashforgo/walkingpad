package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Workout
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * How long workouts last by their duration counter: in [rangeBins] of 15 min from 0 up to 2 h,
 * then in [cooldownBin], the ones that reached 2 h.
 */
data class DurationHistogram(val rangeBins: List<Bin.Range>, val cooldownBin: Bin.Cooldown) {
    /** Every bin, shortest first. */
    val bins: List<Bin> get() = rangeBins + cooldownBin

    /** The bin with the most workouts, the shortest on a tie. */
    val mostCommonBin: Bin get() = bins.maxBy(Bin::numberOfWorkouts)

    /** A bin of workouts by their duration counter, from [start]. */
    sealed interface Bin {
        val start: Duration
        val numberOfWorkouts: Int

        /** The workouts from [start] to just under [end]. */
        data class Range(
            override val start: Duration,
            val end: Duration,
            override val numberOfWorkouts: Int,
        ) : Bin

        /**
         * The workouts that reached [start]: the duration counter stops a few seconds past it,
         * and the cooldown follows.
         */
        data class Cooldown(override val start: Duration, override val numberOfWorkouts: Int) : Bin
    }

    companion object {
        private val BIN_WIDTH = 15.minutes
        private val COOLDOWN_WORKOUT_DURATION = 2.hours
        private val NUMBER_OF_RANGE_BINS = (COOLDOWN_WORKOUT_DURATION / BIN_WIDTH).toInt()

        fun of(workouts: List<Workout>): DurationHistogram {
            val durations = workouts.map(Workout::duration)
            val rangeBins = List(NUMBER_OF_RANGE_BINS) { index ->
                val start = BIN_WIDTH * index
                val end = start + BIN_WIDTH
                Bin.Range(start, end, durations.count { duration -> duration in start..<end })
            }
            val numberOfCooldownWorkouts = durations.count { duration ->
                duration >= COOLDOWN_WORKOUT_DURATION
            }
            return DurationHistogram(
                rangeBins,
                Bin.Cooldown(COOLDOWN_WORKOUT_DURATION, numberOfCooldownWorkouts),
            )
        }
    }
}
