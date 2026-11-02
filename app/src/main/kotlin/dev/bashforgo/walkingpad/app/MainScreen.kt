package dev.bashforgo.walkingpad.app

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    Scaffold { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (val mainUiState = state) {
                MainUiState.NotAssociated -> Button(
                    onClick = {
                        viewModel.associate { intentSender ->
                            picker.launch(IntentSenderRequest.Builder(intentSender).build())
                        }
                    }
                ) { Text("Find treadmill") }

                is MainUiState.Associated -> {
                    Text("Treadmill ${mainUiState.macAddress}")
                    Text(mainUiState.linkState.description)
                    when (mainUiState.linkState) {
                        LinkState.Stopped -> Button(
                            onClick = {
                                permissions.launch(
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_CONNECT,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                )
                            }
                        ) { Text("Connect") }

                        LinkState.Connecting, is LinkState.Down, is LinkState.Up ->
                            Button(onClick = viewModel::disconnect) { Text("Disconnect") }
                    }
                }
            }
        }
    }
}
