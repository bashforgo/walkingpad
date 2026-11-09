package dev.bashforgo.walkingpad.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.Phase
import dev.bashforgo.walkingpad.app.ui.LabeledSegmentedButton
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewSettings
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem

/**
 * Every setting of [settingsUiState], each sent as soon as it changes, a speed on release. One
 * write at a time. The settings wait for the device info; the mode doesn't, it's a control
 * request. Nothing during the cooldown: what the treadmill does then is untested. The sensitivity
 * grows in under the mode, with its gap inside, so the rest slides down.
 */
@Composable
fun SettingList(
    settingsUiState: SettingsUiState,
    onModeChange: (Mode) -> Unit,
    onPowerOn: () -> Unit,
    onStartupSpeedChange: (Speed) -> Unit,
    onMaxWalkingSpeedChange: (Speed) -> Unit,
    onMaxSpeedChange: (Speed) -> Unit,
    onSensitivityChange: (Sensitivity) -> Unit,
    onChildLockChange: (Boolean) -> Unit,
    onPanelChange: (Set<PanelReadout>) -> Unit,
    onUnitSystemChange: (UnitSystem) -> Unit,
    onOpenAdvancedSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isCooldown = settingsUiState.phase == Phase.Cooldown
    val canSetMode = settingsUiState.isLive && !settingsUiState.isWriting && !isCooldown
    val canWrite = canSetMode && !settingsUiState.isDeviceInfoNeeded
    var areSpeedsOpen by rememberSaveable { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        val canSetManual = canSetMode && settingsUiState.status?.canSetMode(Mode.MANUAL) ?: true
        Column {
            ModeSegmentedButton(
                settingsUiState.mode,
                settingsUiState.handrail,
                enabled = canSetManual,
                onModeChange = onModeChange,
                onPowerOn = onPowerOn,
            )
            AnimatedVisibility(settingsUiState.mode == Mode.AUTO) {
                LabeledSegmentedButton(
                    stringResource(R.string.settings_sensitivity),
                    SENSITIVITY_OPTIONS,
                    settingsUiState.sensitivity,
                    Modifier.padding(top = 24.dp),
                    enabled = { canWrite },
                    onSelect = onSensitivityChange,
                )
            }
        }
        SpeedSettings(
            settingsUiState.startupSpeed,
            settingsUiState.maxWalkingSpeed,
            settingsUiState.maxSpeed,
            // The settings' own unit, so a change shows with its write.
            settingsUiState.unitSystem ?: UnitSystem.METRIC,
            enabled = canWrite,
            isOpen = areSpeedsOpen,
            onStartupSpeedChange = onStartupSpeedChange,
            onMaxWalkingSpeedChange = onMaxWalkingSpeedChange,
            onMaxSpeedChange = onMaxSpeedChange,
            onOpenChange = { isOpen -> areSpeedsOpen = isOpen },
        )
        val canSetChildLock = canWrite && settingsUiState.status?.canSetChildLock ?: true
        LabeledSegmentedButton(
            stringResource(R.string.settings_child_lock),
            CHILD_LOCK_OPTIONS,
            settingsUiState.isChildLockOn,
            enabled = { canSetChildLock },
            onSelect = onChildLockChange,
        )
        PanelSegmentedButtons(settingsUiState.panel, enabled = canWrite, onChange = onPanelChange)
        LabeledSegmentedButton(
            stringResource(R.string.settings_unit_system),
            UNIT_SYSTEM_OPTIONS,
            settingsUiState.unitSystem,
            enabled = { canWrite },
            onSelect = onUnitSystemChange,
        )
        OutlinedButton(onClick = onOpenAdvancedSettings, Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_advanced))
        }
    }
}

private val SENSITIVITY_OPTIONS: Map<Sensitivity, Int> = mapOf(
    Sensitivity.LOW to R.string.settings_sensitivity_low,
    Sensitivity.MEDIUM to R.string.settings_sensitivity_medium,
    Sensitivity.HIGH to R.string.settings_sensitivity_high,
)

private val CHILD_LOCK_OPTIONS: Map<Boolean, Int> =
    mapOf(false to R.string.settings_child_lock_off, true to R.string.settings_child_lock_on)

private val UNIT_SYSTEM_OPTIONS: Map<UnitSystem, Int> = mapOf(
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
            onMaxWalkingSpeedChange = {},
            onMaxSpeedChange = {},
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
            onMaxWalkingSpeedChange = {},
            onMaxSpeedChange = {},
            onSensitivityChange = {},
            onChildLockChange = {},
            onPanelChange = {},
            onUnitSystemChange = {},
            onOpenAdvancedSettings = {},
        )
    }
}
