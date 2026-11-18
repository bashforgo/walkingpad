package dev.bashforgo.walkingpad.app.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.lib.model.Sensitivity

/**
 * [labelText] over one segment per key of [optionStringIds], each labeled with its string,
 * [selected] if known. Disabled while [selected] is unknown, else where [enabled]; [onSelect] only
 * for another option.
 */
@Composable
fun <T> LabeledSegmentedButton(
    labelText: String,
    optionStringIds: Map<T, Int>,
    selected: T?,
    modifier: Modifier = Modifier,
    enabled: (T) -> Boolean = { true },
    onSelect: (T) -> Unit = {},
) {
    Labeled(labelText, modifier) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            optionStringIds.entries.forEachIndexed { index, (option, stringId) ->
                SegmentedButton(
                    selected = option == selected,
                    onClick = { if (option != selected) onSelect(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, optionStringIds.size),
                    enabled = selected != null && enabled(option),
                    label = { Text(stringResource(stringId)) },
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
