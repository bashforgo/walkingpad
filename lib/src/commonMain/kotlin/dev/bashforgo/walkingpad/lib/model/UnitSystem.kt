package dev.bashforgo.walkingpad.lib.model

/**
 * The units the console shows. Only the console converts: the treadmill reports and takes speeds
 * and distances in metric either way.
 */
public enum class UnitSystem(internal val code: UInt?) {
    METRIC(0u),
    IMPERIAL(1u),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: UInt): UnitSystem = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
