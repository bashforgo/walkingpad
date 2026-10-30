package dev.bashforgo.walkingpad.treadmill

/**
 * A readout on the treadmill's console. [Property.PANEL] has one bit per readout; the bit order
 * is inferred.
 */
public enum class PanelReadout(internal val mask: Long) {
    TIME(0b00001),
    SPEED(0b00010),
    DISTANCE(0b00100),
    CALORIES(0b01000),
    STEPS(0b10000);

    internal companion object {
        // Unknown bits are ignored.
        fun fromBitmask(bitmask: Long): Set<PanelReadout> =
            entries.filter { bitmask and it.mask != 0L }.toSet()
    }
}
