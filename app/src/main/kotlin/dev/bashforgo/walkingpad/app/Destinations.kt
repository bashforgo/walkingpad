package dev.bashforgo.walkingpad.app

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay

/**
 * The back stack of [Destination]s, from the workout screen, with predictive back; shown once
 * the treadmill is associated. Each screen previews on its own.
 */
@Composable
fun Destinations(modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Destination.Workout)
    // Each screen on a surface: a back gesture shows the one below it.
    NavDisplay(
        backStack,
        modifier,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Destination.Workout> {
                Surface {
                    WorkoutScreen(onOpenSettings = { backStack.add(Destination.Settings) })
                }
            }
            entry<Destination.Settings> {
                Surface {
                    SettingsScreen(
                        onClose = { backStack.removeLastOrNull() },
                        onOpenAdvancedSettings = { backStack.add(Destination.AdvancedSettings) },
                    )
                }
            }
            entry<Destination.AdvancedSettings> {
                Surface {
                    AdvancedSettingsScreen(
                        onClose = { backStack.removeLastOrNull() },
                        // The calibration screen there has its stop.
                        onCalibrationStart = {
                            backStack.retainAll { destination ->
                                destination == Destination.Workout
                            }
                        },
                    )
                }
            }
        },
    )
}
