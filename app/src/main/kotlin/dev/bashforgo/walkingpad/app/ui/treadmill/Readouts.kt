package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewNormal

/**
 * The [readoutValues] of a treadmill in its normal condition, as [readoutLayout] lays them out,
 * every readout a readout tile: the headline's across the width, over the small readouts', two
 * side by side, a last one alone in the left half. Scrolls when they don't fit. Empty, at its size,
 * while [readoutLayout] is null, until the stored readout layout is read.
 */
@Composable
fun Readouts(
    readoutValues: ReadoutValues,
    readoutLayout: ReadoutLayout?,
    modifier: Modifier = Modifier,
) {
    val unitSystem = readoutValues.unitSystem
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.Large),
    ) {
        if (readoutLayout == null) return@Column
        val headline = readoutLayout.headline
        ReadoutTile(
            stringResource(headline.labelStringIdOf(unitSystem)),
            rememberReadoutValue(headline, readoutValues),
            ReadoutTileSize.HEADLINE,
        )
        readoutLayout.smallReadouts
            .chunked(NUMBER_OF_READOUT_TILES_SIDE_BY_SIDE)
            .forEach { sideBySideReadouts ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                    sideBySideReadouts.forEach { readout ->
                        ReadoutTile(
                            stringResource(readout.labelStringIdOf(unitSystem)),
                            rememberReadoutValue(readout, readoutValues),
                            ReadoutTileSize.SMALL,
                            Modifier.weight(1f),
                        )
                    }
                    repeat(NUMBER_OF_READOUT_TILES_SIDE_BY_SIDE - sideBySideReadouts.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
    }
}

/** How many readout tiles sit side by side; fewer take their places, the rest left empty. */
private const val NUMBER_OF_READOUT_TILES_SIDE_BY_SIDE = 2

/** At their width in the treadmill screen's running preview, inside its edges. */
@PreviewLightDark
@Composable
private fun ReadoutsPreview() = Theme {
    Surface(Modifier.width(361.dp)) {
        Readouts(previewNormal.readoutValues, previewNormal.readoutLayout)
    }
}
