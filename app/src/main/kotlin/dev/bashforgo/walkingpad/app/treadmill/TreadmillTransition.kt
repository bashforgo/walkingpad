package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.generic.Consecutive

/**
 * [input] took the state from [previous] to [current]. They are equal when it changed nothing, as
 * a pause's statuses do.
 */
data class TreadmillTransition(
    val input: TreadmillInput,
    val previous: TreadmillState,
    val current: TreadmillState,
) {
    /** The workout states of [previous] and [current]. */
    val workoutStates: Consecutive<WorkoutState>
        get() = Consecutive(previous.workoutState, current.workoutState)
}
