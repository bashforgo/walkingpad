package dev.bashforgo.walkingpad.app.ui

import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.PhasedStatus

/**
 * What the start/stop button shows, and what a press on it does; also the notification's Start or
 * Stop action.
 */
sealed interface StartStopButtonState {
    data object Start : StartStopButtonState

    data object Stop : StartStopButtonState

    data class Countdown(val numberOfSecondsToStart: Int) : StartStopButtonState

    /** The belt slows down after a stop, still running. */
    data object RampingDown : StartStopButtonState

    /** The cooldown after a long workout: neither start nor standby until it ends. */
    data object CoolingDown : StartStopButtonState

    /** The safety pin is out: no press until it's back in. */
    data object SafetyPinOut : StartStopButtonState

    /** A press does nothing, as in auto mode with the belt still. */
    data object Unavailable : StartStopButtonState

    /**
     * Whether it takes a press, a tap or the long press for standby: not while the belt starts,
     * stops or cools down, nor while the safety pin is out.
     */
    val canPress: Boolean get() = this in setOf(Start, Stop, Unavailable)

    companion object {
        /** What the button shows at [phasedStatus]'s phase; its status tells if it can start. */
        fun fromPhasedStatus(phasedStatus: PhasedStatus): StartStopButtonState {
            val phase = phasedStatus.phase
            return when {
                phase is Phase.Countdown -> Countdown(phase.numberOfSecondsToStart)
                phase == Phase.RampingDown -> RampingDown
                phase == Phase.Cooldown -> CoolingDown
                phase == Phase.SafetyPinOut -> SafetyPinOut
                phase == Phase.Running -> Stop
                phasedStatus.status.canStart -> Start
                else -> Unavailable
            }
        }
    }
}
