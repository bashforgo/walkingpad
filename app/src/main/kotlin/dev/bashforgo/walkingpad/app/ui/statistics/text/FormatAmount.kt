package dev.bashforgo.walkingpad.app.ui.statistics.text

import android.content.res.Resources
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.text.UnitDisplay
import dev.bashforgo.walkingpad.app.ui.text.formatDistance
import dev.bashforgo.walkingpad.app.units.Distance
import dev.bashforgo.walkingpad.app.units.UnitSystem
import kotlin.time.Duration.Companion.seconds

/**
 * [amount] in its measure's unit: a distance in [unitSystem]'s, a duration, or steps; for strings
 * it goes into.
 */
fun formatAmount(resources: Resources, amount: Amount, unitSystem: UnitSystem) =
    when (amount.measure) {
        Measure.Distance -> formatDistance(
            resources,
            Distance(amount.value.toUInt()),
            UnitDisplay.of(unitSystem),
        )

        Measure.Duration -> formatDuration(resources, amount.value.seconds)

        Measure.Steps -> {
            val numberOfSteps = amount.value.toInt()
            resources.getQuantityString(R.plurals.statistics_steps, numberOfSteps, numberOfSteps)
        }
    }
