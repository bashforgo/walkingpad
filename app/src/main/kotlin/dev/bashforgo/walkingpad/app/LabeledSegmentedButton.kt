package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.lib.model.Sensitivity

/**
 * [label] over one segment per key of [options], each labeled with its string resource,
 * [selected] if known. Disabled while [selected] is unknown, else where [enabled]; [onSelect] only
 * for another option.
 */
@Composable
fun <T> LabeledSegmentedButton(
    label: String,
    options: Map<T, Int>,
    selected: T?,
    modifier: Modifier = Modifier,
    enabled: (T) -> Boolean = { true },
    onSelect: (T) -> Unit = {},
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = MaterialTheme.typography.titleMedium)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            options.entries.forEachIndexed { index, (option, text) ->
                SegmentedButton(
                    selected = option == selected,
                    onClick = { if (option != selected) onSelect(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, options.size),
                    enabled = selected != null && enabled(option),
                    label = { Text(stringResource(text)) },
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun LabeledSegmentedButtonPreview() = Theme {
    Surface {
        LabeledSegmentedButton(
            stringResource(R.string.settings_sensitivity),
            mapOf(
                Sensitivity.LOW to R.string.settings_sensitivity_low,
                Sensitivity.MEDIUM to R.string.settings_sensitivity_medium,
                Sensitivity.HIGH to R.string.settings_sensitivity_high,
            ),
            Sensitivity.MEDIUM,
        )
    }
}
