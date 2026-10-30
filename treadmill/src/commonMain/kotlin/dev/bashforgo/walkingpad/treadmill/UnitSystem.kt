package dev.bashforgo.walkingpad.treadmill

/** The units the console shows. */
public enum class UnitSystem(internal val code: UInt?) {
    METRIC(0u),
    IMPERIAL(1u),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: UInt): UnitSystem = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
