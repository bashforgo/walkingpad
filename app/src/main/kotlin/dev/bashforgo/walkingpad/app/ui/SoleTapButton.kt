package dev.bashforgo.walkingpad.app.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R

/** A [SoleActionButton] that calls [onTap] on a tap, if [enabled]. */
@Composable
fun SoleTapButton(
    labelText: String,
    enabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    SoleActionButton(labelText, modifier) { buttonModifier, shape, content ->
        FilledTonalButton(
            onClick = {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.VirtualKey)
                onTap()
            },
            buttonModifier,
            enabled,
            shape,
            contentPadding = PaddingValues(),
        ) { content() }
    }
}

@PreviewLightDark
@Composable
private fun SoleTapButtonPreview() = Theme {
    Surface {
        SoleTapButton(
            stringResource(R.string.treadmill_stop_calibration),
            enabled = true,
            onTap = {},
        )
    }
}
