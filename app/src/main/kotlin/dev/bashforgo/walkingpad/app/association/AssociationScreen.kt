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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.SoleTapButton
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape

/**
 * First run, or no association: one action that associates the treadmill, and a notice unless
 * [isLocationEnabled], as the picker finds nothing then.
 */
@Composable
fun AssociationScreen(isLocationEnabled: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current.applicationContext

    /** The association comes through the CompanionDeviceManager callback, not this result. */
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {}
    AssociationContent(
        isLocationEnabled,
        onAssociate = {
            Association.associate(context) { intentSender ->
                picker.launch(IntentSenderRequest.Builder(intentSender).build())
            }
        },
        modifier,
    )
}

/** [AssociationScreen] without its picker, so it previews. */
@Composable
private fun AssociationContent(
    isLocationEnabled: Boolean,
    onAssociate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().padding(Spacing.Large)) {
        SoleTapButton(
            painterResource(R.drawable.ic_bluetooth_searching),
            stringResource(R.string.association_pair),
            enabled = true,
            onAssociate,
            Modifier.align(Alignment.Center),
        )
        if (!isLocationEnabled) {
            Text(
                stringResource(R.string.association_location_off),
                modifier = Modifier.align(Alignment.BottomCenter),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@PreviewLandscape
@PreviewLightDark
@Composable
private fun AssociationScreenPreview() = Theme {
    Surface { AssociationContent(isLocationEnabled = true, onAssociate = {}) }
}

@PreviewLightDark
@Composable
private fun AssociationScreenLocationOffPreview() = Theme {
    Surface { AssociationContent(isLocationEnabled = false, onAssociate = {}) }
}
