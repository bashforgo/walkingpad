package dev.bashforgo.walkingpad.app

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.Test
import kotlin.test.assertTrue

class ArchitectureTest {
    /** The app below the root package (activity, gate, service), which composes the rest. */
    private val belowRoot = Konsist
        .scopeFromProduction(moduleName = ":app")
        .slice { file -> file.packagee?.name != ROOT_PACKAGE }

    // The layers of `packages depend downward only`, out of it to keep it under detekt's cap.

    private val navigation = Layer("Navigation", "$ROOT_PACKAGE.navigation")
    private val treadmillScreen = Layer("Treadmill screen", "$ROOT_PACKAGE.ui.treadmill")

    /** The settings screen and, in its subpackage, the advanced settings screen. */
    private val settingsScreens = Layer("Settings screens", "$ROOT_PACKAGE.ui.settings..")

    /** The statistics screens, whose subpackages' own layers are in their test. */
    private val statisticsScreens = Layer("Statistics screens", "$STATISTICS_SCREENS_PACKAGE..")
    private val ui = Layer("UI", "$ROOT_PACKAGE.ui")
    private val uiText = Layer("UI text", "$ROOT_PACKAGE.ui.text")

    /** What the previews use; its `PreviewData.kt` is left out of the test. */
    private val uiPreview = Layer("UI preview", "$ROOT_PACKAGE.ui.preview")
    private val association = Layer("Association", "$ROOT_PACKAGE.association")
    private val healthConnect = Layer("Health Connect", "$ROOT_PACKAGE.health.connect")
    private val statisticsSettings =
        Layer("Statistics settings", "$ROOT_PACKAGE.statistics.settings")
    private val statistics = Layer("Statistics", "$ROOT_PACKAGE.statistics")
    private val panel = Layer("Panel", "$ROOT_PACKAGE.panel")
    private val history = Layer("History", "$ROOT_PACKAGE.history")
    private val treadmill = Layer("Treadmill", "$ROOT_PACKAGE.treadmill")
    private val treadmillExtensions =
        Layer("Treadmill extensions", "$ROOT_PACKAGE.treadmill.extensions")
    private val units = Layer("Units", "$ROOT_PACKAGE.units")
    private val extensions = Layer("Extensions", "$ROOT_PACKAGE.extensions")
    private val generic = Layer("Generic", "$ROOT_PACKAGE.generic")

    /**
     * The history, its export, its statistics and the remembered panel follow the treadmill,
     * never the other way. `PreviewData.kt` builds every screen's state for the previews, so it
     * is left out.
     */
    @Test
    fun `packages depend downward only`() {
        val withoutPreviewData = belowRoot.slice { file -> !file.hasName("PreviewData") }
        withoutPreviewData.assertArchitecture {
            navigation.dependsOn(
                treadmillScreen,
                settingsScreens,
                statisticsScreens,
                ui,
                uiText,
                treadmill,
            )
            treadmillScreen.dependsOn(ui, uiText, uiPreview, treadmill, treadmillExtensions, units)
            settingsScreens.dependsOn(
                ui,
                uiPreview,
                association,
                treadmill,
                treadmillExtensions,
                units,
                generic,
            )
            statisticsScreens.dependsOn(
                ui,
                uiText,
                uiPreview,
                statisticsSettings,
                statistics,
                history,
                panel,
                units,
                extensions,
                generic,
            )
            ui.dependsOn(uiText, uiPreview, treadmill, units)
            uiText.dependsOn(treadmill, units)
            uiPreview.dependsOnNothing()
            association.dependsOn(ui, uiPreview, treadmill)
            healthConnect.dependsOn(ui, uiPreview, history, extensions)
            statisticsSettings.dependsOn(statistics)
            statistics.dependsOn(history, units, generic)
            history.dependsOn(treadmill, treadmillExtensions, units, generic)
            panel.dependsOn(treadmill, units)
            treadmill.dependsOn(treadmillExtensions, units, generic)
            treadmillExtensions.dependsOnNothing()
            units.dependsOn(extensions)
            extensions.dependsOnNothing()
            generic.dependsOnNothing()
        }
    }

