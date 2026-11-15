package dev.bashforgo.walkingpad.app.navigation

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.ui.CloseButton
import dev.bashforgo.walkingpad.app.ui.settings.AdvancedSettingsScreen
import dev.bashforgo.walkingpad.app.ui.settings.SettingsScreen
import dev.bashforgo.walkingpad.app.ui.statistics.StatisticsScreen
import dev.bashforgo.walkingpad.app.ui.treadmill.TreadmillScreen

/**
 * The back stack of [Destination]s, from the treadmill screen, with predictive back; shown once
 * the treadmill is associated. Each screen previews on its own. The top bar, showing
 * [linkState], stays behind the back stack, out of the screens' transitions and of the predictive
 * back animation: every screen starts below it but the statistics, which cover it. Each screen is
 * on a surface: a back gesture shows the one below it. A close removes its own screen, not the
 * top one: a screen leaving takes taps until its exit ends, and a second close then mustn't pop
 * the screen below.
 */
@Composable
fun Destinations(linkState: LinkState, canOpenSettings: Boolean, modifier: Modifier = Modifier) {
    val backStack = rememberNavBackStack(Destination.Treadmill)

    /** The statistics cover the top bar, which is then out of TalkBack's reach too. */
    val isTopBarCovered = backStack.lastOrNull() == Destination.Statistics

    /** Under the statistics, the bar shows the actions of the screen a back swipe uncovers. */
    val topBarDestination = backStack
        .filterIsInstance<Destination>()
        .dropLast(if (isTopBarCovered) 1 else 0)
        .lastOrNull()
    val topBarSemantics = if (isTopBarCovered) Modifier.clearAndSetSemantics {} else Modifier
    Surface(modifier) {
        TopBarLayout(
            topBar = {
                DestinationsTopBar(
                    linkState,
                    canOpenSettings,
                    topBarDestination,
                    onOpenStatistics = { backStack.add(Destination.Statistics) },
                    onOpenSettings = { backStack.add(Destination.Settings) },
                    onClose = { topBarDestination?.let(backStack::remove) },
                    Modifier
                        .padding(start = 16.dp, top = 16.dp, end = 16.dp)
                        .then(topBarSemantics),
                )
            },
        ) { contentPadding ->
            DestinationsDisplay(backStack, contentPadding, Modifier.fillMaxSize())
        }
    }
}

/**
 * The screens on [backStack]: each but the statistics takes [contentPadding], below the top
 * bar.
 */
@Composable
private fun DestinationsDisplay(
    backStack: NavBackStack<NavKey>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val belowTopBar = Modifier.padding(contentPadding)
    NavDisplay(
        backStack,
        modifier,
        onBack = { backStack.removeLastOrNull() },
        predictivePopTransitionSpec = { swipeEdge -> predictivePopTransition(swipeEdge) },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Destination.Treadmill> {
                Surface(belowTopBar) {
                    TreadmillScreen()
                }
            }
            entry<Destination.Settings> {
                Surface(belowTopBar) {
                    SettingsScreen(
                        onOpenAdvancedSettings = { backStack.add(Destination.AdvancedSettings) },
                    )
                }
            }
            entry<Destination.AdvancedSettings> {
                Surface(belowTopBar) {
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
            entry<Destination.Statistics> {
                Surface {
                    StatisticsScreen(onClose = { backStack.remove(Destination.Statistics) })
                }
            }
        },
    )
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
 * The [TopBar] for [linkState], with the actions of [destination]: statistics and, if
 * [canOpenSettings], settings on the treadmill screen; close on the others.
 */
@Composable
private fun DestinationsTopBar(
    linkState: LinkState,
    canOpenSettings: Boolean,
    destination: Destination?,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TopBar(linkState, modifier) {
        when (destination) {
            Destination.Treadmill -> {
                IconButton(onClick = onOpenStatistics) {
                    Icon(
                        painterResource(R.drawable.ic_bar_chart),
                        stringResource(R.string.treadmill_statistics),
                    )
                }
                if (canOpenSettings) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            painterResource(R.drawable.ic_settings),
                            stringResource(R.string.treadmill_settings),
                        )
                    }
                } else {
                    // Keeps the statistics button in place while the error hides settings.
                    Spacer(Modifier.size(LocalMinimumInteractiveComponentSize.current))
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
