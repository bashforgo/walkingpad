package dev.bashforgo.walkingpad.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark

/** The close icon in a screen's link bar, [contentDescription] for accessibility services. */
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
