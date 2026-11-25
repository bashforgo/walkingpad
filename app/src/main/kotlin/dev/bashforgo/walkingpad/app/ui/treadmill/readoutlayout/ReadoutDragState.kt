package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerInputScope
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * The readout layout screen's drags: the [readoutDrag] under way, from its start until it's in its
 * place after the drop, if any, and where the readout pills were placed ([placedReadoutPills]).
 */
class ReadoutDragState(readoutDrag: ReadoutDrag? = null) {
    var readoutDrag by mutableStateOf(readoutDrag)
        private set

    val placedReadoutPills = PlacedReadoutPills()

    /**
     * Drags readout pills by a finger on [pointerInputScope], one at a time, over the stored
     * readout layout ([currentReadoutLayout]): a long press on a small or hidden readout's pill
     * starts its drag ([onDragStart]), and letting go drops it ([onDrop]). Every finger's changes
     * are consumed during the drag, ahead of the readout pills and the scroll, so no tap, scroll or
     * second finger acts meanwhile; so are those of a press while a dropped readout pill moves to
     * its place, which starts nothing.
     */
    suspend fun dragReadoutPills(
        pointerInputScope: PointerInputScope,
        currentReadoutLayout: () -> ReadoutLayout,
        onDragStart: () -> Unit,
        onDrop: (Readout, DropTarget) -> Unit,
    ) = coroutineScope {
        /** Where a dropped readout pill moves to its place, outside the pointer's own scope. */
        val dropScope = this
        pointerInputScope.awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (readoutDrag != null) {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach(PointerInputChange::consume)
                } while (event.changes.any(PointerInputChange::pressed))
                return@awaitEachGesture
            }
            val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            val drag =
                ReadoutDrag.start(longPress.position, placedReadoutPills, currentReadoutLayout())
                    ?: return@awaitEachGesture
            readoutDrag = drag
            onDragStart()
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach(PointerInputChange::consume)
                val change = event.changes.find { change -> change.id == longPress.id }
                val isPressed = change?.pressed ?: false
                if (isPressed) {
                    drag.moveTo(change.position, placedReadoutPills, currentReadoutLayout())
                }
            } while (isPressed)
            dropScope.launch {
                try {
                    drag.drop(placedReadoutPills, currentReadoutLayout, onDrop)
                } finally {
                    readoutDrag = null
                }
            }
        }
    }
}
