package dev.bashforgo.walkingpad.lib.model

import dev.bashforgo.walkingpad.lib.extensions.fromBytes

/** Energy burned, in [hundredthsOfKcal]: what the treadmill sends. */
@JvmInline
public value class Energy(public val hundredthsOfKcal: UInt) {
    override fun toString(): String {
        val kcal = hundredthsOfKcal / HUNDREDTHS_PER_KCAL
        val hundredths = (hundredthsOfKcal % HUNDREDTHS_PER_KCAL).toString().padStart(2, '0')
        return "$kcal.$hundredths kcal"
    }

    internal companion object {
        private const val HUNDREDTHS_PER_KCAL = 100u

        fun fromBytes(bytes: List<Byte>): Energy = Energy(UInt.fromBytes(bytes))
    }
}
