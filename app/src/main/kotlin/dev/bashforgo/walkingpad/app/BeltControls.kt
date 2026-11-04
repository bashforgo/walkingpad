package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp

/** The height of every belt control button. */
internal val BELT_BUTTON_HEIGHT = 120.dp

/**
 * Speed +/- and start/stop for an awake treadmill. A press on +/- sends at once; long-pressed, it
 * moves the target speed and sends it on release. The speed callbacks return whether the new
 * speed is at a limit, for a stronger haptic. Holding start/stop puts the treadmill into standby.
 * None takes a press unless [enabled]; start/stop only where [StartStopButtonState.takesPress].
 */
@Composable
fun BeltControls(
    treadmillView: TreadmillView.Awake,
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
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SpeedButtons(
            treadmillView,
            enabled = enabled && treadmillView.canChangeSpeed,
            onStepSpeed,
            onStepTargetSpeed,
            onSendTargetSpeed,
        )
        StartStopButton(
            treadmillView.startStopButtonState,
            enabled = enabled && treadmillView.startStopButtonState.takesPress,
            onTap = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                when (treadmillView.startStopButtonState) {
                    StartStopButtonState.Start -> onStart()

                    StartStopButtonState.Stop -> onStop()

                    is StartStopButtonState.Countdown,
                    StartStopButtonState.RampingDown,
                    StartStopButtonState.CoolingDown,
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
            previewAwake,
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
