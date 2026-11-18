package dev.bashforgo.walkingpad.app.ui.treadmill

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
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.LongPressButton
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.ui.Theme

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
    val holdForStandbyText = stringResource(R.string.treadmill_hold_for_standby)
    LongPressButton(
        onTap = onTap,
        onLongPress = onLongPress,
        modifier = modifier.fillMaxWidth().height(BELT_BUTTON_HEIGHT),
        enabled = enabled,
        longPressDescription = holdForStandbyText.takeIf { startStopButtonState.canPress },
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val labelText = when (startStopButtonState) {
                StartStopButtonState.Start -> stringResource(R.string.treadmill_start)

                StartStopButtonState.Stop -> stringResource(R.string.treadmill_stop)

                is StartStopButtonState.Countdown ->
                    stringResource(
                        R.string.treadmill_countdown,
                        startStopButtonState.numberOfSecondsToStart,
                    )

                StartStopButtonState.RampingDown -> stringResource(R.string.treadmill_ramping_down)

                StartStopButtonState.Cooldown -> stringResource(R.string.treadmill_cooldown)

                StartStopButtonState.SafetyPinOut ->
                    stringResource(R.string.treadmill_safety_pin_out)

                StartStopButtonState.Unavailable -> stringResource(R.string.treadmill_no_value)
            }
            Text(labelText, style = MaterialTheme.typography.displaySmall)
            if (startStopButtonState.canPress) {
                Text(holdForStandbyText, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun StartStopButtonPreview(startStopButtonState: StartStopButtonState) = Theme {
    StartStopButton(
        startStopButtonState,
        enabled = startStopButtonState.canPress,
        onTap = {},
        onLongPress = {},
    )
}

@PreviewLightDark
@Composable
private fun StartPreview() = StartStopButtonPreview(StartStopButtonState.Start)

@PreviewLightDark
@Composable
private fun StopPreview() = StartStopButtonPreview(StartStopButtonState.Stop)

@PreviewLightDark
@Composable
private fun CountdownPreview() =
    StartStopButtonPreview(StartStopButtonState.Countdown(numberOfSecondsToStart = 2))

@PreviewLightDark
@Composable
private fun RampingDownPreview() = StartStopButtonPreview(StartStopButtonState.RampingDown)

@PreviewLightDark
@Composable
private fun CooldownPreview() = StartStopButtonPreview(StartStopButtonState.Cooldown)

@PreviewLightDark
@Composable
private fun SafetyPinOutPreview() = StartStopButtonPreview(StartStopButtonState.SafetyPinOut)

@PreviewLightDark
@Composable
private fun UnavailablePreview() = StartStopButtonPreview(StartStopButtonState.Unavailable)
