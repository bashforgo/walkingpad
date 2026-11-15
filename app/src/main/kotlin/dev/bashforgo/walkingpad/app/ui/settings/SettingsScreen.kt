package dev.bashforgo.walkingpad.app.ui.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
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
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.DIMMED_ALPHA
import dev.bashforgo.walkingpad.app.ui.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.previewSettings
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed
import dev.bashforgo.walkingpad.lib.model.UnitSystem as TreadmillUnitSystem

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

    /**
     * The treadmill takes its top speeds when the belt starts, so one written while it runs
     * seems to do nothing; said once per visit.
     */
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
    onStartupSpeedChange: (TreadmillSpeed) -> Unit,
    onMaxWalkingSpeedChange: (TreadmillSpeed) -> Unit,
    onMaxSpeedChange: (TreadmillSpeed) -> Unit,
    onSensitivityChange: (Sensitivity) -> Unit,
    onChildLockChange: (Boolean) -> Unit,
    onPanelChange: (Set<PanelReadout>) -> Unit,
    onUnitSystemChange: (TreadmillUnitSystem) -> Unit,
    onOpenAdvancedSettings: () -> Unit,
    onRequestDeviceInfoNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = settingsUiState.isLive
    val isDeviceInfoPromptShown = settingsUiState.isDeviceInfoPromptShown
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

@PreviewLandscape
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
