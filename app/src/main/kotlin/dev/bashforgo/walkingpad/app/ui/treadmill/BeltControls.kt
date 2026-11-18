package dev.bashforgo.walkingpad.app.ui.treadmill

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.StartStopButtonState
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewNormal

internal val BELT_BUTTON_HEIGHT = 120.dp

/**
 * Speed +/- and start/stop for a treadmill out of standby. A press on +/- sends immediately;
 * long-pressed, it moves the target speed and sends it on release. The speed callbacks return
 * whether the new speed is at a limit, for a stronger haptic. Holding start/stop powers
 * the treadmill off.
 * None takes a press unless [enabled]; start/stop only where [StartStopButtonState.canPress].
 */
@Composable
fun BeltControls(
    treadmillView: TreadmillView.Normal,
    enabled: Boolean,
    onStepSpeed: (Int) -> Boolean,
    onStepTargetSpeed: (Int) -> Boolean,
    onSendTargetSpeed: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onPowerOff: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.Large)) {
        SpeedButtons(
            treadmillView,
            enabled = enabled && treadmillView.canChangeSpeed,
            onStepSpeed,
            onStepTargetSpeed,
            onSendTargetSpeed,
        )
        StartStopButton(
            treadmillView.startStopButtonState,
            enabled = enabled && treadmillView.startStopButtonState.canPress,
            onTap = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                when (treadmillView.startStopButtonState) {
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
        )
    }
}

@PreviewLightDark
@Composable
private fun BeltControlsPreview() = Theme {
    Surface {
        BeltControls(
            previewNormal,
            enabled = true,
            onStepSpeed = { false },
            onStepTargetSpeed = { false },
            onSendTargetSpeed = {},
            onStart = {},
            onStop = {},
            onPowerOff = {},
        )
    }
}
