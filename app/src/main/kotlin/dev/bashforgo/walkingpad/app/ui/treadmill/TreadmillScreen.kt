package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.DIMMED_ALPHA
import dev.bashforgo.walkingpad.app.ui.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.SoleLongPressButton
import dev.bashforgo.walkingpad.app.ui.SoleTapButton
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewNormal
import dev.bashforgo.walkingpad.app.ui.previewStatus
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/**
 * What the treadmill is doing: the workout and its controls, or the one action its state allows.
 */
@Composable
fun TreadmillScreen(modifier: Modifier = Modifier, viewModel: TreadmillViewModel = viewModel()) {
    val treadmillUiState by viewModel.uiState.collectAsStateWithLifecycle()
    TreadmillContent(
        treadmillUiState,
        onStepSpeed = viewModel::stepSpeed,
        onStepTargetSpeed = viewModel::stepTargetSpeed,
        onSendTargetSpeed = viewModel::sendTargetSpeed,
        onStart = viewModel::start,
        onStop = viewModel::stop,
        onStopCalibration = viewModel::stopCalibration,
        onTurnOffChildLock = viewModel::turnOffChildLock,
        onPowerOff = viewModel::powerOff,
        onPowerOn = viewModel::powerOn,
        modifier = modifier,
    )
}

/**
 * [TreadmillScreen] without its `ViewModel`, so it previews. The speed callbacks return whether the
 * new speed is at a limit, for a stronger haptic.
 */
@Composable
private fun TreadmillContent(
    treadmillUiState: TreadmillUiState,
    onStepSpeed: (Int) -> Boolean,
    onStepTargetSpeed: (Int) -> Boolean,
    onSendTargetSpeed: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onStopCalibration: () -> Unit,
    onTurnOffChildLock: () -> Unit,
    onPowerOff: () -> Unit,
    onPowerOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val treadmillView = when (treadmillUiState) {
        TreadmillUiState.Unknown -> null
        is TreadmillUiState.Live -> treadmillUiState.treadmillView
        is TreadmillUiState.LastSeen -> treadmillUiState.treadmillView
    }
    val isLive = treadmillUiState is TreadmillUiState.Live
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        when (treadmillView) {
            null -> Unit

            TreadmillView.Standby -> SoleLongPressButton(
                stringResource(R.string.treadmill_hold_to_power_on),
                stringResource(R.string.treadmill_power_on),
                enabled = isLive,
                onPowerOn,
                Modifier.weight(1f).fillMaxWidth(),
            )

            TreadmillView.ChildLocked -> SoleLongPressButton(
                stringResource(R.string.treadmill_hold_to_unlock),
                stringResource(R.string.treadmill_turn_off_child_lock),
                enabled = isLive,
                onTurnOffChildLock,
                Modifier.weight(1f).fillMaxWidth(),
            )

            is TreadmillView.Error -> ErrorCodeNotice(
                treadmillView.errorCode,
                Modifier.weight(1f).fillMaxWidth().alpha(if (isLive) 1f else DIMMED_ALPHA),
            )

            // A tap, as for any stop of a running belt.
            TreadmillView.Calibrating -> SoleTapButton(
                stringResource(R.string.treadmill_stop_calibration),
                enabled = isLive,
                onStopCalibration,
                Modifier.weight(1f).fillMaxWidth(),
            )

            is TreadmillView.Normal -> {
                Readouts(treadmillView, Modifier.weight(1f).alpha(if (isLive) 1f else DIMMED_ALPHA))
                BeltControls(
                    treadmillView,
                    enabled = isLive,
                    onStepSpeed,
                    onStepTargetSpeed,
                    onSendTargetSpeed,
                    onStart,
                    onStop,
                    onPowerOff,
                )
            }
        }
    }
}

@Composable
private fun TreadmillContentPreview(treadmillUiState: TreadmillUiState) = Theme {
    Surface {
        TreadmillContent(
            treadmillUiState,
            onStepSpeed = { false },
            onStepTargetSpeed = { false },
            onSendTargetSpeed = {},
            onStart = {},
            onStop = {},
            onStopCalibration = {},
            onTurnOffChildLock = {},
            onPowerOff = {},
            onPowerOn = {},
        )
    }
}

@PreviewLandscape
@PreviewLightDark
@Composable
private fun WalkingPreview() = TreadmillContentPreview(
    TreadmillUiState.Live(previewNormal),
)

@PreviewLightDark
@Composable
private fun ReadyPreview() {
    val ready = previewStatus.copy(beltState = BeltState.READY, speed = TreadmillSpeed(0u))
    TreadmillContentPreview(
        TreadmillUiState.Live(
            previewNormal.copy(
                status = ready,
                calories = null,
                startStopButtonState = StartStopButtonState.Start,
                canChangeSpeed = false,
            ),
        ),
    )
}

@PreviewLightDark
@Composable
private fun StandbyPreview() {
    TreadmillContentPreview(TreadmillUiState.Live(TreadmillView.Standby))
}

@PreviewLightDark
@Composable
private fun ChildLockedPreview() = TreadmillContentPreview(
    TreadmillUiState.Live(TreadmillView.ChildLocked),
)

@PreviewLightDark
@Composable
private fun CalibratingPreview() = TreadmillContentPreview(
    TreadmillUiState.Live(TreadmillView.Calibrating),
)

@PreviewLightDark
@Composable
private fun ErrorPreview() = TreadmillContentPreview(
    TreadmillUiState.Live(TreadmillView.Error(ErrorCode.LOW_VOLTAGE)),
)

@PreviewLightDark
@Composable
private fun LastSeenPreview() = TreadmillContentPreview(
    TreadmillUiState.LastSeen(previewNormal),
)
