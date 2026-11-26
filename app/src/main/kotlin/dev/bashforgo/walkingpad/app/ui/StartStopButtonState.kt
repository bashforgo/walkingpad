package dev.bashforgo.walkingpad.app.ui

import androidx.annotation.StringRes
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.PhasedStatus

/**
 * What a press on the start/stop button does, and what it tells accessibility services; also the
 * notification's Start or Stop action, and the label above the belt controls.
 */
sealed interface StartStopButtonState {
    data object Start : StartStopButtonState

    data object Stop : StartStopButtonState

    data class Countdown(val numberOfSecondsToStart: Int) : StartStopButtonState

    /** The belt slows down after a stop, still running. */
    data object RampingDown : StartStopButtonState

    /** The cooldown after a long workout: neither start nor standby until it ends. */
    data object Cooldown : StartStopButtonState

    /** The safety pin is out: no press until it's back in. */
    data object SafetyPinOut : StartStopButtonState

    /** A press does nothing, as in auto mode with the belt still. */
    data object Unavailable : StartStopButtonState

    /**
     * Whether it takes a press, a tap or the long press for standby: not while the belt starts,
     * stops or cools down, nor while the safety pin is out.
     */
    val canPress: Boolean get() = this in setOf(Start, Stop, Unavailable)

    /**
     * The label above the belt controls, for why the button takes no press where nothing else on
     * the treadmill screen says it: the cooldown and the safety pin out.
     */
    @get:StringRes
    val labelStringId: Int?
        get() = when (this) {
            Cooldown -> R.string.treadmill_cooldown
            SafetyPinOut -> R.string.treadmill_safety_pin_out
            Start, Stop, is Countdown, RampingDown, Unavailable -> null
        }

    companion object {
        /** What the button shows at [phasedStatus]'s phase; its status tells if it can start. */
        fun fromPhasedStatus(phasedStatus: PhasedStatus): StartStopButtonState {
            val phase = phasedStatus.phase
            return when {
                phase is Phase.Countdown -> Countdown(phase.numberOfSecondsToStart)
                phase == Phase.RampingDown -> RampingDown
                phase == Phase.Cooldown -> Cooldown
                phase == Phase.SafetyPinOut -> SafetyPinOut
                phase == Phase.Running -> Stop
                phasedStatus.status.canStart -> Start
                else -> Unavailable
            }
        }
    }
}
