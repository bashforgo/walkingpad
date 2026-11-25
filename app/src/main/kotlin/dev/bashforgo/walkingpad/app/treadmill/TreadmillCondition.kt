package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.lib.model.ErrorCode

/**
 * What the treadmill allows at a phased status. An [Error] goes over everything else; [Standby],
 * [ChildLocked] and [Calibrating] each allow only what ends them; [Normal] is the rest, where the
 * readouts and the belt controls apply. It's what the treadmill allows, not what a screen draws:
 * the treadmill screen draws each condition its own way.
 */
sealed interface TreadmillCondition {
    /** The treadmill reports [errorCode]; nothing to do but wait for it to clear. */
    data class Error(val errorCode: ErrorCode) : TreadmillCondition

    /** Powering it on is the only action. */
    data object Standby : TreadmillCondition

    /** The child lock is on; turning it off is the only action. */
    data object ChildLocked : TreadmillCondition

    /** The belt calibrates; stopping the calibration is the only action. */
    data object Calibrating : TreadmillCondition

    /**
     * No error, standby, child lock or calibration: the belt starts, stops and changes speed,
     * phase allowing.
     */
    data object Normal : TreadmillCondition
}
