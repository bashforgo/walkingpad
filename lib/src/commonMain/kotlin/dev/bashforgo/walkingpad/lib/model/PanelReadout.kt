package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/**
 * A readout on the treadmill's console. [Property.PANEL] has one bit per readout, in the order
 * below. Another known order swaps distance with speed and steps with calories; the firmware
 * doesn't follow that.
 */
public enum class PanelReadout(internal val mask: UInt) {
    TIME(0b00001u),
    DISTANCE(0b00010u),
    SPEED(0b00100u),
    STEPS(0b01000u),
    CALORIES(0b10000u),
    ;

    internal companion object {
        // Unknown bits are ignored.
        fun fromBitmask(bitmask: UInt): Set<PanelReadout> =
            entries.filter { readout -> bitmask and readout.mask != 0u }.toSet()

        fun fromByte(byte: Byte): Set<PanelReadout> = fromBitmask(UInt.fromByte(byte))

        fun fromBytes(bytes: List<Byte>): Set<PanelReadout> = fromBitmask(UInt.fromBytes(bytes))

        fun toBitmask(readouts: Set<PanelReadout>): UInt =
            readouts.fold(0u) { bitmask, readout -> bitmask or readout.mask }

        fun toWritableBitmask(readouts: Set<PanelReadout>): UInt {
            require(readouts.isNotEmpty()) { "The panel needs at least one readout" }
            return toBitmask(readouts)
        }
    }
}
