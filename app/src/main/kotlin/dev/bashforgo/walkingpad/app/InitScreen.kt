package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp

/** First run, or no association: one action that pairs the treadmill. */
@Composable
fun InitScreen(
    mainUiState: MainUiState.NotAssociated,
    onPair: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().padding(16.dp)) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.init_hint), textAlign = TextAlign.Center)
            Button(onClick = onPair) { Text(stringResource(R.string.init_pair)) }
        }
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
    Surface { InitScreen(MainUiState.NotAssociated(isLocationEnabled = true), onPair = {}) }
}

@PreviewLightDark
@Composable
private fun InitScreenLocationOffPreview() = Theme {
    Surface { InitScreen(MainUiState.NotAssociated(isLocationEnabled = false), onPair = {}) }
}
