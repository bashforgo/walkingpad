package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** Energy burned. The treadmill sends energy in 0.01 kcal steps. */
@JvmInline
public value class Energy(public val kcal: Double) {
    override fun toString(): String = "$kcal kcal"

    internal companion object {
        private const val HUNDREDTHS_PER_KCAL = 100.0

        fun fromBytes(bytes: List<Byte>): Energy =
            Energy(UInt.fromBytes(bytes).toDouble() / HUNDREDTHS_PER_KCAL)
    }
}
