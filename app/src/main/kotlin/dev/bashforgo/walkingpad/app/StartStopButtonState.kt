package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.Status

/** What the start/stop button shows, and what a press on it does. */
sealed interface StartStopButtonState {
    data object Start : StartStopButtonState

    data object Stop : StartStopButtonState

    data class Countdown(val numberOfSecondsToStart: Int) : StartStopButtonState

    /** The belt slows down after a stop, still running. */
    data object RampingDown : StartStopButtonState

    /** A press does nothing, as in auto mode with the belt still. */
    data object Unavailable : StartStopButtonState

    /** Whether the belt is starting or stopping: no press until it's done. */
    val isBusy: Boolean get() = this is Countdown || this == RampingDown

    companion object {
        fun fromPhase(phase: Phase, status: Status): StartStopButtonState = when {
            phase is Phase.Countdown -> Countdown(phase.numberOfSecondsToStart)
            phase == Phase.RampingDown -> RampingDown
            phase == Phase.Running -> Stop
            status.canStart -> Start
            else -> Unavailable
        }
    }
}
