package dev.bashforgo.walkingpad.app.ui.statistics.charts

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.statistics.Dial
import dev.bashforgo.walkingpad.app.statistics.DialArc
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewDialOf
import dev.bashforgo.walkingpad.app.ui.preview.previewLongSegments
import dev.bashforgo.walkingpad.app.ui.preview.previewSegmentedWorkout
import dev.bashforgo.walkingpad.app.ui.preview.previewShortSegments

/**
 * [dial], a workout's dial chart, on the disc that fits its size: the ceiling circle, and the
 * start line inside it, from the center to 12 o'clock, where the workout starts and a full turn
 * ends, as thin lines; and each dial arc on its own, never connected to the next, with square
 * ends, so a short pause still shows. A dial arc's outer edge stays inside the disc, even for a
 * speed at the overflow band's outer edge. It has no semantics: it's a glyph beside its list
 * item's text.
 */
@Composable
fun DialChart(dial: Dial, modifier: Modifier = Modifier) {
    val dialArcColor = MaterialTheme.colorScheme.primary
    val thinLineColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier) {
        val dialArcWidth = DIAL_ARC_WIDTH.toPx()
        val radius = size.minDimension / 2 - dialArcWidth / 2
        val ceilingCircleRadius = radius * Dial.CEILING_CIRCLE_RADIUS_FRACTION.toFloat()
        val thinLineWidth = THIN_LINE_WIDTH.toPx()
        drawCircle(thinLineColor, ceilingCircleRadius, style = Stroke(thinLineWidth))
        drawLine(thinLineColor, center, center - Offset(0f, ceilingCircleRadius), thinLineWidth)
        val dialArcStyle = Stroke(dialArcWidth)
        dial.arcs.forEach { dialArc -> drawDialArc(dialArc, radius, dialArcColor, dialArcStyle) }
    }
}

private val DIAL_ARC_WIDTH = 2.dp

/** The ceiling circle's and the start line's width, in dp to stay visible on a dense screen. */
private val THIN_LINE_WIDTH = 1.dp

/** Draws [dialArc] in [color] and [style], [radius] being the dial's. */
private fun DrawScope.drawDialArc(dialArc: DialArc, radius: Float, color: Color, style: Stroke) {
    val dialArcRadius = radius * dialArc.radiusFraction.toFloat()
    drawArc(
        color,
        (TWELVE_O_CLOCK_DEGREES + dialArc.startDegrees).toFloat(),
        (dialArc.endDegrees - dialArc.startDegrees).toFloat(),
        useCenter = false,
        topLeft = center - Offset(dialArcRadius, dialArcRadius),
        size = Size(dialArcRadius * 2, dialArcRadius * 2),
        style = style,
    )
}

/** The angle of 12 o'clock on a canvas, whose 0 is 3 o'clock, clockwise. */
private const val TWELVE_O_CLOCK_DEGREES = -90.0

/** A dial chart's size. */
object DialChartDefaults {
    /** A glyph's size: in a list item, and as the statistics settings' example. */
    val GlyphSize = 56.dp
}

@PreviewLightDark
@Composable
private fun DialChartPreview() = Theme {
    Surface {
        val segments = previewSegmentedWorkout.segments.orEmpty()
        DialChart(previewDialOf(segments), Modifier.size(DialChartDefaults.GlyphSize))
    }
}

@PreviewLightDark
@Composable
private fun LongPreview() = Theme {
    Surface {
        DialChart(previewDialOf(previewLongSegments), Modifier.size(DialChartDefaults.GlyphSize))
    }
}

@PreviewLightDark
@Composable
private fun ShortPreview() = Theme {
    Surface {
        DialChart(previewDialOf(previewShortSegments), Modifier.size(DialChartDefaults.GlyphSize))
    }
}
