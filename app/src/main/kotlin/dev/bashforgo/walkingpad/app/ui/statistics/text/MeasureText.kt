package dev.bashforgo.walkingpad.app.ui.statistics.text

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.statistics.Amount
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewWorkouts
import dev.bashforgo.walkingpad.app.units.UnitSystem

/** [amount] in its measure's unit: a distance in [unitSystem]'s, a duration, or steps. */
@Composable
fun MeasureText(
    amount: Amount,
    unitSystem: UnitSystem,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
) {
    val text = formatAmount(LocalResources.current, amount, unitSystem)
    Text(text, modifier, color, style = style)
}

@PreviewLightDark
@Composable
private fun MeasureTextPreview() = Theme {
    Surface {
        MeasureText(
            Amount(Measure.Distance, Measure.Distance.of(previewWorkouts.first())),
            UnitSystem.METRIC,
        )
    }
}
