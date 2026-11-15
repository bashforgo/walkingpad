package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.extensions.canTakeSpeed
import dev.bashforgo.walkingpad.app.treadmill.extensions.hasError
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.Energy
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/** What the treadmill is doing, as the main screen shows it, and whether that's current. */
sealed interface TreadmillUiState {
    /** No status yet. */
    data object Unknown : TreadmillUiState

    /** Current: the controls work. */
    data class Live(val treadmillView: TreadmillView) : TreadmillUiState

    /** What was last seen before the link went down: dimmed, the controls off. */
    data class LastSeen(val treadmillView: TreadmillView) : TreadmillUiState

    companion object {
        /**
         * From [treadmillState], [LastSeen] while it's stale. An error shows
         * over everything else. The speed changes only while
         * [Phase.Running]. [selectedSpeed] goes to [TreadmillView.Normal], which carries the
         * status's readouts as the app's values.
         */
        fun fromTreadmillState(
            treadmillState: TreadmillState,
            limits: Limits?,
            selectedSpeed: TreadmillSpeed?,
        ): TreadmillUiState {
            val status = treadmillState.status
            val phase = treadmillState.phase
            if (status == null || phase == null) return Unknown
            val propertyValues = treadmillState.propertyValues
            val isSpeedChangeable = phase == Phase.Running && limits != null && status.canTakeSpeed
            val treadmillView = when {
                status.hasError -> TreadmillView.Error(status.errorCode)

                phase == Phase.Standby -> TreadmillView.Standby

                phase == Phase.ChildLocked -> TreadmillView.ChildLocked

                phase == Phase.Calibrating -> TreadmillView.Calibrating

                else -> TreadmillView.Normal(
                    Speed.fromTreadmillSpeed(status.speed),
                    status.duration,
                    Distance.fromTreadmillDistance(status.distance),
                    status.numberOfSteps,
                    calories = propertyValues?.get(Property.CALORIES)
                        ?.let(Energy::fromTreadmillEnergy),
                    startStopButtonState = StartStopButtonState.fromPhaseAndStatus(phase, status),
                    canChangeSpeed = isSpeedChangeable,
                    selectedSpeed = selectedSpeed?.let(Speed::fromTreadmillSpeed),
                    unitSystem = treadmillState.unitSystem,
                    workoutClock = treadmillState.workoutClock,
                )
            }
            return if (treadmillState.isStale) LastSeen(treadmillView) else Live(treadmillView)
        }
    }
}