    /**
     * Inside the statistics screens: the screen over its tabs, the settings screen over the
     * pieces it draws as examples, the workout screen, then what they share: the metrics, the
     * charts, the text, the utilities.
     */
    @Test
    fun `the statistics screens depend downward only`() {
        val statisticsScreenFiles = belowRoot.slice { file ->
            file.packagee?.name.orEmpty().startsWith(STATISTICS_SCREENS_PACKAGE)
        }
        statisticsScreenFiles.assertArchitecture {
            val statisticsScreen = Layer("Statistics screen", STATISTICS_SCREENS_PACKAGE)
            val statisticsSettingsScreen =
                Layer("Statistics settings screen", "$STATISTICS_SCREENS_PACKAGE.settings")
            val summaryTab = Layer("Summary tab", "$STATISTICS_SCREENS_PACKAGE.summary")
            val workoutsTab = Layer("Workouts tab", "$STATISTICS_SCREENS_PACKAGE.workouts")
            val workoutScreen = Layer("Workout screen", "$STATISTICS_SCREENS_PACKAGE.workout")
            val metrics = Layer("Metrics", "$STATISTICS_SCREENS_PACKAGE.metrics")
            val charts = Layer("Charts", "$STATISTICS_SCREENS_PACKAGE.charts")
            val text = Layer("Text", "$STATISTICS_SCREENS_PACKAGE.text")
            val utilities = Layer("Utilities", "$STATISTICS_SCREENS_PACKAGE.utilities")

            statisticsScreen.dependsOn(summaryTab, workoutsTab)
            statisticsSettingsScreen.dependsOn(summaryTab, workoutsTab, charts, text, utilities)
            workoutScreen.dependsOn(metrics, text, utilities)
            summaryTab.dependsOn(workoutsTab, metrics, charts, text, utilities)
            metrics.dependsOn(text)
            workoutsTab.dependsOn(text, utilities)
            charts.dependsOn(text)
            text.dependsOnNothing()
            utilities.dependsOnNothing()
        }
    }

    /** They work in the app's own types: the library's stay at the treadmill's edge. */
    @Test
    fun `the statistics and their export import nothing from the library`() {
        val statisticsPackages = listOf("statistics", "ui.statistics", "health.connect")
            .map { subpackage -> "$ROOT_PACKAGE.$subpackage" }
        val statisticsFiles = belowRoot.files.filter { file ->
            val packageName = file.packagee?.name.orEmpty()
            statisticsPackages.any { statisticsPackage ->
                packageName.startsWith(statisticsPackage)
            }
        }

        /** An empty list would pass the check below whatever it holds. */
        val hasStatisticsFiles = statisticsFiles.isNotEmpty()

        assertTrue(hasStatisticsFiles)
        statisticsFiles.assertFalse { file ->
            file.imports.any { import -> import.name.startsWith(LIBRARY_PACKAGE) }
        }
    }

    /** Layers can't express this: the root package also holds the generated `R`, for everyone. */
    @Test
    fun `nothing imports the root package but its R`() {
        val subpackages = belowRoot.files
            .mapNotNull { file -> file.packagee?.name?.removePrefix("$ROOT_PACKAGE.") }
            .map { subpackage -> subpackage.substringBefore('.') }
            .toSet()
        belowRoot.files.assertFalse { file ->
            file.imports.any { import ->
                /** A wildcard import's name is the package alone. */
                val isRootWildcard = import.name == ROOT_PACKAGE
                val declaration = import.name.removePrefix("$ROOT_PACKAGE.")
                val isInApp = declaration != import.name
                val topName = declaration.substringBefore('.')
                val isRootDeclaration = isInApp && topName !in subpackages && topName != "R"
                isRootWildcard || isRootDeclaration
            }
        }
    }
}

private const val ROOT_PACKAGE = "dev.bashforgo.walkingpad.app"
private const val LIBRARY_PACKAGE = "dev.bashforgo.walkingpad.lib"
private const val STATISTICS_SCREENS_PACKAGE = "$ROOT_PACKAGE.ui.statistics"
