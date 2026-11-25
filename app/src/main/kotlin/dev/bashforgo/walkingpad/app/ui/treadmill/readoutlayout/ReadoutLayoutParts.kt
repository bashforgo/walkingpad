package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.animation.animateBounds
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Labeled
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutTileSize
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutValues
import dev.bashforgo.walkingpad.app.ui.treadmill.standInReadoutValues
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * The readout layout screen's parts, each [Labeled]: [readoutLayout]'s headline's readout pill,
 * over its small readouts' two side by side, over its hidden readouts', each with its value from
 * [readoutValues]. [readoutLayout] is the one the screen shows: during a drag, as if the dragged
 * readout pill were dropped. Parts and readout pills slide to their new places, and keep them in
 * [readoutDragState]; the dragged readout pill's is left empty. An empty part shows a blurb saying
 * a readout pill can be dragged there. A tap on a small readout hides it ([onHide]), one on a
 * hidden readout shows it ([onShow]), and TalkBack's action makes either one the headline
 * ([onMakeHeadline]); no tap comes during a drag.
 */
@Composable
fun ReadoutLayoutParts(
    readoutLayout: ReadoutLayout,
    readoutValues: ReadoutValues,
    readoutDragState: ReadoutDragState,
    onHide: (Readout) -> Unit,
    onShow: (Readout) -> Unit,
    onMakeHeadline: (Readout) -> Unit,
    modifier: Modifier = Modifier,
) {
    val movableReadoutPills = remember { MovableReadoutPills() }
    val placedReadoutPills = readoutDragState.placedReadoutPills
    LookaheadScope {
        /** A part's slide, its content measured whole, not squeezed into the slide's size. */
        val partModifier =
            Modifier.animateBounds(this).wrapContentHeight(Alignment.Top, unbounded = true)

        /** Keeps [part]'s place in [placedReadoutPills], then slides it as [partModifier] does. */
        fun Modifier.placedAsPart(part: ReadoutLayoutPart) = this
            .onPlaced { coordinates -> placedReadoutPills.keepPlaceOf(part, coordinates) }
            .then(partModifier)
        val placedReadoutPill: @Composable (Readout, Modifier) -> Unit = { readout, placeModifier ->
            PlacedReadoutPill(
                readout,
                readoutLayout,
                readoutValues,
                readoutDragState.readoutDrag,
                placedReadoutPills,
                movableReadoutPills,
                onHide,
                onShow,
                onMakeHeadline,
                placeModifier,
            )
        }
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge)) {
            Labeled(
                stringResource(R.string.readout_layout_headline),
                Modifier.placedAsPart(ReadoutLayoutPart.HEADLINE),
            ) {
                placedReadoutPill(readoutLayout.headline, Modifier.fillMaxWidth())
            }
            Labeled(
                stringResource(R.string.readout_layout_shown),
                Modifier.placedAsPart(ReadoutLayoutPart.SMALL_READOUTS),
            ) {
                ReadoutPills(
                    readoutLayout.smallReadouts,
                    stringResource(R.string.readout_layout_shown_blurb),
                ) { readout ->
                    placedReadoutPill(readout, Modifier.weight(1f))
                }
            }
            Labeled(
                stringResource(R.string.readout_layout_hidden),
                Modifier.placedAsPart(ReadoutLayoutPart.HIDDEN_READOUTS),
            ) {
                ReadoutPills(
                    readoutLayout.hiddenReadouts,
                    stringResource(R.string.readout_layout_hidden_blurb),
                ) { readout ->
                    placedReadoutPill(readout, Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Every readout's readout pill as movable content, so it keeps its node, and slides, as it moves
 * to another place or part.
 */
private class MovableReadoutPills {
    private val movableContentOfReadouts = Readout.entries.associateWith { readout ->
        movableContentOf {
                readoutValues: ReadoutValues,
                isHighlighted: Boolean,
                modifier: Modifier,
            ->
            ReadoutPill(readout, readoutValues, modifier, isHighlighted = isHighlighted)
        }
    }

    /** [readout]'s [ReadoutPill], moved here from wherever it was. */
    @Composable
    fun MovableReadoutPill(
        readout: Readout,
        readoutValues: ReadoutValues,
        isHighlighted: Boolean,
        modifier: Modifier,
    ) = movableContentOfReadouts.getValue(readout)(readoutValues, isHighlighted, modifier)
}

/**
 * [readout]'s readout pill (one of [movableReadoutPills]), its value from [readoutValues], sliding
 * to its place in [readoutLayout] when it changes, and keeping it in [placedReadoutPills]. Empty
 * while it's [readoutDrag]'s, as a copy follows the finger; highlighted while a dragged one is over
 * the headline, if it's the headline. Its taps are [ReadoutLayoutParts]'; they're hand-built, as
 * an `OutlinedCard`'s `onClick` takes no TalkBack description.
 */
@Composable
private fun LookaheadScope.PlacedReadoutPill(
    readout: Readout,
    readoutLayout: ReadoutLayout,
    readoutValues: ReadoutValues,
    readoutDrag: ReadoutDrag?,
    placedReadoutPills: PlacedReadoutPills,
    movableReadoutPills: MovableReadoutPills,
    onHide: (Readout) -> Unit,
    onShow: (Readout) -> Unit,
    onMakeHeadline: (Readout) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDragged = readout == readoutDrag?.readout
    val isHeadline = readout == readoutLayout.headline
    val isSwapping = isHeadline && readoutDrag?.dropTarget == DropTarget.Headline
    val tapModifier = if (isHeadline) {
        Modifier
    } else {
        val canHide = readout in readoutLayout.smallReadouts
        val tapDescription = stringResource(
            if (canHide) R.string.readout_layout_hide else R.string.readout_layout_show,
        )
        val makeHeadline =
            CustomAccessibilityAction(stringResource(R.string.readout_layout_make_headline)) {
                onMakeHeadline(readout)
                true
            }
        Modifier
            .clip(CircleShape)
            .clickable(onClickLabel = tapDescription, role = Role.Button) {
                if (canHide) onHide(readout) else onShow(readout)
            }
            .semantics { customActions = listOf(makeHeadline) }
    }
    movableReadoutPills.MovableReadoutPill(
        readout,
        readoutValues,
        isSwapping,
        modifier
            // Ahead of the animation, so it's the place, not the slide.
            .onPlaced { coordinates -> placedReadoutPills.keepPlaceOf(readout, coordinates) }
            .animateBounds(this)
            .graphicsLayer { alpha = if (isDragged) 0f else 1f }
            .then(tapModifier),
    )
}

/**
 * [readouts]' readout pills ([content]), two side by side, a last one alone in the left half, or
 * [blurbText], saying one can be dragged there, while there are none. The pills sit
 * [Spacing.Medium] apart, closer than the readout tiles, as their borders already part them;
 * [ReadoutTileSize.PILL] counts on it.
 */
@Composable
private fun ReadoutPills(
    readouts: List<Readout>,
    blurbText: String,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.(Readout) -> Unit,
) {
    if (readouts.isEmpty()) {
        Text(
            blurbText,
            modifier,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
        readouts.chunked(NUMBER_OF_PILLS_SIDE_BY_SIDE).forEach { sideBySideReadouts ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.Medium)) {
                sideBySideReadouts.forEach { readout -> content(readout) }
                repeat(NUMBER_OF_PILLS_SIDE_BY_SIDE - sideBySideReadouts.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/** How many readout pills sit side by side; fewer take their places, the rest left empty. */
private const val NUMBER_OF_PILLS_SIDE_BY_SIDE = 2

@PreviewLightDark
@Composable
private fun ReadoutLayoutPartsPreview() = Theme {
    Surface {
        ReadoutLayoutParts(
            ReadoutLayout(Readout.SPEED, emptyList()),
            standInReadoutValues(UnitSystem.METRIC),
            remember { ReadoutDragState() },
            onHide = {},
            onShow = {},
            onMakeHeadline = {},
            Modifier.padding(Spacing.Large),
        )
    }
}
