package dev.bashforgo.walkingpad.app.ui.preview

import android.content.res.Configuration
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview

/**
 * A phone turned sideways, light and dark, for a top-level screen's main preview: the app doesn't
 * lock its orientation.
 */
@Preview(name = "Landscape light", device = LANDSCAPE_PHONE)
@Preview(
    name = "Landscape dark",
    device = LANDSCAPE_PHONE,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
annotation class PreviewLandscape

private const val LANDSCAPE_PHONE = "${Devices.PHONE},orientation=landscape"
