package dev.bashforgo.walkingpad.treadmill

/** Where the handrail is. */
public enum class Handrail(internal val code: UInt?) {
    /** Walking. */
    DOWN(0u),

    /** Running. */
    UP(1u),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: UInt): Handrail = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
