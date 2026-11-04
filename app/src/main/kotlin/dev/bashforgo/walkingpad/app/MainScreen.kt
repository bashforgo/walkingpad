package dev.bashforgo.walkingpad.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun MainScreen(modifier: Modifier = Modifier, viewModel: MainViewModel = viewModel()) {
    val mainUiState by viewModel.uiState.collectAsStateWithLifecycle()
    // The association result comes through the CompanionDeviceManager callback instead.
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
    val permissions =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { grants ->
            // Without notifications the service still runs; only its notification is hidden.
            if (grants[Manifest.permission.BLUETOOTH_CONNECT] == true) viewModel.connect()
        }
    if (mainUiState == MainUiState.Associated) {
        // Connects each time the app comes to the foreground; granted permissions return at
        // once.
        LifecycleStartEffect(Unit) {
            permissions.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.POST_NOTIFICATIONS,
                ),
            )
            onStopOrDispose {}
        }
    }
    MainContent(
        mainUiState,
        onPair = {
            viewModel.associate { intentSender ->
                picker.launch(IntentSenderRequest.Builder(intentSender).build())
            }
        },
        modifier = modifier,
    )
}

/** [MainScreen] without its launchers and effects; the workout screen previews on its own. */
@Composable
private fun MainContent(
    mainUiState: MainUiState,
    onPair: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier) { padding ->
        when (mainUiState) {
            is MainUiState.NotAssociated ->
                InitScreen(mainUiState, onPair, Modifier.padding(padding))

            MainUiState.Associated -> WorkoutScreen(modifier = Modifier.padding(padding))
        }
    }
}

@PreviewLightDark
@Composable
private fun MainContentPreview() = Theme {
    MainContent(MainUiState.NotAssociated(isLocationEnabled = true), onPair = {})
}
