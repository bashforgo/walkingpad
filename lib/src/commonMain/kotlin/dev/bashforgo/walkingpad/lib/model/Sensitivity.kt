package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** How strongly the belt follows the user in [Mode.AUTO]. */
public enum class Sensitivity(internal val codes: Set<UInt> = emptySet()) {
    /** Code 0. */
    NONE(0u),
    HIGH(1u),
    MEDIUM(2u),
    LOW(3u),

    /** A code with no other entry. */
    UNKNOWN,

    ;

    constructor(code: UInt) : this(setOf(code))

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt = writableCodeOf(this, WRITABLE, Sensitivity::codes)

    public companion object {
        /** The sensitivities the treadmill can be set to. */
        public val WRITABLE: Set<Sensitivity> = setOf(HIGH, MEDIUM, LOW)

        internal fun fromCode(code: UInt): Sensitivity = entryOf(code, UNKNOWN, Sensitivity::codes)

        internal fun fromByte(byte: Byte): Sensitivity = fromCode(UInt.fromByte(byte))

        internal fun fromBytes(bytes: List<Byte>): Sensitivity = fromCode(UInt.fromBytes(bytes))
    }
}
