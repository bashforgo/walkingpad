package dev.bashforgo.walkingpad.app.ui.statistics

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.distanceText
import dev.bashforgo.walkingpad.app.ui.previewWorkouts
import dev.bashforgo.walkingpad.lib.model.Distance
import dev.bashforgo.walkingpad.lib.model.UnitSystem
import kotlin.time.Duration.Companion.seconds

/** An [amount] of [measure], in its unit: a distance in [unitSystem]'s, a duration, or steps. */
@Composable
fun MeasureText(
    measure: Measure,
    amount: Long,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
) {
    val resources = LocalResources.current
    val text = when (measure) {
        Measure.Distance -> distanceText(resources, Distance(amount.toUInt()), unitSystem)

        Measure.Duration -> durationText(resources, amount.seconds)

        Measure.Steps -> {
            val numberOfSteps = amount.toInt()
            pluralStringResource(R.plurals.statistics_steps, numberOfSteps, numberOfSteps)
        }
    }
    Text(text, modifier, color, style = style)
}

@PreviewLightDark
@Composable
private fun MeasureTextPreview() = Theme {
    Surface {
        MeasureText(
            Measure.Distance,
            Measure.Distance.of(previewWorkouts.first()),
            UnitSystem.METRIC,
        )
    }
}
