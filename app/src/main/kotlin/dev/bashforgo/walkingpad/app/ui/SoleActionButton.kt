package dev.bashforgo.walkingpad.app.ui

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R

private val SOLE_ACTION_BUTTON_SIZE = 240.dp

/**
 * One big round button showing [label], the only action in a state that allows nothing else
 * (standby, child lock, calibration): [onTap] on a tap, [onLongPress] on a
 * long press, both only if [enabled]. [onLongPressLabel] describes the long press to
 * accessibility services.
 */
@Composable
fun SoleActionButton(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit = {},
    onLongPress: () -> Unit = {},
    onLongPressLabel: String? = null,
) {
    val hapticFeedback = LocalHapticFeedback.current
    Box(modifier, contentAlignment = Alignment.Center) {
        LongPressButton(
            onTap = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onTap()
            },
            onLongPress = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPress()
            },
            modifier = Modifier.size(SOLE_ACTION_BUTTON_SIZE),
            enabled = enabled,
            shape = CircleShape,
            onLongPressLabel = onLongPressLabel,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun SoleActionButtonPreview() = Theme {
    Surface {
        SoleActionButton(stringResource(R.string.treadmill_hold_to_power_on), enabled = true)
    }
}
