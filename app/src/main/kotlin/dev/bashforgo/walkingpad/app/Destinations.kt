package dev.bashforgo.walkingpad.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

/**
 * The back stack of [Destination]s, from the workout screen, with predictive back; shown once
 * the treadmill is associated, as [mainUiState] says. Each screen previews on its own. The link
 * bar stays above the back stack, out of the screens' transitions and of the predictive back
 * animation.
 */
@Composable
fun Destinations(mainUiState: MainUiState.Associated, modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Destination.Treadmill)
    Surface(modifier) {
        Column {
            DestinationsLinkBar(
                mainUiState,
                backStack.lastOrNull(),
                onOpenSettings = { backStack.add(Destination.Settings) },
                onClose = { backStack.removeLastOrNull() },
                Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
            )
            // Each screen on a surface: a back gesture shows the one below it.
            NavDisplay(
                backStack,
                Modifier.weight(1f),
                onBack = { backStack.removeLastOrNull() },
                entryDecorators = listOf(
                    rememberSaveableStateHolderNavEntryDecorator(),
                    rememberViewModelStoreNavEntryDecorator(),
                ),
                entryProvider = entryProvider {
                    entry<Destination.Treadmill> {
                        Surface {
                            TreadmillScreen()
                        }
                    }
                    entry<Destination.Settings> {
                        Surface {
                            SettingsScreen(
                                onOpenAdvancedSettings = {
                                    backStack.add(Destination.AdvancedSettings)
                                },
                            )
                        }
                    }
                    entry<Destination.AdvancedSettings> {
                        Surface {
                            AdvancedSettingsScreen(
                                // The calibration screen there has its stop.
                                onCalibrationStart = {
                                    backStack.retainAll { destination ->
                                        destination == Destination.Treadmill
                                    }
                                },
                            )
                        }
                    }
                },
            )
        }
    }
}

/**
 * The [LinkBar] for the link, with the action of the [top] destination: settings on the workout
 * screen unless [MainUiState.Associated.canOpenSettings] is off, close on the others.
 */
@Composable
private fun DestinationsLinkBar(
    mainUiState: MainUiState.Associated,
    top: NavKey?,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LinkBar(mainUiState.linkState, modifier) {
        when (top) {
            Destination.Treadmill -> if (mainUiState.canOpenSettings) {
                IconButton(onClick = onOpenSettings) {
                    Icon(Icons.Filled.Settings, stringResource(R.string.treadmill_settings))
                }
            }

            Destination.Settings ->
                CloseButton(stringResource(R.string.settings_close), onClose)

            Destination.AdvancedSettings ->
                CloseButton(stringResource(R.string.advanced_close), onClose)

            else -> Unit
        }
    }
}
