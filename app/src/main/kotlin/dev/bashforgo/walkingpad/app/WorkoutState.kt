package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Duration
import kotlin.time.Instant

/**
 * The treadmill's current [workout], folded from what [TreadmillState] folds: every status,
 * property poll and link change. Correct for a workout seen from its start; best effort for one
 * picked up mid-walk, or after a link change or a restart.
 */
sealed interface WorkoutState {
    val workout: Workout?

    /** This state after [status], received at [at]; [previousStatus] is the one before it. */
    fun after(previousStatus: Status?, status: Status, at: Instant): WorkoutState

    /** This state after a property poll that returned [propertyValues]; [status] is the latest. */
    fun after(propertyValues: PropertyValues, status: Status?): WorkoutState

    /** This state after the link changed: what comes next may be an unseen new walk. */
    fun afterLinkChange(): WorkoutState

    /**
     * No workout on the counters. [idleRecordId] is the record ID meanwhile, the power-on value,
     * so it's never taken for a workout's; null until polled.
     */
    data class None(val idleRecordId: Instant?) : WorkoutState {
        override val workout: Workout? get() = null

        /** [Confirmed] once the counters are above 0, also those of a walk picked up. */
        override fun after(previousStatus: Status?, status: Status, at: Instant): WorkoutState {
            val counted = withRightSteps(previousStatus, status)
            return if (counted.hasWorkout) {
                Confirmed(Workout.fromStatus(counted, at), idleRecordId)
            } else {
                this
            }
        }

        /**
         * The polled record ID becomes [idleRecordId], but only while [status] is idle: the new
         * workout's can come once the belt starts, before the counters rise.
         */
        override fun after(propertyValues: PropertyValues, status: Status?): WorkoutState {
            val recordId = propertyValues[Property.RECORD_ID]
            val isIdle = status?.isIdle ?: false
            return if (recordId != null && isIdle) None(recordId) else this
        }

        /** Unchanged. */
        override fun afterLinkChange(): WorkoutState = this
    }

    /** [workout] is the one on the counters. */
    data class Confirmed(override val workout: Workout, val idleRecordId: Instant?) :
        WorkoutState {
        /**
         * Through [None] once the time drops or nothing is on the counters, where [status] may
         * start the next workout; else [workout] counted on.
         */
        override fun after(previousStatus: Status?, status: Status, at: Instant): WorkoutState {
            val counted = withRightSteps(previousStatus, status)
            return if (workout.hasEndedAt(counted)) {
                None(idleRecordId).after(previousStatus, status, at)
            } else {
                Confirmed(workout.after(counted, at), idleRecordId)
            }
        }

        /** [workout] with the poll's calories and record ID ([Workout.after]). */
        override fun after(propertyValues: PropertyValues, status: Status?): WorkoutState =
            Confirmed(workout.after(propertyValues, idleRecordId), idleRecordId)

        /** [Unconfirmed], holding [workout]. */
        override fun afterLinkChange(): WorkoutState =
            Unconfirmed(workout, latest = null, numberOfPropertyPolls = 0)
    }

