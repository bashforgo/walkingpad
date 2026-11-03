package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** How the belt speed is controlled. */
public enum class Mode(internal val codes: Set<UInt> = emptySet()) {
    /** The belt follows the user's position on it. */
    AUTO(0u),

    /** The belt runs at the speed it's given. */
    MANUAL(1u),

    /** Soft powered off; see `BeltState.STANDBY`. */
    STANDBY(2u),

    /** Meaning unknown. */
    NEWER(3u),

    /** While the belt calibrates. */
    CALIBRATION(4u),

    /**
     * While the child lock is on. The treadmill ignores the remote and the
     * start/stop toggle.
     */
    CHILD_LOCK(5u),

    /** A code with no other entry. */
    UNKNOWN,

    ;

    constructor(code: UInt) : this(setOf(code))

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt = writableCodeOf(this, WRITABLE, Mode::codes)

    public companion object {
        /** The modes the treadmill can be set to. */
        public val WRITABLE: Set<Mode> = setOf(AUTO, MANUAL, STANDBY)

        internal fun fromCode(code: UInt): Mode = entryOf(code, UNKNOWN, Mode::codes)

        internal fun fromByte(byte: Byte): Mode = fromCode(UInt.fromByte(byte))

        internal fun fromBytes(bytes: List<Byte>): Mode = fromCode(UInt.fromBytes(bytes))
    }
}
