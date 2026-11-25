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
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import dev.bashforgo.walkingpad.app.R
import dev.bashforgo.walkingpad.app.treadmill.LinkState
import dev.bashforgo.walkingpad.app.ui.ActionStrip
import dev.bashforgo.walkingpad.app.ui.CloseButton
import dev.bashforgo.walkingpad.app.ui.settings.SettingsScreen
import dev.bashforgo.walkingpad.app.ui.settings.advanced.AdvancedSettingsScreen
import dev.bashforgo.walkingpad.app.ui.statistics.StatisticsScreen
import dev.bashforgo.walkingpad.app.ui.statistics.settings.StatisticsSettingsScreen
import dev.bashforgo.walkingpad.app.ui.statistics.workout.WorkoutScreen
import dev.bashforgo.walkingpad.app.ui.treadmill.TreadmillScreen
import dev.bashforgo.walkingpad.app.ui.treadmill.readoutlayout.ReadoutLayoutScreen

/**
 * The back stack of [Destination]s, from the treadmill screen, with predictive back; shown once
 * the treadmill is associated. Each screen previews on its own. The top strip, showing
 * [linkState], stays behind the back stack, out of the screens' transitions and of the predictive
 * back animation: every screen starts below it but those that cover it
 * ([Destination.coversTopStrip]). Each screen is on a surface: a back gesture shows the one below
 * it. A close removes its own screen, not the top one: a screen leaving takes taps until its exit
 * ends, and a second close then mustn't pop the screen below.
 */
@Composable
fun Destinations(
    linkState: LinkState,
    canOpenReadoutLayout: Boolean,
    canOpenSettings: Boolean,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(Destination.Treadmill)

    /** A covered top strip is out of TalkBack's reach too. */
    val isTopStripCovered = (backStack.lastOrNull() as? Destination)?.coversTopStrip ?: false

    /** Under covering screens, the top strip shows the actions of the one a back swipe uncovers. */
    val topStripDestination = backStack
        .filterIsInstance<Destination>()
        .lastOrNull { destination -> !destination.coversTopStrip }
    val topStripSemantics = if (isTopStripCovered) Modifier.clearAndSetSemantics {} else Modifier
    Surface(modifier) {
        TopStripLayout(
            topStrip = {
                DestinationsTopStrip(
                    linkState,
                    canOpenReadoutLayout,
                    canOpenSettings,
                    topStripDestination,
                    onOpenReadoutLayout = { backStack.add(Destination.ReadoutLayout) },
                    onOpenStatistics = { backStack.add(Destination.Statistics) },
                    onOpenSettings = { backStack.add(Destination.Settings) },
                    onClose = { topStripDestination?.let(backStack::remove) },
                    topStripSemantics,
                )
            },
        ) { contentPadding ->
            DestinationsDisplay(backStack, contentPadding, Modifier.fillMaxSize())
        }
    }
}

/**
 * The screens on [backStack]: each that doesn't cover the top strip takes [contentPadding], below
 * it.
 */
@Composable
private fun DestinationsDisplay(
    backStack: NavBackStack<NavKey>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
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
            treadmillEntry(contentPadding)
            readoutLayoutEntry(contentPadding)
            settingsEntry(backStack, contentPadding)
            advancedSettingsEntry(backStack, contentPadding)
            statisticsEntry(backStack)
            workoutEntry(backStack)
            statisticsSettingsEntry(backStack)
        },
    )
}

/** The treadmill screen, below the top strip, [contentPadding] down. */
private fun EntryProviderScope<NavKey>.treadmillEntry(contentPadding: PaddingValues) {
    entry<Destination.Treadmill> {
        Surface(Modifier.padding(contentPadding)) {
            TreadmillScreen()
        }
    }
}

/** The readout layout screen, below the top strip, [contentPadding] down. */
private fun EntryProviderScope<NavKey>.readoutLayoutEntry(contentPadding: PaddingValues) {
    entry<Destination.ReadoutLayout> {
        Surface(Modifier.padding(contentPadding)) {
            ReadoutLayoutScreen()
        }
    }
}

/** The settings screen, below the top strip, opening the advanced settings on [backStack]. */
private fun EntryProviderScope<NavKey>.settingsEntry(
    backStack: NavBackStack<NavKey>,
    contentPadding: PaddingValues,
) {
    entry<Destination.Settings> {
        Surface(Modifier.padding(contentPadding)) {
            SettingsScreen(
                onOpenAdvancedSettings = { backStack.add(Destination.AdvancedSettings) },
            )
        }
    }
}

/** The advanced settings screen, below the top strip; a calibration's start clears [backStack]. */
private fun EntryProviderScope<NavKey>.advancedSettingsEntry(
    backStack: NavBackStack<NavKey>,
    contentPadding: PaddingValues,
) {
    entry<Destination.AdvancedSettings> {
        Surface(Modifier.padding(contentPadding)) {
            AdvancedSettingsScreen(
                // The calibration screen there has its stop.
                onCalibrationStart = {
                    backStack.retainAll { destination -> destination == Destination.Treadmill }
                },
            )
        }
    }
}

/** The statistics, opening their settings and a workout on [backStack]. */
private fun EntryProviderScope<NavKey>.statisticsEntry(backStack: NavBackStack<NavKey>) {
    entry<Destination.Statistics> {
        Surface {
            StatisticsScreen(
                onOpenSettings = { backStack.add(Destination.StatisticsSettings) },
                onOpenWorkout = { workoutId ->
                    backStack.add(Destination.Workout(workoutId))
                },
                onClose = { backStack.remove(Destination.Statistics) },
            )
        }
    }
}

/** A workout screen, over the statistics. */
private fun EntryProviderScope<NavKey>.workoutEntry(backStack: NavBackStack<NavKey>) {
    entry<Destination.Workout> { workoutDestination ->
        Surface {
            WorkoutScreen(
                workoutDestination.id,
                onClose = { backStack.remove(workoutDestination) },
            )
        }
    }
}

/** The statistics settings screen, over the statistics. */
private fun EntryProviderScope<NavKey>.statisticsSettingsEntry(backStack: NavBackStack<NavKey>) {
    entry<Destination.StatisticsSettings> {
        Surface {
            StatisticsSettingsScreen(
                onClose = { backStack.remove(Destination.StatisticsSettings) },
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
 * The [LinkIndicator] for [linkState] in an [ActionStrip], with the actions of [destination]: on
 * the treadmill screen, the readout layout if [canOpenReadoutLayout], statistics, and settings if
 * [canOpenSettings]; close on the others.
 */
@Composable
private fun DestinationsTopStrip(
    linkState: LinkState,
    canOpenReadoutLayout: Boolean,
    canOpenSettings: Boolean,
    destination: Destination?,
    onOpenReadoutLayout: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ActionStrip(
        modifier,
        actions = {
            when (destination) {
                Destination.Treadmill -> {
                    // First, so the other buttons stay in place when it's hidden.
                    if (canOpenReadoutLayout) {
                        IconButton(onClick = onOpenReadoutLayout) {
                            Icon(
                                painterResource(R.drawable.ic_edit),
                                stringResource(R.string.treadmill_readout_layout),
                            )
                        }
                    }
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

                Destination.ReadoutLayout ->
                    CloseButton(stringResource(R.string.readout_layout_close), onClose)

                Destination.Settings ->
                    CloseButton(stringResource(R.string.settings_close), onClose)

                Destination.AdvancedSettings ->
                    CloseButton(stringResource(R.string.advanced_close), onClose)

                else -> Unit
            }
        },
    ) {
        LinkIndicator(linkState)
    }
}
