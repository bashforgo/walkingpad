package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Instant

/** What the treadmill is doing, as the main screen shows it, and whether that's current. */
sealed interface TreadmillUiState {
    /** No status yet. */
    data object Unknown : TreadmillUiState

    /** Current: the controls work. */
    data class Live(val belt: Belt) : TreadmillUiState

    /** What was last seen before the link went down: dimmed, the controls off. */
    data class LastSeen(val belt: Belt) : TreadmillUiState

    companion object {
        /**
         * From [treadmillState], [LastSeen] while it's stale. The speed changes only while
         * [Phase.Running]. [selectedSpeed] goes to [Belt.Awake].
         */
        fun fromTreadmillState(
            treadmillState: TreadmillState,
            limits: Limits?,
            selectedSpeed: Speed?,
        ): TreadmillUiState {
            val status = treadmillState.status
            val phase = treadmillState.phase
            if (status == null || phase == null) return Unknown
            val belt = if (phase == Phase.Standby) {
                Belt.Standby
            } else {
                val propertyValues = treadmillState.propertyValues
                Belt.Awake(
                    status,
                    calories = propertyValues?.get(Property.CALORIES),
                    voltage = propertyValues?.get(Property.VOLTAGE),
                    electricCurrent = propertyValues?.get(Property.ELECTRIC_CURRENT),
                    recordId = propertyValues?.get(Property.RECORD_ID),
                    startStop = StartStop.fromPhase(phase, status),
                    canChangeSpeed = phase == Phase.Running && limits != null && status.takesSpeed,
                    selectedSpeed = selectedSpeed,
                )
            }
            return if (treadmillState.isStale) LastSeen(belt) else Live(belt)
        }
    }
}

/** What the treadmill shows. */
sealed interface Belt {
    /** Soft powered off; waking it is the only action. */
    data object Standby : Belt

    /**
     * Awake. The polled properties are null until the treadmill reports them; [selectedSpeed] is
     * the speed a long press is moving, not sent yet, or else the last one sent while the belt
     * still follows it.
     */
    data class Awake(
        val status: Status,
        val calories: Energy?,
        val voltage: UInt?,
        val electricCurrent: UInt?,
        val recordId: Instant?,
        val startStop: StartStop,
        val canChangeSpeed: Boolean,
        val selectedSpeed: Speed?,
    ) : Belt
}

/** What the start/stop button shows, and what a press on it does. */
sealed interface StartStop {
    data object Start : StartStop

    data object Stop : StartStop

    data class Countdown(val numberOfSecondsToStart: Int) : StartStop

    /** The belt slows down after a stop, still running. */
    data object Stopping : StartStop

    /** A press does nothing, as in auto mode with the belt still. */
    data object Unavailable : StartStop

    /** Whether the belt is starting or stopping: no press until it's done. */
    val isBusy: Boolean get() = this is Countdown || this == Stopping

    companion object {
        fun fromPhase(phase: Phase, status: Status): StartStop = when {
            phase is Phase.Countdown -> Countdown(phase.numberOfSecondsToStart)
            phase == Phase.RampingDown -> Stopping
            phase == Phase.Running -> Stop
            status.canStart -> Start
            else -> Unavailable
        }
    }
}
