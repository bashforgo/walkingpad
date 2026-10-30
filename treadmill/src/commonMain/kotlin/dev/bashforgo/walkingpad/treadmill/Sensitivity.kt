package dev.bashforgo.walkingpad.treadmill

/** How strongly the belt follows the user in [Mode.AUTO]. */
public enum class Sensitivity(internal val code: Int?) {
    /** Code 0. */
    NONE(0),
    HIGH(1),
    MEDIUM(2),
    LOW(3),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: Int): Sensitivity = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
