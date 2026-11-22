package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.history.database.Workout
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import kotlin.time.Duration

/** A period's workouts, summed. */
@ConsistentCopyVisibility
data class PeriodSummary private constructor(
    override val numberOfWorkouts: Int,
    override val distance: Distance,
    override val duration: Duration,
    override val numberOfSteps: UInt,
    override val calories: Energy,
    /**
     * Each workout's span less its duration, at least 0. Short by about 0.5 % of the duration,
     * as the duration counter runs that much fast; nothing for a synced record. What follows the
     * last count, until the treadmill times out, is outside the span.
     */
    override val pausedDuration: Duration,
) : Totals {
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
