package dev.bashforgo.walkingpad.app.units

import dev.bashforgo.walkingpad.lib.model.Energy as TreadmillEnergy

/** Energy burned, in [kcal], as the treadmill reports it: best effort. */
@JvmInline
value class Energy(val kcal: Double) {
    override fun toString(): String = "$kcal kcal"

    companion object {
        private const val HUNDREDTHS_PER_KCAL = 100.0

        /** [treadmillEnergy], sent in hundredths of a kcal, in kcal. */
        fun fromTreadmillEnergy(treadmillEnergy: TreadmillEnergy): Energy =
            Energy(treadmillEnergy.hundredthsOfKcal.toDouble() / HUNDREDTHS_PER_KCAL)
    }
}
