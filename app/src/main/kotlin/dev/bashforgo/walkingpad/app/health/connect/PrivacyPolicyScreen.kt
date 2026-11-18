package dev.bashforgo.walkingpad.app.health.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.ui.Spacing
import dev.bashforgo.walkingpad.app.ui.Theme
import dev.bashforgo.walkingpad.app.ui.preview.PreviewLandscape

/**
 * What the app does with health data. shortcut: a placeholder privacy policy; write a real one if
 * the app is ever published.
 */
@Composable
fun PrivacyPolicyScreen(modifier: Modifier = Modifier) {
    Scaffold(modifier) { padding ->
        Column(
            Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.Large),
            verticalArrangement = Arrangement.spacedBy(Spacing.Large),
        ) {
            Text(
                stringResource(R.string.privacy_policy_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                stringResource(R.string.privacy_policy_text),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@PreviewLandscape
@PreviewLightDark
@Composable
private fun PrivacyPolicyScreenPreview() = Theme { PrivacyPolicyScreen() }
