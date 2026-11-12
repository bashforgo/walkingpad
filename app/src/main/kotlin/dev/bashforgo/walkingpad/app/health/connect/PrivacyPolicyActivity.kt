package dev.bashforgo.walkingpad.app.health.connect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.bashforgo.walkingpad.app.ui.Theme

/**
 * What Health Connect's permission sheet links to, as it asks for no permission without one (see
 * the manifest's alias). Its own activity: opening the app instead asks for the permissions again,
 * on top of the sheet.
 */
class PrivacyPolicyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Theme { PrivacyPolicyScreen() } }
    }
}
