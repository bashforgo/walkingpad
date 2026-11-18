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
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape
import dev.bashforgo.walkingpad.app.ui.preview.previewSettings
import dev.bashforgo.walkingpad.app.units.UnitSystem
import dev.bashforgo.walkingpad.lib.model.Mode
import dev.bashforgo.walkingpad.lib.model.PanelReadout
import dev.bashforgo.walkingpad.lib.model.Sensitivity
import dev.bashforgo.walkingpad.lib.model.Speed as TreadmillSpeed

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
    var wasMaximumSpeedHintShown by rememberSaveable { mutableStateOf(false) }

    /**
     * The treadmill takes its max speed settings when the belt starts, so one written while it
     * runs seems to do nothing; said once per visit.
     */
    fun hintMaximumSpeed() {
        if (wasMaximumSpeedHintShown || settingsUiState.canApplyMaximumSpeedSettings) return
        Toast.makeText(
            context,
            R.string.settings_maximum_speed_next_start,
            Toast.LENGTH_LONG,
        ).show()
        wasMaximumSpeedHintShown = true
    }
    SettingsContent(
        settingsUiState,
        onModeChange = viewModel::setMode,
        onPowerOn = viewModel::powerOn,
        onStartupSpeedChange = viewModel::setStartupSpeed,
        onMaximumWalkingSpeedChange = { speed ->
            hintMaximumSpeed()
            viewModel.setMaximumWalkingSpeed(speed)
        },
        onMaximumSpeedChange = { speed ->
            hintMaximumSpeed()
            viewModel.setMaximumSpeed(speed)
        },
        onSensitivityChange = viewModel::setSensitivity,
        onChildLockChange = viewModel::setChildLock,
        onPanelChange = viewModel::setPanel,
        onUnitSystemChange = viewModel::setUnitSystem,
        onOpenAdvancedSettings = onOpenAdvancedSettings,
        onRequestDeviceInfoImmediately = viewModel::requestDeviceInfoImmediately,
        modifier = modifier,
    )
}

/**
 * [SettingsScreen] without its `ViewModel`, so it previews. Each setting is sent immediately
 * when it changes, a speed on release.
 */
@Composable
private fun SettingsContent(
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
    onRequestDeviceInfoImmediately: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLive = settingsUiState.isLive
    val isDeviceInfoPromptShown = settingsUiState.isDeviceInfoPromptShown
    var deviceInfoPromptHeight by remember { mutableIntStateOf(0) }
    Box(modifier.fillMaxSize().padding(Spacing.Large)) {
        SettingList(
            settingsUiState,
            onModeChange,
            onPowerOn,
            onStartupSpeedChange,
            onMaximumWalkingSpeedChange,
            onMaximumSpeedChange,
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
                onRequestDeviceInfoImmediately,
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
            onMaximumWalkingSpeedChange = {},
            onMaximumSpeedChange = {},
            onSensitivityChange = {},
            onChildLockChange = {},
            onPanelChange = {},
            onUnitSystemChange = {},
            onOpenAdvancedSettings = {},
            onRequestDeviceInfoImmediately = {},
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
