package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.treadmill.TreadmillCondition
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.ErrorCode

/** What the treadmill screen shows: a view per [TreadmillCondition]. */
sealed interface TreadmillView {
    /** The button that powers it on, alone. */
    data object Standby : TreadmillView

    /** The button that turns the child lock off, alone. */
    data object ChildLocked : TreadmillView

    /** The button that stops the calibration, alone. */
    data object Calibrating : TreadmillView

    /** The error code notice of [errorCode], alone. */
    data class Error(val errorCode: ErrorCode) : TreadmillView

    /**
     * [TreadmillCondition.Normal]: the [readoutValues] and the belt controls, whatever the belt
     * does. [selectedSpeed] is the target speed, else the requested speed while the belt still
     * follows it. The readouts show as the stored [readoutLayout] lays them out, null until read.
     */
    data class Normal(
        val readoutValues: ReadoutValues,
        val startStopButtonState: StartStopButtonState,
        val canChangeSpeed: Boolean,
        val selectedSpeed: Speed?,
        val readoutLayout: ReadoutLayout?,
    ) : TreadmillView
}
