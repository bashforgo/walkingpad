package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.lib.model.BeltState
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.Speed

/** The treadmill, live, with its controls. */
@Composable
fun WorkoutScreen(modifier: Modifier = Modifier, viewModel: WorkoutViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    WorkoutContent(
        state,
        onStepSpeed = viewModel::stepSpeed,
        onStepTargetSpeed = viewModel::stepTargetSpeed,
        onSendTargetSpeed = viewModel::sendTargetSpeed,
        onStart = viewModel::start,
        onStop = viewModel::stop,
        onPowerOff = viewModel::powerOff,
        onPowerOn = viewModel::powerOn,
        modifier = modifier,
    )
}

/**
 * [WorkoutScreen] without its `ViewModel`, so it previews. The speed callbacks return whether the
 * new speed is at a limit, for a stronger haptic.
 */
@Composable
private fun WorkoutContent(
    state: WorkoutUiState,
    onStepSpeed: (Int) -> Boolean,
    onStepTargetSpeed: (Int) -> Boolean,
    onSendTargetSpeed: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onPowerOff: () -> Unit,
    onPowerOn: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val treadmill = state.treadmill
    val belt = when (treadmill) {
        TreadmillUiState.Unknown -> null
        is TreadmillUiState.Live -> treadmill.belt
        is TreadmillUiState.LastSeen -> treadmill.belt
    }
    val isLive = treadmill is TreadmillUiState.Live
    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LinkIndicator(state.linkState)
        when (belt) {
            null -> Unit

            Belt.Standby -> PowerButton(
                enabled = isLive,
                onPowerOn,
                Modifier.weight(1f).fillMaxWidth(),
            )

            is Belt.Awake -> {
                Readouts(belt, Modifier.weight(1f).alpha(if (isLive) 1f else DIMMED_ALPHA))
                BeltControls(
                    belt,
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

/** Material's disabled alpha, for the last readings before the link went down. */
private const val DIMMED_ALPHA = 0.38f

@Composable
private fun WorkoutContentPreview(state: WorkoutUiState) = Theme {
    Surface {
        WorkoutContent(
            state,
            onStepSpeed = { false },
            onStepTargetSpeed = { false },
            onSendTargetSpeed = {},
            onStart = {},
            onStop = {},
            onPowerOff = {},
            onPowerOn = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun WalkingPreview() = WorkoutContentPreview(
    WorkoutUiState(LinkState.Up(previewStatus), TreadmillUiState.Live(previewAwake)),
)

@PreviewLightDark
@Composable
private fun ReadyPreview() {
    val ready = previewStatus.copy(beltState = BeltState.READY, speed = Speed(0.0))
    WorkoutContentPreview(
        WorkoutUiState(
            LinkState.Up(ready),
            TreadmillUiState.Live(
                previewAwake.copy(
                    status = ready,
                    calories = null,
                    startStop = StartStop.Start,
                    canChangeSpeed = false,
                ),
            ),
        ),
    )
}

@PreviewLightDark
@Composable
private fun StandbyPreview() {
    val standby = previewStatus.copy(beltState = BeltState.STANDBY, mode = Mode.STANDBY)
    WorkoutContentPreview(
        WorkoutUiState(LinkState.Up(standby), TreadmillUiState.Live(Belt.Standby)),
    )
}

@PreviewLightDark
@Composable
private fun LinkDownPreview() = WorkoutContentPreview(
    WorkoutUiState(
        LinkState.Down(IllegalStateException("GATT 133")),
        TreadmillUiState.LastSeen(previewAwake),
    ),
)
