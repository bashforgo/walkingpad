package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.generic.Consecutive
import dev.bashforgo.walkingpad.app.treadmill.extensions.hasWorkout
import dev.bashforgo.walkingpad.app.treadmill.extensions.isIdle
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.PropertyValues
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Instant

/**
 * The treadmill's current [workout], folded from what [TreadmillState] folds: every status,
 * property poll and link change. Correct for a workout seen from its start; best effort for one
 * picked up mid-workout, or after a link change or a restart.
 */
sealed interface WorkoutState {
    val workout: Workout?

    /** This state after the current of [statuses], received at [at]. */
    fun after(statuses: Consecutive<Status>, at: Instant): WorkoutState

    /** This state after a property poll that returned [propertyValues]; [status] is the latest. */
    fun after(propertyValues: PropertyValues, status: Status?): WorkoutState

    /** This state after the link changed: what comes next may be an unseen new workout. */
    fun afterLinkChange(): WorkoutState

    /**
     * No workout on the counters. [idleRecordId] is the recordId meanwhile, most likely the
     * time of the last power cycle, so it's never taken for a workout's; null until polled.
     */
    data class None(val idleRecordId: Instant?) : WorkoutState {
        override val workout: Workout? get() = null

        /** [Confirmed] once the counters are above 0, also those of a workout picked up. */
        override fun after(statuses: Consecutive<Status>, at: Instant): WorkoutState {
            val counted = ignoreWrongStepsQuirk(statuses)
            return if (counted.hasWorkout) {
                Confirmed(Workout.fromStatus(counted, at), idleRecordId)
            } else {
                this
            }
        }

        /**
         * The polled recordId becomes [idleRecordId], but only while [status] is idle: the new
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
         * Through [None] once the duration drops or nothing is on the counters, where the current
         * of [statuses] may start the next workout; else [workout] counted on.
         */
        override fun after(statuses: Consecutive<Status>, at: Instant): WorkoutState {
            val counted = ignoreWrongStepsQuirk(statuses)
            return if (workout.hasEndedAt(counted)) {
                None(idleRecordId).after(statuses, at)
            } else {
                Confirmed(workout.after(counted, at), idleRecordId)
            }
        }

        /** [workout] with the poll's calories and recordId ([Workout.after]). */
        override fun after(propertyValues: PropertyValues, status: Status?): WorkoutState =
            Confirmed(workout.after(propertyValues, idleRecordId), idleRecordId)

        /** [Unconfirmed], holding [workout]. */
        override fun afterLinkChange(): WorkoutState =
            Unconfirmed(workout, latest = null, numberOfPropertyPolls = 0)
    }

    /**
     * After a link change or a restart: the counters may be an unseen new workout's, whose duration
     * is higher. Holds [workout], the held workout, as last confirmed, and [latest], the workout
     * the counters show since, until a recordId, or the counters, tell them apart.
     */
    data class Unconfirmed(
        override val workout: Workout,
        val latest: Workout?,
        val numberOfPropertyPolls: Int,
    ) : WorkoutState {
        /**
         * Through [None] once the duration drops or nothing is on the counters, ending [workout] as
         * held, where the current of [statuses] may start the next workout; else [latest] counted
         * on.
         */
        override fun after(statuses: Consecutive<Status>, at: Instant): WorkoutState {
            val counted = ignoreWrongStepsQuirk(statuses)
            return when {
                // shortcut: a latest that ends before a decision leaves its snapshots in the held
                // workout's row (the fold cuts them at its totals); split first if ever seen.
                (latest ?: workout).hasEndedAt(counted) ->
                    None(idleRecordId = null).after(statuses, at)

                latest == null -> copy(latest = Workout.fromStatus(counted, at))

                else -> copy(latest = latest.after(counted, at))
            }
        }

        /**
         * Once a status has come, merges [workout] and [latest] when the poll has [workout]'s
         * recordId, and splits them when it has a later one: the treadmill never changes the
         * recordId of a workout on the counters. With neither, when [workout] has no recordId or
         * after [MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID] polls, merges them if [workout]
         * [Workout.canMergeWith] [latest], else splits them: a counter of [latest] below
         * [workout]'s is another workout's. Else waits.
         */
        override fun after(propertyValues: PropertyValues, status: Status?): WorkoutState {
            val recordId = workout.recordId
            val polledRecordId = propertyValues[Property.RECORD_ID]
            val numberOfPropertyPolls = numberOfPropertyPolls + 1
            val hasWaitedEnough = numberOfPropertyPolls >= MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID
            val hasSameRecordId = polledRecordId != null && polledRecordId == recordId
            val hasLaterRecordId =
                polledRecordId != null && recordId != null && polledRecordId > recordId

            /** No recordId to go on: the counters decide. */
            val isUpToCounters = recordId == null || hasWaitedEnough
            return when {
                latest == null -> copy(numberOfPropertyPolls = numberOfPropertyPolls)
                hasSameRecordId -> merge(latest, propertyValues)
                hasLaterRecordId -> split(latest, propertyValues)
                isUpToCounters && workout.canMergeWith(latest) -> merge(latest, propertyValues)
                isUpToCounters -> split(latest, propertyValues)
                else -> copy(numberOfPropertyPolls = numberOfPropertyPolls)
            }
        }

        /** [Confirmed] as [workout] counted on by [latest], with [propertyValues]. */
        private fun merge(latest: Workout, propertyValues: PropertyValues): WorkoutState =
            Confirmed(
                workout.mergedWith(latest).after(propertyValues, idleRecordId = null),
                idleRecordId = null,
            )

        /** [Confirmed] as [latest], with [propertyValues], ending [workout] as held. */
        private fun split(latest: Workout, propertyValues: PropertyValues): WorkoutState =
            Confirmed(latest.after(propertyValues, idleRecordId = null), idleRecordId = null)

        /** Unchanged. */
        override fun afterLinkChange(): WorkoutState = this
    }
}

/**
 * Property polls [WorkoutState.Unconfirmed] waits for a recordId before taking the same workout.
 */
internal const val MAXIMUM_NUMBER_OF_POLLS_WITHOUT_RECORD_ID = 5
