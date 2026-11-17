package dev.bashforgo.walkingpad.app.ui.settings

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme

/** Floats over the settings while the treadmill needs a device info request to read them. */
@Composable
fun DeviceInfoPrompt(onRequestDeviceInfoImmediately: () -> Unit, modifier: Modifier = Modifier) {
    Snackbar(
        modifier,
        action = {
            TextButton(
                onClick = onRequestDeviceInfoImmediately,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = SnackbarDefaults.actionColor,
                ),
            ) {
                Text(stringResource(R.string.settings_device_info_request))
            }
        },
    ) {
        Text(stringResource(R.string.settings_device_info_needed))
    }
}

@PreviewLightDark
@Composable
private fun DeviceInfoPromptPreview() = Theme {
    Surface { DeviceInfoPrompt(onRequestDeviceInfoImmediately = {}) }
}
