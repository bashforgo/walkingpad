package dev.bashforgo.walkingpad.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun MainScreen(viewModel: MainViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // The association result comes through the CompanionDeviceManager callback instead.
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
    val permissions =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { grants ->
            // Without notifications the service still runs; only its notification is hidden.
            if (grants[Manifest.permission.BLUETOOTH_CONNECT] == true) viewModel.connect()
        }
    if (state is MainUiState.Associated) {
        // Connects each time the app comes to the foreground; granted permissions return at
        // once.
        LifecycleStartEffect(Unit) {
            permissions.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            )
            onStopOrDispose {}
        }
    }
    MainContent(
        state,
        onPair = {
            viewModel.associate { intentSender ->
                picker.launch(IntentSenderRequest.Builder(intentSender).build())
            }
        }
    )
}

/** [MainScreen] without its launchers and effects, so it previews. */
@Composable
private fun MainContent(state: MainUiState, onPair: () -> Unit) {
    Scaffold { padding ->
        when (state) {
            is MainUiState.NotAssociated -> InitScreen(state, onPair, Modifier.padding(padding))

            is MainUiState.Associated -> Column(
                modifier = Modifier.padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(stringResource(R.string.main_treadmill, state.macAddress))
                state.deviceInfo?.let { deviceInfo -> Text(deviceInfo.model) }
                Text(state.linkState.description(LocalResources.current))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun MainContentPreview() = Theme {
    MainContent(
        MainUiState.Associated("00:11:22:33:44:55", deviceInfo = null, LinkState.Connecting),
        onPair = {}
    )
}
