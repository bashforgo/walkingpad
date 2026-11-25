package dev.bashforgo.walkingpad.app.treadmill

import dev.bashforgo.walkingpad.app.treadmill.extensions.hasError
import dev.bashforgo.walkingpad.lib.model.Status

/**
 * A [status] with the [phase] it put the belt in, folded from it and the ones before: one
 * means little without the other, so they travel together.
 */
data class PhasedStatus(val phase: Phase, val status: Status) {
    /** What the treadmill allows: an error over everything else, else what the [phase] allows. */
    val condition: TreadmillCondition
        get() = when {
            status.hasError -> TreadmillCondition.Error(status.errorCode)
            phase == Phase.Standby -> TreadmillCondition.Standby
            phase == Phase.ChildLocked -> TreadmillCondition.ChildLocked
            phase == Phase.Calibrating -> TreadmillCondition.Calibrating
            else -> TreadmillCondition.Normal
        }
}
