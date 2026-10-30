package dev.bashforgo.walkingpad.lib.model

/** How strongly the belt follows the user in [Mode.AUTO]. */
public enum class Sensitivity(internal val code: UInt?) {
    /** Code 0. */
    NONE(0u),
    HIGH(1u),
    MEDIUM(2u),
    LOW(3u),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: UInt): Sensitivity = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
