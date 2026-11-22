package dev.bashforgo.walkingpad.app.statistics

import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import kotlin.time.Duration
import kotlin.time.DurationUnit

/**
 * What the metrics read: workouts' totals, a period's ([PeriodSummary]) or one workout's
 * ([SegmentedWorkout]), and the rates from them, so a longer workout weighs more.
 */
interface Totals {
    val numberOfWorkouts: Int
    val distance: Distance
    val duration: Duration
    val numberOfSteps: UInt

    /** Best effort: the treadmill reports them only sometimes, and a workout without adds none. */
    val calories: Energy

    /** Null where it isn't known: a workout with no snapshots. */
    val pausedDuration: Duration?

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
}
