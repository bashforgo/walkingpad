package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** A button on the treadmill's remote. */
public enum class RemoteKey(internal val codes: Set<UInt> = emptySet()) {
    NONE(0x00u),
    MODE(0x01u),
    UP(0x02u),
    STOP(0x03u),
    DOWN(0x04u),
    LONG_PRESS_MODE(0x81u),

    /** Not a remote button: the status shows it after starting the belt calibration. */
    CALIBRATION(0x11u),

    /** A code with no other entry. */
    UNKNOWN,

    ;

    constructor(code: UInt) : this(setOf(code))

    internal companion object {
        fun fromCode(code: UInt): RemoteKey = entryOf(code, UNKNOWN, RemoteKey::codes)

        fun fromByte(byte: Byte): RemoteKey = fromCode(UInt.fromByte(byte))

        fun fromBytes(bytes: List<Byte>): RemoteKey = fromCode(UInt.fromBytes(bytes))
    }
}
