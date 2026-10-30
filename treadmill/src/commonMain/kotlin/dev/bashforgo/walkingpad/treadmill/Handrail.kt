package dev.bashforgo.walkingpad.treadmill

/** Where the handrail is. */
public enum class Handrail(internal val code: Int?) {
    /** Walking. */
    DOWN(0),

    /** Running. */
    UP(1),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: Int): Handrail = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
