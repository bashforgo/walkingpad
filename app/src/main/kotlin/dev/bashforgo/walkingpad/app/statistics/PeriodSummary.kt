package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.Workout
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.time.Duration
import kotlin.time.DurationUnit

/**
 * A period's workouts, summed. The averages come from the sums, so a longer workout weighs
 * more.
 */
@ConsistentCopyVisibility
data class PeriodSummary private constructor(
    val numberOfWorkouts: Int,
    val distance: Distance,
    val duration: Duration,
    val numberOfSteps: UInt,
    /** Best effort: the treadmill reports them only sometimes, and a workout without adds none. */
    val calories: Energy,
    /**
     * Each workout's span less its duration, at least 0. Short by about 0.5 % of the duration,
     * as the duration counter runs that much fast; nothing for a synced record. What follows the
     * last count, until the treadmill times out, is outside the span.
     */
    val pausedDuration: Duration,
) {
    val averageSpeed: Speed? get() = averageSpeedOf(distance, duration)

    /** In meters, distance over steps; null with no steps. */
    val stepLength: Double?
        get() = if (numberOfSteps == 0u) {
            null
        } else {
            distance.meters.toDouble() / numberOfSteps.toDouble()
        }

    /** In steps per minute of duration; null with no duration. */
    val cadence: Double?
        get() = if (duration == Duration.ZERO) {
            null
        } else {
            numberOfSteps.toDouble() / duration.toDouble(DurationUnit.MINUTES)
        }

    companion object {
        fun fromWorkouts(workouts: List<Workout>): PeriodSummary = PeriodSummary(
            numberOfWorkouts = workouts.size,
            distance = Distance(workouts.sumOf { workout -> workout.distance.meters }),
            duration = workouts.map(Workout::duration).fold(Duration.ZERO, Duration::plus),
            numberOfSteps = workouts.sumOf(Workout::numberOfSteps),
            calories = Energy(workouts.mapNotNull(Workout::calories).sumOf(Energy::kcal)),
            pausedDuration = workouts.map(::pausedDurationOf).fold(Duration.ZERO, Duration::plus),
        )

        private fun pausedDurationOf(workout: Workout): Duration =
            (workout.lastCountedAt - workout.startedAt - workout.duration)
                .coerceAtLeast(Duration.ZERO)
    }
}
