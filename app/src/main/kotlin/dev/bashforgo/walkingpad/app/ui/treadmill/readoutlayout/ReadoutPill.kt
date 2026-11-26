package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutTile
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutTileSize
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutValues
import dev.bashforgo.walkingpad.app.ui.treadmill.rememberReadoutValue
import dev.bashforgo.walkingpad.app.ui.treadmill.standInReadoutValues
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * [readout]'s readout tile, with its value from [readoutValues], in a pill's border [PILL_HEIGHT]
 * tall: centered from top to bottom, and padded at each side by the pill's radius, half its
 * height. While [isDragged], it floats over the others, filled and casting a shadow; while
 * [isHighlighted], its border is thicker and in the primary color. Its modifiers sit on the
 * readout tile's own node, so a click given in [modifier] merges with its label and value for
 * TalkBack.
 */
@Composable
fun ReadoutPill(
    readout: Readout,
    readoutValues: ReadoutValues,
    modifier: Modifier = Modifier,
    isDragged: Boolean = false,
    isHighlighted: Boolean = false,
) {
    val draggedModifier = if (isDragged) {
        Modifier
            .shadow(DRAGGED_ELEVATION, CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    } else {
        Modifier
    }
    ReadoutTile(
        stringResource(readout.labelStringIdOf(readoutValues.unitSystem)),
        rememberReadoutValue(readout, readoutValues),
        ReadoutTileSize.PILL,
        modifier
            .height(PILL_HEIGHT)
            .then(draggedModifier)
            .border(
                if (isHighlighted) {
                    BorderStroke(
                        OutlinedTextFieldDefaults.FocusedBorderThickness,
                        MaterialTheme.colorScheme.primary,
                    )
                } else {
                    SegmentedButtonDefaults.borderStroke(MaterialTheme.colorScheme.outline)
                },
                CircleShape,
            )
            .padding(horizontal = PILL_HEIGHT / 2)
            .wrapContentHeight(),
    )
}

/**
 * A readout pill's height: [ReadoutTileSize.PILL]'s 18 sp label line, the 2 dp between the lines
 * and its 0.6 × 32 dp value line are 39.2 dp, and [Spacing.Medium] above and below make 55.2 dp,
 * rounded up to whole 8 dp, which centers them with 8.4 dp above and below.
 * `ReadoutTileSize.PILL`'s widths count on it.
 */
private val PILL_HEIGHT = 56.dp

/** How high a dragged readout pill floats: Material's elevation for a dragged component. */
private val DRAGGED_ELEVATION = 8.dp

@PreviewLightDark
@Composable
private fun ReadoutPillPreview() = Theme {
    Surface {
        Column(
            Modifier.padding(Spacing.Large),
            verticalArrangement = Arrangement.spacedBy(Spacing.Large),
        ) {
            val readoutValues = standInReadoutValues(UnitSystem.METRIC)
            ReadoutPill(Readout.DURATION, readoutValues, Modifier.width(176.5.dp))
            ReadoutPill(Readout.DURATION, readoutValues, Modifier.width(176.5.dp), isDragged = true)
        }
    }
}
