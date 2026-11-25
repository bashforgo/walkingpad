package dev.bashforgo.walkingpad.app.ui.treadmill

import dev.bashforgo.walkingpad.app.history.CurrentBout
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.treadmill.TreadmillCondition
import dev.bashforgo.walkingpad.app.treadmill.TreadmillState
import dev.bashforgo.walkingpad.app.treadmill.extensions.canTakeSpeed
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.Limits
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/** What the treadmill is doing, as the treadmill screen shows it, and whether it's live. */
sealed interface TreadmillUiState {
    /** What the treadmill shows, live or last seen; null with no status yet. */
    val treadmillView: TreadmillView?

    /** No status yet. */
    data object Unknown : TreadmillUiState {
        override val treadmillView: TreadmillView? get() = null
    }

    /** Live: the controls work. */
    data class Live(override val treadmillView: TreadmillView) : TreadmillUiState

    /** What was last seen before the link went down: dimmed, the controls off. */
    data class LastSeen(override val treadmillView: TreadmillView) : TreadmillUiState

    companion object {
        /**
         * Returns the UI state from [treadmillState], [LastSeen] while it's stale: a view per
         * condition of the treadmill. The speed changes only while [Phase.Running].
         * [selectedSpeed], the readout values with the history's [currentBout], and the stored
         * [readoutLayout] go to [TreadmillView.Normal].
         */
        fun fromTreadmillState(
            treadmillState: TreadmillState,
            limits: Limits?,
            selectedSpeed: TreadmillSpeed?,
            currentBout: CurrentBout?,
            readoutLayout: ReadoutLayout?,
        ): TreadmillUiState {
            val phasedStatus = treadmillState.phasedStatus ?: return Unknown
            val treadmillView = when (val condition = phasedStatus.condition) {
                is TreadmillCondition.Error -> TreadmillView.Error(condition.errorCode)

                TreadmillCondition.Standby -> TreadmillView.Standby

                TreadmillCondition.ChildLocked -> TreadmillView.ChildLocked

                TreadmillCondition.Calibrating -> TreadmillView.Calibrating

                TreadmillCondition.Normal -> {
                    val (phase, status) = phasedStatus
                    val isSpeedChangeable =
                        phase == Phase.Running && limits != null && status.canTakeSpeed
                    val readoutValues =
                        ReadoutValues.fromTreadmillState(treadmillState, currentBout)
                    TreadmillView.Normal(
                        checkNotNull(readoutValues) {
                            "Readout values are null only outside the normal condition"
                        },
                        StartStopButtonState.fromPhasedStatus(phasedStatus),
                        canChangeSpeed = isSpeedChangeable,
                        selectedSpeed?.let(Speed::fromTreadmillSpeed),
                        readoutLayout,
                    )
                }
            }
            return if (treadmillState.isStale) LastSeen(treadmillView) else Live(treadmillView)
        }
    }
}
