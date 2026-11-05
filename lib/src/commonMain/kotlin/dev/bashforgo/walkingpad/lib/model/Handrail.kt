package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** Where the handrail is. */
public enum class Handrail(internal val codes: Set<UInt> = emptySet()) {
    /** Walking. */
    DOWN(0u),

    /** Running. */
    UP(1u),

    /** A code with no other entry. */
    UNKNOWN,

    ;

    constructor(code: UInt) : this(setOf(code))

    /** Whether the treadmill takes a write of [mode]: with the handrail up, not [Mode.AUTO]. */
    public fun canSetMode(mode: Mode): Boolean {
        val isAutoWithHandrailUp = this == UP && mode == Mode.AUTO
        return !isAutoWithHandrailUp
    }

    internal companion object {
        fun fromCode(code: UInt): Handrail = entryOf(code, UNKNOWN, Handrail::codes)

        fun fromBytes(bytes: List<Byte>): Handrail = fromCode(UInt.fromBytes(bytes))
    }
}
