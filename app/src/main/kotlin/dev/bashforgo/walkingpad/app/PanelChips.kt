package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.lib.model.PanelReadout

/**
 * The console's readouts, [panel], one chip each in a grid, the last row stretched; the last one
 * in the panel is disabled, as it can't be turned off.
 */
@Composable
fun PanelChips(
    panel: Set<PanelReadout>?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onChange: (Set<PanelReadout>) -> Unit = {},
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.settings_panel), style = MaterialTheme.typography.titleMedium)
        PANEL_READOUT_OPTIONS.entries.chunked(NUMBER_OF_COLUMNS).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (readout, text) ->
                    val selected = panel?.contains(readout) ?: false
                    // The panel needs at least one readout.
                    val isLastInPanel = panel == setOf(readout)
                    val canToggle = panel != null && !isLastInPanel
                    FilterChip(
                        selected = selected,
                        // Enabled only with a panel.
                        onClick = {
                            val readouts = panel.orEmpty()
                            onChange(if (selected) readouts - readout else readouts + readout)
                        },
                        label = {
                            Text(
                                stringResource(text),
                                Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )
                        },
                        modifier = Modifier.weight(1f).height(CHIP_HEIGHT),
                        enabled = enabled && canToggle,
                    )
                }
            }
        }
    }
}

private const val NUMBER_OF_COLUMNS = 3

private val CHIP_HEIGHT = 48.dp

private val PANEL_READOUT_OPTIONS: Map<PanelReadout, Int> = mapOf(
    PanelReadout.TIME to R.string.settings_panel_time,
    PanelReadout.DISTANCE to R.string.settings_panel_distance,
    PanelReadout.SPEED to R.string.settings_panel_speed,
    PanelReadout.STEPS to R.string.settings_panel_steps,
    PanelReadout.CALORIES to R.string.settings_panel_calories,
)

@PreviewLightDark
@Composable
private fun PanelChipsPreview() = Theme { Surface { PanelChips(previewSettings.panel) } }

@PreviewLightDark
@Composable
private fun LastReadoutPreview() = Theme { Surface { PanelChips(setOf(PanelReadout.SPEED)) } }
