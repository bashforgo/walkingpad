package dev.bashforgo.walkingpad.lib.legacy

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.WritableProperty
import dev.bashforgo.walkingpad.lib.extensions.fromBoolean
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.StartupType
import dev.bashforgo.walkingpad.lib.model.UnitSystem

/**
 * A setting written with the legacy parameter command (`A6`), as a [T]. Meant only for
 * devices with protocolVersion below 20, and for max speed only for devices that report no
 * handrail; the others get [WritableProperty] writes. The treadmill still
 * applies it. The entries are in the companion object, e.g. [LegacyParameter.UNIT_SYSTEM].
 * Unchecked: each one only refuses values that have no code.
 */
public class LegacyParameter<T> private constructor(
    /** The entry's name, e.g. `UNIT_SYSTEM`. */
    public val name: String,
    internal val key: Byte,
    internal val encode: (T) -> UInt
) {
    override fun toString(): String = name

    public companion object {
        /**
         * Top speed, 0 to 25.5 km/h; the same setting as [Property.MAX_SPEED]. With the handrail
         * up, the treadmill caps belt speeds there.
         */
        public val MAX_SPEED: LegacyParameter<Speed> =
            LegacyParameter("MAX_SPEED", 0x03, Speed::toCode)

        /** The speed the belt ramps to when it starts, 0 to 25.5 km/h. */
        public val STARTUP_SPEED: LegacyParameter<Speed> =
            LegacyParameter("STARTUP_SPEED", 0x04, Speed::toCode)

        /** How the belt is started; [StartupType.WRITABLE] only. */
        public val STARTUP_TYPE: LegacyParameter<StartupType> =
            LegacyParameter("STARTUP_TYPE", 0x05, StartupType::writableCode)

        /** How strongly the belt follows the user in [Mode.AUTO]; [Sensitivity.WRITABLE] only. */
        public val SENSITIVITY: LegacyParameter<Sensitivity> =
            LegacyParameter("SENSITIVITY", 0x06, Sensitivity::writableCode)

        /**
         * The readouts shown on the console, at least one. None
         * is refused: it's untried, and the treadmill keeps it after a power cycle.
         */
        public val PANEL: LegacyParameter<Set<PanelReadout>> = LegacyParameter("PANEL", 0x07) {
            require(it.isNotEmpty()) { "The panel needs at least one readout" }
            PanelReadout.toBitmask(it)
        }

        /** The units the console shows; [UnitSystem.WRITABLE] only. */
        public val UNIT_SYSTEM: LegacyParameter<UnitSystem> =
            LegacyParameter("UNIT_SYSTEM", 0x08, UnitSystem::writableCode)

        /** While it is on, the treadmill ignores the remote and the start/stop toggle. */
        public val CHILD_LOCK: LegacyParameter<Boolean> =
            LegacyParameter("CHILD_LOCK", 0x09, UInt::fromBoolean)
    }
}
