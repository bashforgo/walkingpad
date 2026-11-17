package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem

/**
 * The settings the treadmill reports for the legacy parameters read and for every legacy
 * parameter it is given. Only the library makes these ([legacyParameters]), so what they hold came
 * from the treadmill.
 */
@ConsistentCopyVisibility
public data class LegacyParameters internal constructor(
    /** The max speed setting, the same as `Property.MAXIMUM_SPEED`. */
    val maximumSpeed: Speed,
    /** The speed the belt ramps to when it starts. */
    val startupSpeed: Speed,
    val startupType: StartupType,
    /** How strongly the belt follows the user in [Mode.AUTO]; [Sensitivity.NONE] if unchanged. */
    val sensitivity: Sensitivity,
    /** The readouts shown on the panel. */
    val panel: Set<PanelReadout>,
    val isChildLockOn: Boolean,
    val unitSystem: UnitSystem,
    /** The max walking speed setting (handrail down), as `Property.MAXIMUM_WALKING_SPEED`. */
    val maximumWalkingSpeed: Speed,
)
