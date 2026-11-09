package dev.bashforgo.walkingpad.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Theme

/** The close icon in a screen's link bar. */
@Composable
fun CloseButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier) {
        Icon(Icons.Filled.Close, contentDescription)
    }
}

@PreviewLightDark
@Composable
private fun CloseButtonPreview() = Theme {
    Surface { CloseButton(stringResource(R.string.settings_close), onClick = {}) }
}
