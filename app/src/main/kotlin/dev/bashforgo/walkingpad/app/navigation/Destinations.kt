package dev.bashforgo.walkingpad.app.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.ui.settings.AdvancedSettingsScreen
import dev.bashforgo.walkingpad.app.ui.settings.SettingsScreen
import dev.bashforgo.walkingpad.app.ui.treadmill.TreadmillScreen

/**
 * The back stack of [Destination]s, from the workout screen, with predictive back; shown once
 * the treadmill is associated. Each screen previews on its own. The link bar, showing
 * [linkState], stays above the back stack, out of the screens' transitions and of the predictive
 * back animation. Each screen is on a surface: a back gesture shows the one below it.
 */
@Composable
fun Destinations(linkState: LinkState, canOpenSettings: Boolean, modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Destination.Treadmill)
    Surface(modifier) {
        Column {
            DestinationsLinkBar(
                linkState,
                canOpenSettings,
                backStack.lastOrNull(),
                onOpenSettings = { backStack.add(Destination.Settings) },
                onClose = { backStack.removeLastOrNull() },
                Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp),
            )
            NavDisplay(
                backStack,
                Modifier.weight(1f),
                onBack = { backStack.removeLastOrNull() },
                predictivePopTransitionSpec = { swipeEdge -> predictivePopTransition(swipeEdge) },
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
 * The predictive back animation: the screen shrinks a little and slides away toward [swipeEdge],
 * the edge the back swipe starts from, uncovering the one below it, which stays still.
 */
private fun predictivePopTransition(@NavigationEvent.SwipeEdge swipeEdge: Int): ContentTransform {
    val direction = if (swipeEdge == NavigationEvent.EDGE_RIGHT) 1 else -1
    return EnterTransition.None togetherWith
        slideOutHorizontally { width -> direction * width } +
        scaleOut(targetScale = PREDICTIVE_POP_TARGET_SCALE)
}

/** How far the screen shrinks as it leaves on a back swipe. */
private const val PREDICTIVE_POP_TARGET_SCALE = 0.9f

/**
 * The [LinkBar] for [linkState], with the action of the [top] destination: settings on the
 * workout screen if [canOpenSettings], close on the others.
 */
@Composable
private fun DestinationsLinkBar(
    linkState: LinkState,
    canOpenSettings: Boolean,
    top: NavKey?,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LinkBar(linkState, modifier) {
        when (top) {
            Destination.Treadmill -> if (canOpenSettings) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painterResource(R.drawable.ic_settings),
                        stringResource(R.string.treadmill_settings),
                    )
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
