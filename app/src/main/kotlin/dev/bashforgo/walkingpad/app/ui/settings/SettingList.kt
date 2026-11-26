package dev.bashforgo.walkingpad.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.ui.LabeledSegmentedButton
import dev.bashforgo.walkingpad.app.ui.OutlinedActionButton
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.previewSettings
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

/**
 * Every setting of [settingsUiState], each sent immediately when it changes, a speed on release.
 * The sensitivity grows in under the mode, with its gap inside, so the rest slides down.
 */
@Composable
fun SettingList(
    settingsUiState: SettingsUiState,
    onModeChange: (Mode) -> Unit,
    onPowerOn: () -> Unit,
    onStartupSpeedChange: (TreadmillSpeed) -> Unit,
    onMaximumWalkingSpeedChange: (TreadmillSpeed) -> Unit,
    onMaximumSpeedChange: (TreadmillSpeed) -> Unit,
    onSensitivityChange: (Sensitivity) -> Unit,
    onChildLockChange: (Boolean) -> Unit,
    onPanelChange: (Set<PanelReadout>) -> Unit,
    onUnitSystemChange: (UnitSystem) -> Unit,
    onOpenAdvancedSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canWrite = settingsUiState.canWrite
    var areSpeedsExpanded by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.ExtraLarge)) {
        Column {
            ModeSegmentedButton(
                settingsUiState.mode,
                settingsUiState.canSetAuto,
                enabled = settingsUiState.canSetMode,
                onModeChange = onModeChange,
                onPowerOn = onPowerOn,
            )
            AnimatedVisibility(settingsUiState.mode == Mode.AUTO) {
                LabeledSegmentedButton(
                    stringResource(R.string.settings_sensitivity),
                    SENSITIVITY_STRING_IDS,
                    settingsUiState.sensitivity,
                    Modifier.padding(top = Spacing.ExtraLarge),
                    enabled = { canWrite },
                    onSelect = onSensitivityChange,
                )
            }
        }
        SpeedSettings(
            settingsUiState.startupSpeed,
            settingsUiState.maximumWalkingSpeed,
            settingsUiState.maximumSpeed,
            // The settings' own unit, so a change shows with its write.
            settingsUiState.unitSystem ?: UnitSystem.METRIC,
            enabled = canWrite,
            expanded = areSpeedsExpanded,
            onStartupSpeedChange = onStartupSpeedChange,
            onMaximumWalkingSpeedChange = onMaximumWalkingSpeedChange,
            onMaximumSpeedChange = onMaximumSpeedChange,
            onExpandedChange = { expanded -> areSpeedsExpanded = expanded },
        )
        LabeledSegmentedButton(
            stringResource(R.string.settings_child_lock),
            CHILD_LOCK_STRING_IDS,
            settingsUiState.isChildLockOn,
            enabled = { settingsUiState.canSetChildLock },
            onSelect = onChildLockChange,
        )
        PanelSegmentedButtons(settingsUiState.panel, enabled = canWrite, onChange = onPanelChange)
        LabeledSegmentedButton(
            stringResource(R.string.settings_unit_system),
            UNIT_SYSTEM_STRING_IDS,
            settingsUiState.unitSystem,
            enabled = { canWrite },
            onSelect = onUnitSystemChange,
        )
        OutlinedActionButton(onClick = onOpenAdvancedSettings, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_advanced))
        }
    }
}

private val SENSITIVITY_STRING_IDS: Map<Sensitivity, Int> = mapOf(
    Sensitivity.LOW to R.string.settings_sensitivity_low,
    Sensitivity.MEDIUM to R.string.settings_sensitivity_medium,
    Sensitivity.HIGH to R.string.settings_sensitivity_high,
)

private val CHILD_LOCK_STRING_IDS: Map<Boolean, Int> =
    mapOf(false to R.string.settings_child_lock_off, true to R.string.settings_child_lock_on)

private val UNIT_SYSTEM_STRING_IDS: Map<UnitSystem, Int> = mapOf(
    UnitSystem.METRIC to R.string.settings_unit_system_metric,
    UnitSystem.IMPERIAL to R.string.settings_unit_system_imperial,
)

@PreviewLightDark
@Composable
private fun SettingListPreview() = Theme {
    Surface {
        SettingList(
            previewSettings,
            onModeChange = {},
            onPowerOn = {},
            onStartupSpeedChange = {},
            onMaximumWalkingSpeedChange = {},
            onMaximumSpeedChange = {},
            onSensitivityChange = {},
            onChildLockChange = {},
            onPanelChange = {},
            onUnitSystemChange = {},
            onOpenAdvancedSettings = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun CooldownPreview() = Theme {
    Surface {
        SettingList(
            previewSettings.copy(phase = Phase.Cooldown),
            onModeChange = {},
            onPowerOn = {},
            onStartupSpeedChange = {},
            onMaximumWalkingSpeedChange = {},
            onMaximumSpeedChange = {},
            onSensitivityChange = {},
            onChildLockChange = {},
            onPanelChange = {},
            onUnitSystemChange = {},
            onOpenAdvancedSettings = {},
        )
    }
}
