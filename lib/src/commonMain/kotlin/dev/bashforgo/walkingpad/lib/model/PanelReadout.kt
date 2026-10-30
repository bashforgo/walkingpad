package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.Property

/**
 * A readout on the treadmill's console. [Property.PANEL] has one bit per readout; the bit order
 * is inferred.
 */
public enum class PanelReadout(internal val mask: UInt) {
    TIME(0b00001u),
    SPEED(0b00010u),
    DISTANCE(0b00100u),
    CALORIES(0b01000u),
    STEPS(0b10000u);

    internal companion object {
        // Unknown bits are ignored.
        fun fromBitmask(bitmask: UInt): Set<PanelReadout> =
            entries.filter { bitmask and it.mask != 0u }.toSet()
    }
}
