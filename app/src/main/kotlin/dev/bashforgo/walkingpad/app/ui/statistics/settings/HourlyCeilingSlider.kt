package dev.bashforgo.walkingpad.app.ui.statistics.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.extensions.valueNearest
import dev.bashforgo.walkingpad.app.statistics.Measure
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.statistics.text.MeasureText
import dev.bashforgo.walkingpad.app.ui.statistics.text.formatAmount
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * [labelText] and [hourlyCeilingSetting]'s amount over its slider, which gives [onValueChange] each
 * new settable value as it's dragged, so what it changes follows the thumb. The slider takes no
 * `steps`, as they'd draw a dot per settable value: a drag snaps by rounding, and the thumb shows
 * the value given back. Under it both ends, and the default between them, a button that resets it
 * to default through [onResetToDefault], enabled where the value is non-default.
 */
@Composable
fun HourlyCeilingSlider(
    labelText: String,
    hourlyCeilingSetting: HourlyCeilingSetting,
    unitSystem: UnitSystem,
    onValueChange: (Long) -> Unit,
    onResetToDefault: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val resources = LocalResources.current
    val settableValues = hourlyCeilingSetting.settableValues
    val amountText = formatAmount(resources, hourlyCeilingSetting.amount, unitSystem)
    val formattedDefaultAmount =
        formatAmount(resources, hourlyCeilingSetting.defaultAmount, unitSystem)
    Column(modifier) {
        Row {
            Text(labelText, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(amountText, style = MaterialTheme.typography.titleMedium)
        }
        Slider(
            value = hourlyCeilingSetting.value.toFloat(),
            onValueChange = { sliderValue ->
                val settableValue = settableValues.valueNearest(sliderValue.toDouble())
                if (settableValue != hourlyCeilingSetting.value) onValueChange(settableValue)
            },
            Modifier.semantics {
                contentDescription = labelText
                stateDescription = amountText
            },
            enabled = enabled,
            valueRange = settableValues.first.toFloat()..settableValues.last.toFloat(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            MeasureText(
                hourlyCeilingSetting.firstSettableAmount,
                unitSystem,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
            )
            val resetToDefaultDescription =
                stringResource(
                    R.string.statistics_settings_reset_to_default,
                    formattedDefaultAmount,
                )
            TextButton(
                onClick = onResetToDefault,
                Modifier.semantics { contentDescription = resetToDefaultDescription },
                enabled = enabled && hourlyCeilingSetting.isNonDefault,
            ) {
                Text(stringResource(R.string.statistics_settings_default, formattedDefaultAmount))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                MeasureText(
                    hourlyCeilingSetting.lastSettableAmount,
                    unitSystem,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun HourlyCeilingSliderPreview() = Theme {
    Surface {
        HourlyCeilingSlider(
            stringResource(R.string.statistics_settings_distance),
            HourlyCeilingSetting(
                Measure.Distance,
                value = 5000,
                defaultValue = 4000,
                settableValues = 1000L..10_000L step 500,
                isShadedChartMeasure = true,
                isWorkoutLengthMeasure = false,
            ),
            UnitSystem.METRIC,
            onValueChange = {},
            onResetToDefault = {},
        )
    }
}
