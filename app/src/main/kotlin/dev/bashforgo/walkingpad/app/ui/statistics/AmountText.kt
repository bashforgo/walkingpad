package dev.bashforgo.walkingpad.app.ui.statistics

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.distanceText
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import kotlin.time.Duration.Companion.seconds

/**
 * An [amount] of [measure], in its unit: a distance in [unitSystem]'s, a duration, or steps; for
 * strings it goes into.
 */
fun amountText(resources: Resources, measure: Measure, amount: Long, unitSystem: UnitSystem) =
    when (measure) {
        Measure.Distance -> distanceText(resources, Distance(amount.toUInt()), unitSystem)

        Measure.Duration -> durationText(resources, amount.seconds)

        Measure.Steps -> {
            val numberOfSteps = amount.toInt()
            resources.getQuantityString(R.plurals.statistics_steps, numberOfSteps, numberOfSteps)
        }
    }
