package dev.bashforgo.walkingpad.treadmill

/** The units the console shows. */
public enum class UnitSystem(internal val code: Int?) {
    METRIC(0),
    IMPERIAL(1),

    /** A code with no other entry. */
    UNKNOWN(null);

    internal companion object {
        fun fromCode(code: Int): UnitSystem = entries.firstOrNull { it.code == code } ?: UNKNOWN
    }
}
