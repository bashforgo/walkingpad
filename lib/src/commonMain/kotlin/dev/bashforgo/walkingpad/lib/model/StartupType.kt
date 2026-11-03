package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** How the belt is started. */
public enum class StartupType(internal val codes: Set<UInt> = emptySet()) {
    /** With the remote or the app. */
    REMOTE_CONTROL(0u),

    /** By stepping on the belt. */
    INTELLIGENT(1u),

    /** A code with no other entry. */
    UNKNOWN,

    ;

    constructor(code: UInt) : this(setOf(code))

    /** This entry's code; fails if it isn't in [WRITABLE]. */
    internal fun writableCode(): UInt = writableCodeOf(this, WRITABLE, StartupType::codes)

    public companion object {
        /** The startup types the treadmill can be set to. */
        public val WRITABLE: Set<StartupType> = setOf(REMOTE_CONTROL, INTELLIGENT)

        internal fun fromCode(code: UInt): StartupType = entryOf(code, UNKNOWN, StartupType::codes)

        internal fun fromByte(byte: Byte): StartupType = fromCode(UInt.fromByte(byte))

        internal fun fromBytes(bytes: List<Byte>): StartupType = fromCode(UInt.fromBytes(bytes))
    }
}
