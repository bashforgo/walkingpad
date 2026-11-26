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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.DIMMED_ALPHA
import dev.bashforgo.walkingpad.app.ui.SoleLongPressButton
import dev.bashforgo.walkingpad.app.ui.SoleTapButton
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.preview.previewNormal
import dev.bashforgo.walkingpad.app.units.Speed
import dev.bashforgo.walkingpad.lib.model.ErrorCode

/**
 * What the treadmill is doing: the readouts and the belt controls, or the one action its condition
 * allows, or its error.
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
    val treadmillView = treadmillUiState.treadmillView
    val isLive = treadmillUiState is TreadmillUiState.Live
    Column(
        modifier = modifier.fillMaxSize().padding(Spacing.Large),
        verticalArrangement = Arrangement.spacedBy(Spacing.Large),
    ) {
        when (treadmillView) {
            null -> Unit

            TreadmillView.Standby -> SoleLongPressButton(
                painterResource(R.drawable.ic_power_settings_new),
                stringResource(R.string.treadmill_hold_to_power_on),
                stringResource(R.string.treadmill_power_on),
                enabled = isLive,
                onPowerOn,
                Modifier.weight(1f).fillMaxWidth(),
            )

            TreadmillView.ChildLocked -> SoleLongPressButton(
                painterResource(R.drawable.ic_lock_open),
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
                painterResource(R.drawable.ic_stop),
                stringResource(R.string.treadmill_stop_calibration),
                enabled = isLive,
                onStopCalibration,
                Modifier.weight(1f).fillMaxWidth(),
            )

            is TreadmillView.Normal -> {
                Readouts(
                    treadmillView.readoutValues,
                    treadmillView.readoutLayout,
                    Modifier.weight(1f).alpha(if (isLive) 1f else DIMMED_ALPHA),
                )
                BeltControls(
                    treadmillView.startStopButtonState,
                    treadmillView.canChangeSpeed,
                    treadmillView.selectedSpeed,
                    treadmillView.readoutValues.unitSystem,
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
private fun RunningPreview() = TreadmillContentPreview(
    TreadmillUiState.Live(previewNormal),
)

@PreviewLightDark
@Composable
private fun ReadyPreview() {
    TreadmillContentPreview(
        TreadmillUiState.Live(
            previewNormal.copy(
                readoutValues = previewNormal.readoutValues.copy(
                    speed = Speed(0.0),
                    calories = null,
                ),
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
