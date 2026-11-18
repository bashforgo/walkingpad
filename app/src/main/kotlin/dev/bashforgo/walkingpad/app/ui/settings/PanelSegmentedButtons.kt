package dev.bashforgo.walkingpad.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MultiChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSettings
import dev.bashforgo.walkingpad.lib.model.PanelReadout

/**
 * The panel's readouts, [panel], each a segmented button of its own, apart from the others, in
 * rows of [NUMBER_OF_COLUMNS], the last row stretched; the last one in the panel is disabled, as
 * it can't be turned off.
 */
@Composable
fun PanelSegmentedButtons(
    panel: Set<PanelReadout>?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onChange: (Set<PanelReadout>) -> Unit = {},
) {
    Labeled(stringResource(R.string.settings_panel), modifier) {
        PANEL_READOUT_STRING_IDS.entries.chunked(NUMBER_OF_COLUMNS).forEach { readoutChunk ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                readoutChunk.forEach { (readout, stringId) ->
                    val checked = panel?.contains(readout) ?: false
                    MultiChoiceSegmentedButtonRow(Modifier.weight(1f)) {
                        SegmentedButton(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                val readouts = panel.orEmpty()
                                onChange(if (isChecked) readouts + readout else readouts - readout)
                            },
                            shape = SegmentedButtonDefaults.itemShape(0, 1),
                            enabled = enabled && canToggle(panel, readout),
                            label = { Text(stringResource(stringId), maxLines = 1) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Whether [readout] can be turned on or off in [panel]: only once the panel is read, and never the
 * last one in it, as the panel needs at least one readout.
 */
internal fun canToggle(panel: Set<PanelReadout>?, readout: PanelReadout): Boolean {
    val isLastInPanel = panel == setOf(readout)
    return panel != null && !isLastInPanel
}

private const val NUMBER_OF_COLUMNS = 3

private val PANEL_READOUT_STRING_IDS: Map<PanelReadout, Int> = mapOf(
    PanelReadout.DURATION to R.string.settings_panel_duration,
    PanelReadout.DISTANCE to R.string.settings_panel_distance,
    PanelReadout.SPEED to R.string.settings_panel_speed,
    PanelReadout.STEPS to R.string.settings_panel_steps,
    PanelReadout.CALORIES to R.string.settings_panel_calories,
)

@PreviewLightDark
@Composable
private fun PanelSegmentedButtonsPreview() = Theme {
    Surface { PanelSegmentedButtons(previewSettings.panel) }
}

@PreviewLightDark
@Composable
private fun LastReadoutPreview() = Theme {
    Surface { PanelSegmentedButtons(setOf(PanelReadout.SPEED)) }
}
