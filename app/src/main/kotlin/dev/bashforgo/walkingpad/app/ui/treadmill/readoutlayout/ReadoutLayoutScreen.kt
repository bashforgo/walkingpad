package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import dev.bashforgo.walkingpad.app.ui.treadmill.standInReadoutValues
import dev.bashforgo.walkingpad.app.units.UnitSystem

/**
 * Where the user picks the readout layout: the headline, the small readouts in their order, and
 * the hidden ones. Every change is stored immediately.
 */
@Composable
fun ReadoutLayoutScreen(
    modifier: Modifier = Modifier,
    viewModel: ReadoutLayoutViewModel = viewModel(),
) {
    val readoutLayoutUiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReadoutLayoutContent(
        readoutLayoutUiState,
        onHide = viewModel::hide,
        onShow = viewModel::show,
        onMakeHeadline = viewModel::makeHeadline,
        onDrop = viewModel::drop,
        modifier = modifier,
    )
}

/**
 * [ReadoutLayoutScreen] without its `ViewModel`, so it previews; nothing until the stored readout
 * layout is read. Shows the [ReadoutLayoutParts], scrolling, as the drag ([readoutDragState])
 * has them, with the copy of the dragged readout pill over them. A drag starts with haptic
 * feedback, and its drop is stored by [onDrop]; [onHide], [onShow] and [onMakeHeadline] are the
 * parts'.
 */
@Composable
private fun ReadoutLayoutContent(
    readoutLayoutUiState: ReadoutLayoutUiState?,
    onHide: (Readout) -> Unit,
    onShow: (Readout) -> Unit,
    onMakeHeadline: (Readout) -> Unit,
    onDrop: (Readout, DropTarget) -> Unit,
    modifier: Modifier = Modifier,
    readoutDragState: ReadoutDragState = remember { ReadoutDragState() },
) {
    if (readoutLayoutUiState == null) return
    val (readoutLayout, readoutValues) = readoutLayoutUiState
    val currentReadoutLayout by rememberUpdatedState(readoutLayout)
    val currentOnDrop by rememberUpdatedState(onDrop)
    val hapticFeedback = LocalHapticFeedback.current
    val readoutDrag = readoutDragState.readoutDrag
    Box(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Spacing.Large)
            .onPlaced { coordinates ->
                readoutDragState.placedReadoutPills.keepDragArea(coordinates)
            }
            .pointerInput(readoutDragState) {
                readoutDragState.dragReadoutPills(
                    this,
                    currentReadoutLayout = { currentReadoutLayout },
                    onDragStart = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrop = { readout, dropTarget -> currentOnDrop(readout, dropTarget) },
                )
            },
    ) {
        ReadoutLayoutParts(
            readoutDrag?.shownReadoutLayoutOver(readoutLayout) ?: readoutLayout,
            readoutValues,
            readoutDragState,
            onHide,
            onShow,
            onMakeHeadline,
        )
        if (readoutDrag != null) {
            DraggedReadoutPill(readoutDrag.readout, readoutValues, rect = readoutDrag::rect)
        }
    }
}

/** With the stand-in readout values, as with no status. */
@Composable
private fun ReadoutLayoutContentPreview(
    readoutLayout: ReadoutLayout,
    readoutDrag: ReadoutDrag? = null,
) = Theme {
    Surface {
        ReadoutLayoutContent(
            ReadoutLayoutUiState(readoutLayout, standInReadoutValues(UnitSystem.METRIC)),
            onHide = {},
            onShow = {},
            onMakeHeadline = {},
            onDrop = { _, _ -> },
            readoutDragState = remember { ReadoutDragState(readoutDrag) },
        )
    }
}

private val previewReadoutLayout = ReadoutLayout(
    Readout.SPEED,
    listOf(Readout.DURATION, Readout.DISTANCE, Readout.PACE, Readout.STEPS),
)

@PreviewLandscape
@PreviewLightDark
@Composable
private fun SomeHiddenPreview() = ReadoutLayoutContentPreview(previewReadoutLayout)

@PreviewLightDark
@Composable
private fun NoneHiddenPreview() = ReadoutLayoutContentPreview(ReadoutLayout.DEFAULT)

/** The pace dragged from the small readouts and held over the hidden readouts, about to hide. */
@PreviewLightDark
@Composable
private fun DraggedPreview() = ReadoutLayoutContentPreview(
    previewReadoutLayout,
    ReadoutDrag(
        Readout.PACE,
        previewRect(LocalDensity.current, 24.dp, 318.dp),
        Offset.Zero,
        DropTarget.HiddenReadouts,
    ),
)

/** The pace dragged from the small readouts and held over the headline, about to swap with it. */
@PreviewLightDark
@Composable
private fun OverHeadlinePreview() = ReadoutLayoutContentPreview(
    previewReadoutLayout,
    ReadoutDrag(
        Readout.PACE,
        previewRect(LocalDensity.current, 96.dp, 24.dp),
        Offset.Zero,
        DropTarget.Headline,
    ),
)

/** Gives a small readout pill's rect, in px at [density], at [left] and [top] in the drag area. */
private fun previewRect(density: Density, left: Dp, top: Dp) = with(density) {
    Rect(Offset(left.toPx(), top.toPx()), DpSize(176.dp, 56.dp).toSize())
}
