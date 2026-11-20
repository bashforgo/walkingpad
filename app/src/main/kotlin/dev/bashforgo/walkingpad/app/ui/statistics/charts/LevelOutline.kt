package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewHourlyTotals

/**
 * A shaded chart's cells, [content], inside the segmented buttons' border in [shape], [inset] in
 * from it and clipped to its corners less [inset], so the cells at its corners keep the same gap
 * to the border all the way round.
 */
@Composable
fun LevelOutline(
    shape: CornerBasedShape,
    modifier: Modifier = Modifier,
    inset: Dp = LevelOutlineDefaults.Inset,
    content: @Composable () -> Unit,
) {
    val borderStroke = SegmentedButtonDefaults.borderStroke(MaterialTheme.colorScheme.outline)
    Box(
        modifier
            .border(borderStroke, shape)
            .padding(inset)
            .clip(ConcentricShape(shape, inset)),
        propagateMinConstraints = true,
    ) {
        content()
    }
}

/**
 * The inside of [outer], [inset] in from it all round: its corners' radius less [inset], at least
 * 0, at most half the shorter side. Takes [outer]'s top start corner for every corner.
 */
private data class ConcentricShape(private val outer: CornerBasedShape, private val inset: Dp) :
    Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val insetPx = with(density) { inset.toPx() }
        val outerSize = Size(size.width + insetPx * 2, size.height + insetPx * 2)
        val radius = (outer.topStart.toPx(outerSize, density) - insetPx)
            .coerceIn(0f, size.minDimension / 2)
        return Outline.Rounded(RoundRect(0f, 0f, size.width, size.height, CornerRadius(radius)))
    }
}

/** A level outline's inset and shape: [Inset] and [StripShape] are the heat strip's. */
object LevelOutlineDefaults {
    /** The heat strip's inset: the border's width and the default gap between cells. */
    val Inset = insetOf(LevelGridColumns.DEFAULT_GAP)

    /** The heat strip's corners, also on a taller level outline. */
    val StripShape = RoundedCornerShape(ButtonDefaults.MinHeight / 2)

    /** Gives the border's width plus [gap], the gap between the cells inside. */
    fun insetOf(gap: Dp): Dp = SegmentedButtonDefaults.BorderWidth + gap
}

@PreviewLightDark
@Composable
private fun LevelOutlinePreview() = Theme {
    Surface {
        LevelOutline(LevelOutlineDefaults.StripShape, Modifier.fillMaxWidth()) {
            LevelGrid(
                listOf(previewHourlyTotals.cells),
                LevelGridColumns(previewHourlyTotals.cells.size),
                Modifier.fillMaxWidth(),
            )
        }
    }
}
