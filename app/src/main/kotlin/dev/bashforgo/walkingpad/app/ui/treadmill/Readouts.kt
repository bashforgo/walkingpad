package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewNormal

/**
 * The workout of a treadmill out of standby, as its readout layout lays it out: the headline with
 * its unit, at the size of the widest headline, over the small readouts as readout tiles, two side
 * by side, a last one alone in the left half. Scrolls when they don't fit. Empty, at its size,
 * until the stored readout layout is read.
 */
@Composable
fun Readouts(treadmillView: TreadmillView.Normal, modifier: Modifier = Modifier) {
    val headlineFontSize = with(LocalDensity.current) { HEADLINE_READOUT_FONT_SIZE.toSp() }
    val unitSystem = treadmillView.unitSystem
    val readoutLayout = treadmillView.readoutLayout
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(Spacing.Large),
    ) {
        if (readoutLayout == null) return@Column
        ProvideTextStyle(
            TextStyle(fontSize = headlineFontSize, lineHeight = HEADLINE_READOUT_LINE_HEIGHT),
        ) {
            HeadlineReadoutText(readoutLayout.headline, treadmillView)
        }
        readoutLayout.smallReadouts
            .chunked(NUMBER_OF_READOUT_TILES_SIDE_BY_SIDE)
            .forEach { sideBySideReadouts ->
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Large)) {
                    sideBySideReadouts.forEach { readout ->
                        ReadoutTile(
                            stringResource(readout.labelStringIdOf(unitSystem)),
                            Modifier.weight(1f),
                        ) {
                            ReadoutTileValueText(readout, treadmillView)
                        }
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

/**
 * The headline's size, so the widest headline fills the treadmill screen's running preview: the
 * speed's "00.0 km/h" (12 km/h with the handrail up), 4.5 em wide (three 0.6 em digits, a 0.2 em
 * period, a 0.3 em space and 2.2 em of km/h), across 393 dp − 2 × 16 dp of screen edge = 361 dp,
 * gives 80.2 dp, rounded down to whole 4 dp for a margin. In dp, not sp: it's sized to the width,
 * so the system font size mustn't scale it.
 */
private val HEADLINE_READOUT_FONT_SIZE = 80.dp

/** The panel font's own line height, for the headline's extended ascenders and descenders. */
private val HEADLINE_READOUT_LINE_HEIGHT = 1.2.em

/** At their width in the treadmill screen's running preview, inside its edges. */
@PreviewLightDark
@Composable
private fun ReadoutsPreview() = Theme {
    Surface(Modifier.width(361.dp)) { Readouts(previewNormal) }
}
