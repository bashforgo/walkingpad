package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Mode

/**
 * The treadmill's [mode]: manual or auto. In standby, one Wake segment instead, as a mode write
 * wakes the treadmill; in child lock, disabled, as the treadmill ignores mode writes then. With the
 * [handrail] up, disabled under a hint, as the treadmill refuses auto mode then.
 */
@Composable
fun ModeSegmentedButton(
    mode: Mode?,
    handrail: Handrail?,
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
        val isHandrailUp = handrail == Handrail.UP
        Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LabeledSegmentedButton(
                stringResource(R.string.settings_mode),
                MODE_OPTIONS,
                mode,
                enabled = { enabled && mode != Mode.CHILD_LOCK && !isHandrailUp },
                onSelect = onModeChange,
            )
            if (isHandrailUp) {
                Text(
                    stringResource(R.string.settings_mode_handrail_up),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

private val MODE_OPTIONS: Map<Mode, Int> =
    mapOf(Mode.MANUAL to R.string.settings_mode_manual, Mode.AUTO to R.string.settings_mode_auto)

private val WAKE_OPTIONS: Map<Mode, Int> = mapOf(Mode.MANUAL to R.string.settings_wake)

@PreviewLightDark
@Composable
private fun ModeSegmentedButtonPreview() =
    Theme { Surface { ModeSegmentedButton(Mode.AUTO, Handrail.DOWN) } }

@PreviewLightDark
@Composable
private fun HandrailUpPreview() =
    Theme { Surface { ModeSegmentedButton(Mode.MANUAL, Handrail.UP) } }

@PreviewLightDark
@Composable
private fun StandbyPreview() = Theme {
    Surface { ModeSegmentedButton(Mode.STANDBY, Handrail.DOWN) }
}
