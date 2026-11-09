package dev.bashforgo.walkingpad.app.association

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import dev.bashforgo.walkingpad.app.MainUiState
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.mainUiState
import dev.bashforgo.walkingpad.app.ui.SoleActionButton
import dev.bashforgo.walkingpad.app.ui.Theme

/** First run, or no association: one action that pairs the treadmill. */
@Composable
fun InitScreen(mainUiState: MainUiState.NotAssociated, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext

    /** The association comes through the CompanionDeviceManager callback, not this result. */
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
    InitContent(
        mainUiState,
        onPair = {
            Association.associate(context) { intentSender ->
                picker.launch(IntentSenderRequest.Builder(intentSender).build())
            }
        },
        modifier,
    )
}

/** [InitScreen] without its picker, so it previews. */
@Composable
private fun InitContent(
    mainUiState: MainUiState.NotAssociated,
    onPair: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
        SoleActionButton(
            stringResource(R.string.init_pair),
            enabled = true,
            Modifier.align(Alignment.Center),
            onTap = onPair,
        )
        if (!mainUiState.isLocationEnabled) {
            Text(
                stringResource(R.string.init_location_off),
                modifier = Modifier.align(Alignment.BottomCenter),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun InitScreenPreview() = Theme {
    Surface { InitContent(MainUiState.NotAssociated(isLocationEnabled = true), onPair = {}) }
}

@PreviewLightDark
@Composable
private fun InitScreenLocationOffPreview() = Theme {
    Surface { InitContent(MainUiState.NotAssociated(isLocationEnabled = false), onPair = {}) }
}
