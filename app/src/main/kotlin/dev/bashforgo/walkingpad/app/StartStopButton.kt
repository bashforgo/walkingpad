package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark

/**
 * Shows [startStopButtonState]; [onTap] on a tap, [onLongPress] on a long press, both only if
 * [enabled].
 */
@Composable
fun StartStopButton(
    startStopButtonState: StartStopButtonState,
    enabled: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val holdForStandby = stringResource(R.string.workout_hold_for_standby)
    LongPressButton(
        onTap = onTap,
        onLongPress = onLongPress,
        modifier = modifier.fillMaxWidth().height(BELT_BUTTON_HEIGHT),
        enabled = enabled,
        onLongPressLabel = holdForStandby.takeIf { startStopButtonState.takesPress },
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val label = when (startStopButtonState) {
                StartStopButtonState.Start -> stringResource(R.string.workout_start)

                StartStopButtonState.Stop -> stringResource(R.string.workout_stop)

                is StartStopButtonState.Countdown ->
                    stringResource(
                        R.string.workout_countdown,
                        startStopButtonState.numberOfSecondsToStart,
                    )

                StartStopButtonState.RampingDown -> stringResource(R.string.workout_ramping_down)

                StartStopButtonState.CoolingDown -> stringResource(R.string.workout_cooling_down)

                StartStopButtonState.SafetyPinOut -> stringResource(R.string.workout_safety_pin_out)

                StartStopButtonState.Unavailable -> stringResource(R.string.workout_no_value)
            }
            Text(label, style = MaterialTheme.typography.displaySmall)
            if (startStopButtonState.takesPress) {
                Text(holdForStandby, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun StartStopButtonPreview() = Theme {
    StartStopButton(
        StartStopButtonState.Countdown(numberOfSecondsToStart = 2),
        enabled = false,
        onTap = {},
        onLongPress = {},
    )
}
