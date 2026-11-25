package dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout

import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutLayout
import dev.bashforgo.walkingpad.app.ui.treadmill.ReadoutValues
import dev.bashforgo.walkingpad.app.ui.treadmill.standInReadoutValues

/**
 * The readout layout screen: the stored [readoutLayout], each readout's value from
 * [readoutValues], the treadmill's own or the stand-in readout values.
 */
data class ReadoutLayoutUiState(
    val readoutLayout: ReadoutLayout,
    val readoutValues: ReadoutValues,
) {
    companion object {
        /**
         * Returns the readout layout screen's UI state: [readoutLayout] over the readout values of
         * [treadmillState] with the history's [currentBout], or the stand-in readout values in
         * [treadmillState]'s unit system while it has none (no status yet, standby, child lock,
         * calibration, an error).
         */
        fun fromTreadmillState(
            readoutLayout: ReadoutLayout,
            treadmillState: TreadmillState,
            currentBout: CurrentBout?,
        ): ReadoutLayoutUiState {
            val readoutValues = ReadoutValues.fromTreadmillState(treadmillState, currentBout)
                ?: standInReadoutValues(treadmillState.unitSystem)
            return ReadoutLayoutUiState(readoutLayout, readoutValues)
        }
    }
}
