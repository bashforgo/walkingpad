package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.bashforgo.walkingpad.app.history.History
import dev.bashforgo.walkingpad.app.treadmill.Treadmill
import dev.bashforgo.walkingpad.app.ui.treadmill.Readout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import dev.bashforgo.walkingpad.app.ui.treadmill.StoredReadoutLayout
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ReadoutLayoutViewModel : ViewModel() {
    /** Null until read. */
    val uiState: StateFlow<ReadoutLayoutUiState?> =
        combine(
            StoredReadoutLayout.readoutLayouts,
            Treadmill.state,
            History.segmentedOpenWorkout,
        ) { readoutLayout, treadmillState, segmentedOpenWorkout ->
            ReadoutLayoutUiState.fromTreadmillState(
                readoutLayout,
                treadmillState,
                segmentedOpenWorkout?.currentBout,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), initialValue = null)

    fun hide(readout: Readout) = update { readoutLayout -> readoutLayout.hide(readout) }

    fun show(readout: Readout) = update { readoutLayout -> readoutLayout.show(readout) }

    fun makeHeadline(readout: Readout) =
        update { readoutLayout -> readoutLayout.withHeadline(readout) }

    fun drop(readout: Readout, dropTarget: DropTarget) =
        update { readoutLayout -> dropTarget.dropped(readout, readoutLayout) }

    private fun update(transform: (ReadoutLayout) -> ReadoutLayout) {
        viewModelScope.launch { StoredReadoutLayout.update(transform) }
    }
}
