package dev.bashforgo.walkingpad.app.ui

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R

/**
 * A long-press-only [SoleActionButton] (see [LongPressButton]) that calls [onLongPress] on a long
 * press, if [enabled]. [onLongPressLabel] describes it to accessibility services.
 */
@Composable
fun SoleLongPressButton(
    label: String,
    onLongPressLabel: String,
    enabled: Boolean,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    SoleActionButton(label, modifier) { buttonModifier, shape, content ->
        LongPressButton(
            onTap = null,
            onLongPress = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                onLongPress()
            },
            buttonModifier,
            enabled,
            shape,
            onLongPressLabel,
            content = content,
        )
    }
}

@PreviewLightDark
@Composable
private fun SoleLongPressButtonPreview() = Theme {
    Surface {
        SoleLongPressButton(
            stringResource(R.string.treadmill_hold_to_power_on),
            stringResource(R.string.treadmill_power_on),
            enabled = true,
            onLongPress = {},
        )
    }
}
