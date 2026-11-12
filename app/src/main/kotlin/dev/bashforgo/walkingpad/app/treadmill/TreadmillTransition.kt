package dev.bashforgo.walkingpad.app.treadmill

/**
 * [input] took the state from [previous] to [current]. They are equal when it changed nothing, as
 * a pause's statuses do.
 */
data class TreadmillTransition(
    val input: TreadmillInput,
    val previous: TreadmillState,
    val current: TreadmillState,
)
