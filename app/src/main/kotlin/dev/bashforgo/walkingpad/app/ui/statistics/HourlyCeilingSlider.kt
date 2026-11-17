package dev.bashforgo.walkingpad.app.ui.statistics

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
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * [label] and [hourlyCeilingSetting]'s value over its slider, which gives [onValueChange] each
 * new settable value as it's dragged, so what it changes follows the thumb. The slider has no
 * steps, as they'd draw a dot per settable value: a drag snaps by rounding, and the thumb shows
 * the value given back. Under it both ends, and the default between them, a button that resets it
 * to default through [onResetToDefault], enabled where the value is non-default.
 */
@Composable
fun HourlyCeilingSlider(
    label: String,
    hourlyCeilingSetting: HourlyCeilingSetting,
    unitSystem: UnitSystem,
    onValueChange: (Long) -> Unit,
    onResetToDefault: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val resources = LocalResources.current
    val measure = hourlyCeilingSetting.measure
    val settableValues = hourlyCeilingSetting.settableValues
    val valueText = amountText(resources, measure, hourlyCeilingSetting.value, unitSystem)
    val defaultValueText =
        amountText(resources, measure, hourlyCeilingSetting.defaultValue, unitSystem)
    Column(modifier) {
        Row {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(valueText, style = MaterialTheme.typography.titleMedium)
        }
        Slider(
            value = hourlyCeilingSetting.value.toFloat(),
            onValueChange = { amount ->
                val settableValue = settableValues.valueNearest(amount.toDouble())
                if (settableValue != hourlyCeilingSetting.value) onValueChange(settableValue)
            },
            Modifier.semantics {
                contentDescription = label
                stateDescription = valueText
            },
            enabled = enabled,
            valueRange = settableValues.first.toFloat()..settableValues.last.toFloat(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            MeasureText(
                measure,
                settableValues.first,
                unitSystem,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
            )
            val resetToDefaultLabel =
                stringResource(R.string.statistics_settings_reset_to_default, defaultValueText)
            TextButton(
                onClick = onResetToDefault,
                Modifier.semantics { contentDescription = resetToDefaultLabel },
                enabled = enabled && hourlyCeilingSetting.isNonDefault,
            ) {
                Text(stringResource(R.string.statistics_settings_default, defaultValueText))
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                MeasureText(
                    measure,
                    settableValues.last,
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
