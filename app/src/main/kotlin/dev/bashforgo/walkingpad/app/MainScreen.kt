package dev.bashforgo.walkingpad.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun MainScreen(modifier: Modifier = Modifier, viewModel: MainViewModel = viewModel()) {
    val mainUiState = viewModel.uiState.collectAsStateWithLifecycle().value
    val permissions =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { grants ->
            // Without notifications the service still runs; only its notification is hidden.
            if (grants[Manifest.permission.BLUETOOTH_CONNECT] ?: false) viewModel.connect()
        }
    if (mainUiState is MainUiState.Associated) {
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
    Scaffold(modifier) { padding ->
        when (mainUiState) {
            is MainUiState.NotAssociated ->
                InitScreen(mainUiState, Modifier.padding(padding))

            is MainUiState.Associated -> Destinations(mainUiState, Modifier.padding(padding))
        }
    }
}
