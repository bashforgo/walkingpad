package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.ErrorCode
import dev.bashforgo.walkingpad.lib.model.Speed

/** The treadmill, live, with its controls; [onOpenSettings] from its settings button. */
@Composable
fun WorkoutScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutViewModel = viewModel(),
) {
    val workoutUiState by viewModel.uiState.collectAsStateWithLifecycle()
    WorkoutContent(
        workoutUiState,
        onStepSpeed = viewModel::stepSpeed,
        onStepTargetSpeed = viewModel::stepTargetSpeed,
        onSendTargetSpeed = viewModel::sendTargetSpeed,
        onStart = viewModel::start,
        onStop = viewModel::stop,
        onStopCalibration = viewModel::stopCalibration,
        onTurnOffChildLock = viewModel::turnOffChildLock,
        onPowerOff = viewModel::powerOff,
        onPowerOn = viewModel::powerOn,
        onOpenSettings = onOpenSettings,
        modifier = modifier,
    )
}

/**
 * [WorkoutScreen] without its `ViewModel`, so it previews. The speed callbacks return whether the
 * new speed is at a limit, for a stronger haptic.
 */
@Composable
private fun WorkoutContent(
    workoutUiState: WorkoutUiState,
    onStepSpeed: (Int) -> Boolean,
    onStepTargetSpeed: (Int) -> Boolean,
    onSendTargetSpeed: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onStopCalibration: () -> Unit,
    onTurnOffChildLock: () -> Unit,
    onPowerOff: () -> Unit,
    onPowerOn: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val treadmillUiState = workoutUiState.treadmillUiState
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
        LinkBar(workoutUiState.linkState) {
            // The error shows alone.
            if (treadmillView !is TreadmillView.Error) SettingsButton(onOpenSettings)
        }
        when (treadmillView) {
            null -> Unit

            TreadmillView.Standby -> SoleActionButton(
                stringResource(R.string.workout_hold_to_wake),
                enabled = isLive,
                Modifier.weight(1f).fillMaxWidth(),
                onLongPress = onPowerOn,
                onLongPressLabel = stringResource(R.string.workout_power),
            )

            TreadmillView.ChildLocked -> SoleActionButton(
                stringResource(R.string.workout_hold_to_unlock),
                enabled = isLive,
                Modifier.weight(1f).fillMaxWidth(),
                onLongPress = onTurnOffChildLock,
                onLongPressLabel = stringResource(R.string.workout_turn_off_child_lock),
            )

            is TreadmillView.Error -> ErrorCodeNotice(
                treadmillView.errorCode,
                Modifier.weight(1f).fillMaxWidth().alpha(if (isLive) 1f else DIMMED_ALPHA),
            )

            // A tap, as for any stop of a running belt.
            TreadmillView.Calibrating -> SoleActionButton(
                stringResource(R.string.workout_stop_calibration),
                enabled = isLive,
                Modifier.weight(1f).fillMaxWidth(),
                onTap = onStopCalibration,
            )

            is TreadmillView.Awake -> {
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
private fun SettingsButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Filled.Settings, stringResource(R.string.workout_settings))
    }
}

/** Material's disabled alpha, for what was last seen before the link went down. */
internal const val DIMMED_ALPHA = 0.38f

@Composable
private fun WorkoutContentPreview(workoutUiState: WorkoutUiState) = Theme {
    Surface {
        WorkoutContent(
            workoutUiState,
            onStepSpeed = { false },
            onStepTargetSpeed = { false },
            onSendTargetSpeed = {},
            onStart = {},
            onStop = {},
            onStopCalibration = {},
            onTurnOffChildLock = {},
            onPowerOff = {},
            onPowerOn = {},
            onOpenSettings = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun WalkingPreview() = WorkoutContentPreview(
    WorkoutUiState(LinkState.Up, TreadmillUiState.Live(previewAwake)),
)

@PreviewLightDark
@Composable
private fun ReadyPreview() {
    val ready = previewStatus.copy(beltState = BeltState.READY, speed = Speed(0.0))
    WorkoutContentPreview(
        WorkoutUiState(
            LinkState.Up,
            TreadmillUiState.Live(
                previewAwake.copy(
                    status = ready,
                    calories = null,
                    startStopButtonState = StartStopButtonState.Start,
                    canChangeSpeed = false,
                ),
            ),
        ),
    )
}

@PreviewLightDark
@Composable
private fun StandbyPreview() {
    WorkoutContentPreview(
        WorkoutUiState(LinkState.Up, TreadmillUiState.Live(TreadmillView.Standby)),
    )
}

@PreviewLightDark
@Composable
private fun ChildLockedPreview() = WorkoutContentPreview(
    WorkoutUiState(LinkState.Up, TreadmillUiState.Live(TreadmillView.ChildLocked)),
)

@PreviewLightDark
@Composable
private fun CalibratingPreview() = WorkoutContentPreview(
    WorkoutUiState(LinkState.Up, TreadmillUiState.Live(TreadmillView.Calibrating)),
)

@PreviewLightDark
@Composable
private fun ErrorPreview() = WorkoutContentPreview(
    WorkoutUiState(
        LinkState.Up,
        TreadmillUiState.Live(TreadmillView.Error(ErrorCode.LOW_VOLTAGE)),
    ),
)

@PreviewLightDark
@Composable
private fun LinkDownPreview() = WorkoutContentPreview(
    WorkoutUiState(
        LinkState.Down(IllegalStateException("GATT 133")),
        TreadmillUiState.LastSeen(previewAwake),
    ),
)
