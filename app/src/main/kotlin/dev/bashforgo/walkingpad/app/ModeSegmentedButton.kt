package dev.bashforgo.walkingpad.app

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.lib.model.Mode

/**
 * The treadmill's [mode]: manual or auto. In standby, one Wake segment instead, as a mode write
 * wakes the treadmill; in child lock, disabled, as the treadmill ignores mode writes then.
 */
@Composable
fun ModeSegmentedButton(
    mode: Mode?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onModeChange: (Mode) -> Unit = {},
    onWake: () -> Unit = {},
) {
    if (mode == Mode.STANDBY) {
        LabeledSegmentedButton(
            stringResource(R.string.settings_mode),
            WAKE_OPTIONS,
            mode,
            modifier,
            enabled = { enabled },
            onSelect = { onWake() },
        )
    } else {
        LabeledSegmentedButton(
            stringResource(R.string.settings_mode),
            MODE_OPTIONS,
            mode,
            modifier,
            enabled = { enabled && mode != Mode.CHILD_LOCK },
            onSelect = onModeChange,
        )
    }
}

private val MODE_OPTIONS: Map<Mode, Int> =
    mapOf(Mode.MANUAL to R.string.settings_mode_manual, Mode.AUTO to R.string.settings_mode_auto)

private val WAKE_OPTIONS: Map<Mode, Int> = mapOf(Mode.MANUAL to R.string.settings_wake)

@PreviewLightDark
@Composable
private fun ModeSegmentedButtonPreview() = Theme { Surface { ModeSegmentedButton(Mode.AUTO) } }

@PreviewLightDark
@Composable
private fun StandbyPreview() = Theme { Surface { ModeSegmentedButton(Mode.STANDBY) } }
