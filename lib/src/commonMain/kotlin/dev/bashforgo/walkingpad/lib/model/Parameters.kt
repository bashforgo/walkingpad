package dev.bashforgo.walkingpad.lib.model

/**
 * The settings the treadmill reports in reply to the parameters query and to every parameter it
 * is given. Only the library makes these (`Connection.parameters()`), so what they hold came from
 * the treadmill.
 */
@ConsistentCopyVisibility
public data class Parameters internal constructor(
    /** Top speed, the same as `Property.MAX_SPEED`. */
    val maxSpeed: Speed,
    /** The speed the belt ramps to when it starts. */
    val startupSpeed: Speed,
    val startupType: StartupType,
    /** How strongly the belt follows the user in [Mode.AUTO]; [Sensitivity.NONE] if unchanged. */
    val sensitivity: Sensitivity,
    /** The readouts shown on the console. */
    val panel: Set<PanelReadout>,
    val childLock: Boolean,
    val unitSystem: UnitSystem,
    /** Top walking speed (handrail down). */
    val maxWalkingSpeed: Speed,
)
