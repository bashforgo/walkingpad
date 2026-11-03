package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp

private val POWER_BUTTON_SIZE = 240.dp

/** One big round button that wakes the treadmill from standby on a long press. */
@Composable
fun PowerButton(enabled: Boolean, onPowerOn: () -> Unit, modifier: Modifier = Modifier) {
    val hapticFeedback = LocalHapticFeedback.current
    Box(modifier, contentAlignment = Alignment.Center) {
        LongPressButton(
            onTap = { hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey) },
            onLongPress = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                onPowerOn()
            },
            modifier = Modifier.size(POWER_BUTTON_SIZE),
            enabled = enabled,
            shape = CircleShape,
            onLongPressLabel = stringResource(R.string.workout_power),
        ) {
            Text(
                stringResource(R.string.workout_hold_to_wake),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun PowerButtonPreview() = Theme { Surface { PowerButton(enabled = true, onPowerOn = {}) } }
