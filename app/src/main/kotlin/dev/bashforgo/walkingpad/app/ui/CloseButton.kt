package dev.bashforgo.walkingpad.app.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R

/** The close icon of a screen on top of another: in the top bar, or in a screen's own top row. */
@Composable
fun CloseButton(contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(onClick = onClick, modifier) {
        Icon(painterResource(R.drawable.ic_close), contentDescription)
    }
}

@PreviewLightDark
@Composable
private fun CloseButtonPreview() = Theme {
    Surface { CloseButton(stringResource(R.string.settings_close), onClick = {}) }
}
