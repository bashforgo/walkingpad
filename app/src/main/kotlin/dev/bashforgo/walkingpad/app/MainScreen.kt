package dev.bashforgo.walkingpad.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.bashforgo.walkingpad.app.association.AssociationScreen
import dev.bashforgo.walkingpad.app.health.connect.HEALTH_CONNECT_PERMISSIONS
import dev.bashforgo.walkingpad.app.health.connect.HealthConnectWriter
import dev.bashforgo.walkingpad.app.navigation.Destinations

/**
 * Connects each time the app comes to the foreground, once Bluetooth is granted, then asks for
 * Health Connect; granted permissions return immediately. Without notifications the service
 * still runs; only its notification is hidden. Without Health Connect, nothing is written there;
 * with it, what waits is written immediately.
 */
@Composable
fun MainScreen(modifier: Modifier = Modifier, viewModel: MainViewModel = viewModel()) {
    val mainUiState = viewModel.uiState.collectAsStateWithLifecycle().value
    val healthConnectPermissions =
        rememberLauncherForActivityResult(
            PermissionController.createRequestPermissionResultContract(),
            HealthConnectWriter::updatePermissions,
        )
    val permissions =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { grants ->
            if (grants[Manifest.permission.BLUETOOTH_CONNECT] ?: false) viewModel.connect()
            healthConnectPermissions.launch(HEALTH_CONNECT_PERMISSIONS)
        }
    if (mainUiState is MainUiState.Associated) {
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
                AssociationScreen(mainUiState.isLocationEnabled, Modifier.padding(padding))

            is MainUiState.Associated -> Destinations(
                mainUiState.linkState,
                mainUiState.canOpenReadoutLayout,
                mainUiState.canOpenSettings,
                Modifier.padding(padding),
            )
        }
    }
}
