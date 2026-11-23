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
     * Each workout's pause segments' spans, by the phone's clock
     * ([SegmentedWorkouts.pausedDurationOf]); nothing for a synced record, which has no segments.
     */
    override val pausedDuration: Duration,
) : Totals {
    companion object {
        fun fromSegmentedWorkouts(segmentedWorkouts: SegmentedWorkouts): PeriodSummary {
            val workouts = segmentedWorkouts.workouts
            return PeriodSummary(
                numberOfWorkouts = workouts.size,
                distance = Distance(workouts.sumOf { workout -> workout.distance.meters }),
                duration = workouts.map(Workout::duration).fold(Duration.ZERO, Duration::plus),
                numberOfSteps = workouts.sumOf(Workout::numberOfSteps),
                calories = Energy(workouts.mapNotNull(Workout::calories).sumOf(Energy::kcal)),
                pausedDuration = workouts.map(segmentedWorkouts::pausedDurationOf)
                    .fold(Duration.ZERO, Duration::plus),
            )
        }
    }
}
