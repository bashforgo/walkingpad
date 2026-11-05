package dev.bashforgo.walkingpad.app

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed
import dev.bashforgo.walkingpad.lib.model.UnitSystem

/**
 * The treadmill's settings, read on opening; [onOpenAdvancedSettings] from the button at the
 * end.
 */
@Composable
fun SettingsScreen(
    onOpenAdvancedSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = viewModel(),
) {
    val settingsUiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var wasMaxSpeedHintShown by rememberSaveable { mutableStateOf(false) }

    // The treadmill takes its top speeds when the belt starts, so one written while it runs
    // seems to do nothing; said once per visit.
    fun hintMaxSpeed() {
        val canApplyMaxSpeedsNow = settingsUiState.status?.canApplyMaxSpeedsNow ?: true
        if (wasMaxSpeedHintShown || canApplyMaxSpeedsNow) return
        Toast.makeText(context, R.string.settings_max_speed_next_start, Toast.LENGTH_LONG).show()
        wasMaxSpeedHintShown = true
    }
    SettingsContent(
        settingsUiState,
        onModeChange = viewModel::setMode,
        onPowerOn = viewModel::powerOn,
        onStartupSpeedChange = { speed ->
            viewModel.setSetting(Property.STARTUP_SPEED, speed) {
                copy(startupSpeed = startupSpeed.copy(speed = speed))
            }
        },
        onMaxWalkingSpeedChange = { speed ->
            hintMaxSpeed()
            viewModel.setSetting(Property.MAX_WALKING_SPEED, speed) {
                copy(maxWalkingSpeed = maxWalkingSpeed.copy(speed = speed))
            }
        },
        onMaxSpeedChange = { speed ->
            hintMaxSpeed()
            viewModel.setSetting(Property.MAX_SPEED, speed) {
                copy(maxSpeed = maxSpeed.copy(speed = speed))
            }
        },
        onSensitivityChange = { sensitivity ->
            viewModel.setSetting(Property.SENSITIVITY, sensitivity) {
                copy(sensitivity = sensitivity)
            }
        },
        onChildLockChange = viewModel::setChildLock,
        onPanelChange = { panel ->
            viewModel.setSetting(Property.PANEL, panel) { copy(panel = panel) }
        },
        onUnitSystemChange = { unitSystem ->
            viewModel.setSetting(Property.UNIT_SYSTEM, unitSystem) {
                copy(unitSystem = unitSystem)
            }
        },
        onOpenAdvancedSettings = onOpenAdvancedSettings,
        onRequestDeviceInfoNow = viewModel::requestDeviceInfoNow,
        modifier = modifier,
    )
}

/**
 * [SettingsScreen] without its `ViewModel`, so it previews. Each setting is sent as soon as it
 * changes, a speed on release.
 */
@Composable
private fun SettingsContent(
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
    onRequestDeviceInfoNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = settingsUiState.isLive
    val isDeviceInfoPromptShown = isLive && settingsUiState.isDeviceInfoNeeded
    var deviceInfoPromptHeight by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxSize().padding(16.dp)) {
        SettingList(
            settingsUiState,
            onModeChange,
            onPowerOn,
            onStartupSpeedChange,
            onMaxWalkingSpeedChange,
            onMaxSpeedChange,
            onSensitivityChange,
            onChildLockChange,
            onPanelChange,
            onUnitSystemChange,
            onOpenAdvancedSettings,
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .alpha(if (isLive) 1f else DIMMED_ALPHA)
                // Room to scroll the last setting out from under the prompt.
                .padding(
                    bottom = with(LocalDensity.current) {
                        if (isDeviceInfoPromptShown) deviceInfoPromptHeight.toDp() else 0.dp
                    },
                ),
        )
        if (isDeviceInfoPromptShown) {
            DeviceInfoPrompt(
                onRequestDeviceInfoNow,
                Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { size -> deviceInfoPromptHeight = size.height },
            )
        }
    }
}

@Composable
private fun SettingList(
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
    // One write at a time. The settings wait for the device info; the mode doesn't, it's a
    // control request. Nothing during the cooldown: what the treadmill does then is untested.
    val isCooldown = settingsUiState.phase == Phase.Cooldown
    val canSetMode = settingsUiState.isLive && !settingsUiState.isWriting && !isCooldown
    val canWrite = canSetMode && !settingsUiState.isDeviceInfoNeeded
    Column(modifier, verticalArrangement = Arrangement.spacedBy(24.dp)) {
        val canSetManual = canSetMode && settingsUiState.status?.canSetMode(Mode.MANUAL) ?: true
        // The sensitivity grows in under the mode, with its gap inside, so the rest slides down.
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
            settingsUiState,
            canWrite,
            onStartupSpeedChange,
            onMaxWalkingSpeedChange,
            onMaxSpeedChange,
        )
        val canSetChildLock = canWrite && settingsUiState.status?.canSetChildLock ?: true
        LabeledSegmentedButton(
            stringResource(R.string.settings_child_lock),
            CHILD_LOCK_OPTIONS,
            settingsUiState.isChildLockOn,
            enabled = { canSetChildLock },
            onSelect = onChildLockChange,
        )
        PanelChips(settingsUiState.panel, enabled = canWrite, onChange = onPanelChange)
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

/** Floats over the settings while the treadmill needs a device info request to read them. */
@Composable
private fun DeviceInfoPrompt(onRequestDeviceInfoNow: () -> Unit, modifier: Modifier = Modifier) {
    Snackbar(
        modifier,
        action = {
            TextButton(onClick = onRequestDeviceInfoNow) {
                Text(stringResource(R.string.settings_sync))
            }
        },
    ) {
        Text(stringResource(R.string.settings_sync_needed))
    }
}

@Composable
private fun SpeedSettings(
    settingsUiState: SettingsUiState,
    enabled: Boolean,
    onStartupSpeedChange: (Speed) -> Unit,
    onMaxWalkingSpeedChange: (Speed) -> Unit,
    onMaxSpeedChange: (Speed) -> Unit,
) {
    // The settings' own unit, so a change shows with its write.
    val unitSystem = settingsUiState.unitSystem ?: UnitSystem.METRIC
    SpeedSettingSlider(
        stringResource(R.string.settings_startup_speed),
        settingsUiState.startupSpeed,
        unitSystem,
        enabled = enabled,
        onValueChange = onStartupSpeedChange,
    )
    SpeedSettingSlider(
        stringResource(R.string.settings_max_walking_speed),
        settingsUiState.maxWalkingSpeed,
        unitSystem,
        enabled = enabled,
        onValueChange = onMaxWalkingSpeedChange,
    )
    SpeedSettingSlider(
        stringResource(R.string.settings_max_speed),
        settingsUiState.maxSpeed,
        unitSystem,
        enabled = enabled,
        onValueChange = onMaxSpeedChange,
    )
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

@Composable
private fun SettingsContentPreview(settingsUiState: SettingsUiState) = Theme {
    Surface {
        SettingsContent(
            settingsUiState,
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
            onRequestDeviceInfoNow = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun SettingsPreview() = SettingsContentPreview(previewSettings)

@PreviewLightDark
@Composable
private fun StandbyPreview() = SettingsContentPreview(previewSettings.copy(mode = Mode.STANDBY))

@PreviewLightDark
@Composable
private fun DeviceInfoNeededPreview() = SettingsContentPreview(
    SettingsUiState(isLive = true, isDeviceInfoNeeded = true, mode = Mode.MANUAL),
)

@PreviewLightDark
@Composable
private fun LinkDownPreview() = SettingsContentPreview(
    previewSettings.copy(isLive = false),
)
