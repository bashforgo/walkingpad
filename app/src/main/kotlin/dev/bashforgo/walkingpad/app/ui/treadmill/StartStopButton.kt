package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.LongPressButton
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * A button of [shape] showing a circle icon in every state. A tap calls [onStart] or [onStop], as
 * [startStopButtonState] says; holding it calls [onPowerOff]. Both only if [enabled]. Only
 * accessibility services hear [startStopButtonState].
 */
@Composable
fun StartStopButton(
    startStopButtonState: StartStopButtonState,
    enabled: Boolean,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onPowerOff: () -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val description = when (startStopButtonState) {
        StartStopButtonState.Start -> stringResource(R.string.treadmill_start)

        StartStopButtonState.Stop -> stringResource(R.string.treadmill_stop)

        is StartStopButtonState.Countdown ->
            stringResource(
                R.string.treadmill_countdown,
                startStopButtonState.numberOfSecondsToStart,
            )

        StartStopButtonState.RampingDown -> stringResource(R.string.treadmill_ramping_down)

        StartStopButtonState.Cooldown -> stringResource(R.string.treadmill_cooldown)

        StartStopButtonState.SafetyPinOut -> stringResource(R.string.treadmill_safety_pin_out)

        StartStopButtonState.Unavailable -> stringResource(R.string.treadmill_no_value)
    }
    LongPressButton(
        onTap = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
            when (startStopButtonState) {
                StartStopButtonState.Start -> onStart()

                StartStopButtonState.Stop -> onStop()

                is StartStopButtonState.Countdown,
                StartStopButtonState.RampingDown,
                StartStopButtonState.Cooldown,
                StartStopButtonState.SafetyPinOut,
                StartStopButtonState.Unavailable,
                -> Unit
            }
        },
        onLongPress = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onPowerOff()
        },
        modifier = modifier
            .height(BELT_BUTTON_HEIGHT)
            .semantics { contentDescription = description },
        enabled = enabled,
        shape = shape,
        longPressDescription = stringResource(R.string.treadmill_hold_for_standby)
            .takeIf { startStopButtonState.canPress },
    ) {
        Icon(
            painterResource(R.drawable.ic_circle),
            contentDescription = null,
            Modifier.size(BELT_ICON_SIZE),
        )
    }
}

@Composable
private fun StartStopButtonPreview(startStopButtonState: StartStopButtonState) = Theme {
    Surface {
        StartStopButton(
            startStopButtonState,
            enabled = startStopButtonState.canPress,
            onStart = {},
            onStop = {},
            onPowerOff = {},
            RectangleShape,
            Modifier.width(120.dp),
        )
    }
}

@PreviewLightDark
@Composable
private fun EnabledPreview() = StartStopButtonPreview(StartStopButtonState.Start)

@PreviewLightDark
@Composable
private fun DisabledPreview() =
    StartStopButtonPreview(StartStopButtonState.Countdown(numberOfSecondsToStart = 2))