    /**
     * After a link change or a restart: the counters may be an unseen new walk's, whose time is
     * higher. Holds [workout] as last confirmed and [latest], the workout the counters show since,
     * until a record ID tells them apart.
     */
    data class Unconfirmed(
        override val workout: Workout,
        val latest: Workout?,
        val numberOfPropertyPolls: Int,
    ) : WorkoutState {
        /**
         * Through [None] once the time drops or nothing is on the counters, ending [workout] as
         * held, where [status] may start the next workout; else [latest] counted on.
         */
        override fun after(previousStatus: Status?, status: Status, at: Instant): WorkoutState {
            val counted = withRightSteps(previousStatus, status)
            return when {
                (latest ?: workout).hasEndedAt(counted) ->
                    None(idleRecordId = null).after(previousStatus, status, at)

                latest == null -> copy(latest = Workout.fromStatus(counted, at))

                else -> copy(latest = latest.after(counted, at))
            }
        }

        /**
         * [Confirmed] as [workout] counted on by [latest] when [workout] has no record ID, the
         * poll has the same one, or none has come in [MAX_NUMBER_OF_POLLS_WITHOUT_RECORD_ID]
         * polls. [Confirmed] as [latest], ending [workout] as held, when the poll has a later one:
         * the treadmill never changes the record ID of a workout on the counters. Else waits, also
         * while no status has come yet.
         */
        override fun after(propertyValues: PropertyValues, status: Status?): WorkoutState {
            val recordId = workout.recordId
            val polledRecordId = propertyValues[Property.RECORD_ID]
            val numberOfPropertyPolls = numberOfPropertyPolls + 1
            val hasWaitedEnough = numberOfPropertyPolls >= MAX_NUMBER_OF_POLLS_WITHOUT_RECORD_ID
            return when {
                latest == null -> copy(numberOfPropertyPolls = numberOfPropertyPolls)

                recordId == null || polledRecordId == recordId || hasWaitedEnough -> Confirmed(
                    workout.continuedBy(latest).after(propertyValues, idleRecordId = null),
                    idleRecordId = null,
                )

                (polledRecordId ?: Instant.DISTANT_PAST) > recordId ->
                    Confirmed(
                        latest.after(propertyValues, idleRecordId = null),
                        idleRecordId = null,
                    )

                else -> copy(numberOfPropertyPolls = numberOfPropertyPolls)
            }
        }

        /** Unchanged. */
        override fun afterLinkChange(): WorkoutState = this
    }
}

/**
 * A workout as the treadmill counts it, from the belt's start to its counters' reset, pauses
 * included. [startedAt] and [lastCountedAt] (the end time: the last status where [time] rose)
 * are the phone's clock; [recordId], the treadmill's key for it, is the treadmill's, null until
 * polled. [calories] are best effort: null until the treadmill reports them, kept while it doesn't.
 */
data class Workout(
    val startedAt: Instant,
    val recordId: Instant?,
    val time: Duration,
    val distance: Distance,
    val numberOfSteps: UInt,
    val calories: Energy?,
    val lastCountedAt: Instant,
) {
    /** Whether [status] ends this: its time dropped, or nothing is on the counters. */
    fun hasEndedAt(status: Status): Boolean = status.time < time || !status.hasWorkout

    /** This, counted on by [status] at [at]. */
    fun after(status: Status, at: Instant): Workout = copy(
        time = status.time,
        distance = status.distance,
        numberOfSteps = status.numberOfSteps,
        lastCountedAt = if (status.time > time) at else lastCountedAt,
    )

    /**
     * This, with [propertyValues]' record ID if later than both [recordId] and [idleRecordId]: the
     * power-on value comes before any workout's and may be polled first, so the workout's replaces
     * it, and it never comes back. And with its calories, unless it has another record ID: going to
     * standby, the poll has the power-on one and calories 0 before the status zeroes.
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
        val polledCalories = propertyValues[Property.CALORIES].takeIf { isThisWorkouts }
        return copy(recordId = recordId, calories = polledCalories ?: calories)
    }

    /** This, counted on by [latest], the same walk seen later. */
    fun continuedBy(latest: Workout): Workout = copy(
        time = latest.time,
        distance = latest.distance,
        numberOfSteps = latest.numberOfSteps,
        calories = latest.calories ?: calories,
        lastCountedAt = if (latest.time > time) latest.lastCountedAt else lastCountedAt,
    )

    companion object {
        /** The workout on the counters at [status], first seen at [at]. */
        fun fromStatus(status: Status, at: Instant): Workout = Workout(
            startedAt = at - status.time,
            recordId = null,
            time = status.time,
            distance = status.distance,
            numberOfSteps = status.numberOfSteps,
            calories = null,
            lastCountedAt = at,
        )
    }
}

/**
 * Property polls [WorkoutState.Unconfirmed] waits for a record ID before taking the same walk.
 */
internal const val MAX_NUMBER_OF_POLLS_WITHOUT_RECORD_ID = 5

/**
 * The first status running after a countdown often carries a wrong step count, also from counters
 * 0; the countdown's is right. Every decision takes the status with it.
 */
private fun withRightSteps(previousStatus: Status?, status: Status): Status {
    val countdownStatus = previousStatus?.takeIf { previous -> previous.beltState.isCountdown }
    val isFirstRun = status.beltState == BeltState.RUNNING && countdownStatus != null
    return if (isFirstRun) status.copy(numberOfSteps = countdownStatus.numberOfSteps) else status
}
