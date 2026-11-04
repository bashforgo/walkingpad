package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed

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
         * [Phase.Running]. [selectedSpeed] goes to [TreadmillView.Awake].
         */
        fun fromTreadmillState(
            treadmillState: TreadmillState,
            limits: Limits?,
            selectedSpeed: Speed?,
        ): TreadmillUiState {
            val status = treadmillState.status
            val phase = treadmillState.phase
            if (status == null || phase == null) return Unknown
            val propertyValues = treadmillState.propertyValues
            val treadmillView = when {
                status.errorCode != ErrorCode.NONE -> TreadmillView.Error(status.errorCode)

                phase == Phase.Standby -> TreadmillView.Standby

                phase == Phase.ChildLocked -> TreadmillView.ChildLocked

                phase == Phase.Calibrating -> TreadmillView.Calibrating

                else -> TreadmillView.Awake(
                    status,
                    calories = propertyValues?.get(Property.CALORIES),
                    voltage = propertyValues?.get(Property.VOLTAGE),
                    electricCurrent = propertyValues?.get(Property.ELECTRIC_CURRENT),
                    recordId = propertyValues?.get(Property.RECORD_ID),
                    startStopButtonState = StartStopButtonState.fromPhase(phase, status),
                    canChangeSpeed = phase == Phase.Running && limits != null && status.takesSpeed,
                    selectedSpeed = selectedSpeed,
                )
            }
            return if (treadmillState.isStale) LastSeen(treadmillView) else Live(treadmillView)
        }
    }
}
