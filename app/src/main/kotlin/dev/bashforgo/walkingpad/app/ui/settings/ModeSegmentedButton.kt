package dev.bashforgo.walkingpad.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.LabeledSegmentedButton
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.lib.model.Handrail
import dev.bashforgo.walkingpad.lib.model.Mode

/**
 * The treadmill's [mode]: manual or auto. In standby, one Power on segment instead, as a mode
 * write powers on the treadmill. With the [handrail] up, disabled under a hint, as the treadmill
 * refuses auto mode then; [enabled] is the caller's, which knows the rest (child lock, say).
 */
@Composable
fun ModeSegmentedButton(
    mode: Mode?,
    handrail: Handrail?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onModeChange: (Mode) -> Unit = {},
    onPowerOn: () -> Unit = {},
) {
    val isStandby = mode == Mode.STANDBY
    val canSetAuto = handrail?.canSetMode(Mode.AUTO) ?: true
    val isHintShown = !isStandby && !canSetAuto
    Column(modifier) {
        if (isStandby) {
            LabeledSegmentedButton(
                stringResource(R.string.settings_mode),
                POWER_ON_OPTIONS,
                mode,
                enabled = { enabled },
                onSelect = { onPowerOn() },
            )
        } else {
            LabeledSegmentedButton(
                stringResource(R.string.settings_mode),
                MODE_OPTIONS,
                mode,
                enabled = { enabled && canSetAuto },
                onSelect = onModeChange,
            )
        }
        AnimatedVisibility(isHintShown) {
            Text(
                stringResource(R.string.settings_mode_handrail_up),
                Modifier.padding(top = 8.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

private val MODE_OPTIONS: Map<Mode, Int> =
    mapOf(Mode.MANUAL to R.string.settings_mode_manual, Mode.AUTO to R.string.settings_mode_auto)

private val POWER_ON_OPTIONS: Map<Mode, Int> = mapOf(Mode.MANUAL to R.string.settings_power_on)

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
