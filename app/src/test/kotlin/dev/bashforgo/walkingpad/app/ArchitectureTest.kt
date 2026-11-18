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

    /**
     * The history, its export, its statistics and the remembered panel follow the treadmill,
     * never the other way. `PreviewData.kt` builds every screen's state for the previews, so it
     * is left out.
     */
    @Test
    fun `packages depend downward only`() {
        val withoutPreviewData = belowRoot.slice { file -> !file.hasName("PreviewData") }
        withoutPreviewData.assertArchitecture {
            val navigation = Layer("Navigation", "$ROOT_PACKAGE.navigation")
            val treadmillScreen = Layer("Treadmill screen", "$ROOT_PACKAGE.ui.treadmill")
            val settingsScreen = Layer("Settings screen", "$ROOT_PACKAGE.ui.settings")

            /** With its subpackages, whose own layers are in the test below. */
            val statisticsScreens = Layer("Statistics screens", "$STATISTICS_SCREENS_PACKAGE..")
            val ui = Layer("UI", "$ROOT_PACKAGE.ui")
            val association = Layer("Association", "$ROOT_PACKAGE.association")
            val healthConnect = Layer("Health Connect", "$ROOT_PACKAGE.health.connect")
            val statisticsSettings =
                Layer("Statistics settings", "$ROOT_PACKAGE.statistics.settings")
            val statistics = Layer("Statistics", "$ROOT_PACKAGE.statistics")
            val panel = Layer("Panel", "$ROOT_PACKAGE.panel")
            val history = Layer("History", "$ROOT_PACKAGE.history")
            val treadmill = Layer("Treadmill", "$ROOT_PACKAGE.treadmill")
            val treadmillExtensions =
                Layer("Treadmill extensions", "$ROOT_PACKAGE.treadmill.extensions")
            val units = Layer("Units", "$ROOT_PACKAGE.units")
            val extensions = Layer("Extensions", "$ROOT_PACKAGE.extensions")
            val generic = Layer("Generic", "$ROOT_PACKAGE.generic")

            navigation.dependsOn(treadmillScreen, settingsScreen, statisticsScreens, ui, treadmill)
            treadmillScreen.dependsOn(ui, treadmill, treadmillExtensions, units)
            settingsScreen.dependsOn(
                ui,
                association,
                treadmill,
                treadmillExtensions,
                units,
                generic,
            )
            statisticsScreens.dependsOn(
                ui,
                statisticsSettings,
                statistics,
                history,
                panel,
                units,
                extensions,
                generic,
            )
            ui.dependsOn(treadmill, units)
            association.dependsOn(ui, treadmill)
            healthConnect.dependsOn(ui, history, extensions)
            statisticsSettings.dependsOn(statistics)
            statistics.dependsOn(history, units)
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
     * pieces it draws as examples, then what they share: the charts, the text, the utilities.
     */
    @Test
    fun `the statistics screens depend downward only`() {
        val statisticsScreens = belowRoot.slice { file ->
            file.packagee?.name.orEmpty().startsWith(STATISTICS_SCREENS_PACKAGE)
        }
        statisticsScreens.assertArchitecture {
            val statisticsScreen = Layer("Statistics screen", STATISTICS_SCREENS_PACKAGE)
            val statisticsSettingsScreen =
                Layer("Statistics settings screen", "$STATISTICS_SCREENS_PACKAGE.settings")
            val summaryTab = Layer("Summary tab", "$STATISTICS_SCREENS_PACKAGE.summary")
            val workoutsTab = Layer("Workouts tab", "$STATISTICS_SCREENS_PACKAGE.workouts")
            val charts = Layer("Charts", "$STATISTICS_SCREENS_PACKAGE.charts")
            val text = Layer("Text", "$STATISTICS_SCREENS_PACKAGE.text")
            val utilities = Layer("Utilities", "$STATISTICS_SCREENS_PACKAGE.utilities")

            statisticsScreen.dependsOn(summaryTab, workoutsTab)
            statisticsSettingsScreen.dependsOn(summaryTab, workoutsTab, charts, text, utilities)
            summaryTab.dependsOn(workoutsTab, charts, text, utilities)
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
