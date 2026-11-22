package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.treadmill.extensions.hasWorkout
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * A workout as the treadmill counts it, from the belt's start to its counters' reset, pauses
 * included. [startedAt] and [lastCountedAt] (the end time: the last status where [duration] rose)
 * are the phone's clock; [recordId], the treadmill's key for it, is the treadmill's, null until
 * polled. [calories] are best effort: null until the treadmill reports them, kept while it doesn't.
 */
data class Workout(
    val startedAt: Instant,
    val recordId: Instant?,
    val duration: Duration,
    val distance: Distance,
    val numberOfSteps: UInt,
    val calories: Energy?,
    val lastCountedAt: Instant,
) {
    /** Whether [status] ends this: its duration dropped, or nothing is on the counters. */
    fun hasEndedAt(status: Status): Boolean = status.duration < duration || !status.hasWorkout

    /**
     * Whether [latest] may be this workout seen later, as [mergedWith] takes it: no counter of
     * [latest] dropped below this one's, as none drops inside a workout. A workout started since
     * with every counter at or above these passes too: only a recordId tells it apart.
     */
    fun canMergeWith(latest: Workout): Boolean {
        val isDurationAtOrAbove = latest.duration >= duration
        val isDistanceAtOrAbove = latest.distance.meters >= distance.meters
        val isNumberOfStepsAtOrAbove = latest.numberOfSteps >= numberOfSteps
        return isDurationAtOrAbove && isDistanceAtOrAbove && isNumberOfStepsAtOrAbove
    }

    /** This, counted on by [status] at [at]. */
    fun after(status: Status, at: Instant): Workout = copy(
        duration = status.duration,
        distance = Distance.fromTreadmillDistance(status.distance),
        numberOfSteps = status.numberOfSteps,
        lastCountedAt = if (status.duration > duration) at else lastCountedAt,
    )

    /**
     * This, with [propertyValues]' recordId if later than both [recordId] and [idleRecordId]: the
     * idle one comes before any workout's and may be polled first, so the workout's replaces
     * it, and it never comes back. And with its calories, unless it has another recordId: going to
     * standby, the poll has the idle one and calories 0 before the status zeroes.
     */
    fun after(propertyValues: PropertyValues, idleRecordId: Instant?): Workout {
        val polledRecordId = propertyValues[Property.RECORD_ID]
        val recordId = when {
            polledRecordId == null -> recordId
            polledRecordId <= (idleRecordId ?: Instant.DISTANT_PAST) -> recordId
            polledRecordId <= (recordId ?: Instant.DISTANT_PAST) -> recordId
            else -> polledRecordId
        }
        val isThisWorkouts = (polledRecordId ?: recordId) == recordId
        val polledCalories = propertyValues[Property.CALORIES]
            ?.let(Energy::fromTreadmillEnergy)
            ?.takeIf { isThisWorkouts }
        return copy(recordId = recordId, calories = polledCalories ?: calories)
    }

    /** This, counted on by [latest], the same workout seen later. */
    fun mergedWith(latest: Workout): Workout = copy(
        duration = latest.duration,
        distance = latest.distance,
        numberOfSteps = latest.numberOfSteps,
        calories = latest.calories ?: calories,
        lastCountedAt = if (latest.duration > duration) latest.lastCountedAt else lastCountedAt,
    )

    companion object {
        /** The workout on the counters at [status], first seen at [at]. */
        fun fromStatus(status: Status, at: Instant): Workout = Workout(
            startedAt = at - status.duration,
            recordId = null,
            duration = status.duration,
            distance = Distance.fromTreadmillDistance(status.distance),
            numberOfSteps = status.numberOfSteps,
            calories = null,
            lastCountedAt = at,
        )
    }
}

/** Whether the current workout is another: another start, or one starting or ending. */
val Consecutive<Workout?>.isNewWorkout: Boolean
    get() = current?.startedAt != previous?.startedAt
