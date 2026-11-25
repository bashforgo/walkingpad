package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutValues
import dev.bashforgo.walkingpad.app.ui.treadmill.standInReadoutValues
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * The copy of [readout]'s readout pill that follows the finger during its drag, dragged-looking,
 * its value from [readoutValues], at [rect] in its parent, in px. [rect] is read at layout, so
 * following the finger only lays it out again; it takes no room in its parent.
 */
@Composable
fun DraggedReadoutPill(
    readout: Readout,
    readoutValues: ReadoutValues,
    rect: () -> Rect,
    modifier: Modifier = Modifier,
) {
    ReadoutPill(
        readout,
        readoutValues,
        modifier.layout { measurable, _ ->
            val intRect = rect().roundToIntRect()
            val placeable = measurable.measure(Constraints.fixed(intRect.width, intRect.height))
            layout(0, 0) { placeable.place(intRect.topLeft) }
        },
        isDragged = true,
    )
}

@PreviewLightDark
@Composable
private fun DraggedReadoutPillPreview() = Theme {
    Surface {
        val pillSize = DpSize(176.dp, 56.dp)
        val pillSizeInPixels = with(LocalDensity.current) { pillSize.toSize() }
        Box(Modifier.padding(Spacing.Large).size(pillSize)) {
            DraggedReadoutPill(
                Readout.PACE,
                standInReadoutValues(UnitSystem.METRIC),
                rect = { Rect(Offset.Zero, pillSizeInPixels) },
            )
        }
    }
}
