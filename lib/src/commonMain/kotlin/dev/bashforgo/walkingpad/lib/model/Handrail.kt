package dev.bashforgo.walkingpad.lib.model

/** Where the handrail is. */
public enum class Handrail(internal val codes: Set<UInt> = emptySet()) {
    /** Walking. */
    DOWN(0u),

    /** Running. */
    UP(1u),

    /** A code with no other entry. */
    UNKNOWN;

    constructor(code: UInt) : this(setOf(code))

    internal companion object {
        fun fromCode(code: UInt): Handrail = entryOf(code, UNKNOWN, Handrail::codes)
    }
}
