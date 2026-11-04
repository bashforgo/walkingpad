package dev.bashforgo.walkingpad.app

import dev.bashforgo.walkingpad.lib.model.Energy
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.Status
import kotlin.time.Instant

/** What the treadmill shows. */
sealed interface TreadmillView {
    /** Soft powered off; waking it is the only action. */
    data object Standby : TreadmillView

    /** The child lock is on; turning it off is the only action. */
    data object ChildLocked : TreadmillView

    /** The belt calibrates; stopping the calibration is the only action. */
    data object Calibrating : TreadmillView

    /** The treadmill reports an error, [errorCode]; nothing to do but show it. */
    data class Error(val errorCode: ErrorCode) : TreadmillView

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
        val startStopButtonState: StartStopButtonState,
        val canChangeSpeed: Boolean,
        val selectedSpeed: Speed?,
    ) : TreadmillView
}
