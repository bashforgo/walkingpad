package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/**
 * The units the console shows. Only the console converts: the treadmill reports and takes speeds
 * and distances in metric either way.
 */
public enum class UnitSystem(internal val codes: Set<UInt> = emptySet()) {
    METRIC(0u),
    IMPERIAL(1u),

    /** A code with no other entry. */
    UNKNOWN,

    ;

    constructor(code: UInt) : this(setOf(code))

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt = writableCodeOf(this, WRITABLE, UnitSystem::codes)

    public companion object {
        /** The unit systems the treadmill can be set to. */
        public val WRITABLE: Set<UnitSystem> = setOf(METRIC, IMPERIAL)

        internal fun fromCode(code: UInt): UnitSystem = entryOf(code, UNKNOWN, UnitSystem::codes)

        internal fun fromByte(byte: Byte): UnitSystem = fromCode(UInt.fromByte(byte))

        internal fun fromBytes(bytes: List<Byte>): UnitSystem = fromCode(UInt.fromBytes(bytes))
    }
}
