package dev.bashforgo.walkingpad.app

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.Test
import kotlin.test.assertTrue

class ArchitectureTest {
    /**
     * The app below the root package (activity, gate, service), which composes the rest, and the
     * history's generated database. A scope skips `build/` unless a folder in it is asked for by
     * name: the debug folder, as only the debug unit tests run, once the database is generated.
     */
    private val belowRoot = (
        Konsist.scopeFromProduction(moduleName = ":app") +
            Konsist.scopeFromDirectory(GENERATED_HISTORY_DATABASE_DIRECTORY)
        ).slice { file -> file.packagee?.name != ROOT_PACKAGE }

    // The layers of `packages depend downward only`, out of it to keep it under detekt's cap.

    private val navigation = Layer("Navigation", "$ROOT_PACKAGE.navigation")

    /** The treadmill screen and, in its subpackage, the readout layout screen. */
    private val treadmillScreens = Layer("Treadmill screens", "$ROOT_PACKAGE.ui.treadmill..")

    /** The settings screen and, in its subpackage, the advanced settings screen. */
    private val settingsScreens = Layer("Settings screens", "$ROOT_PACKAGE.ui.settings..")

    /** The statistics screens, whose subpackages' own layers are in their test. */
    private val statisticsScreens = Layer("Statistics screens", "$STATISTICS_SCREENS_PACKAGE..")
    private val ui = Layer("UI", "$ROOT_PACKAGE.ui")
    private val uiText = Layer("UI text", "$ROOT_PACKAGE.ui.text")

    /** Helpers on Material's types. */
    private val uiMaterial3 = Layer("UI Material 3", "$ROOT_PACKAGE.ui.material3")

    /** What the previews use; its `PreviewData.kt` is left out of the test. */
    private val uiPreview = Layer("UI preview", "$ROOT_PACKAGE.ui.preview")
    private val association = Layer("Association", "$ROOT_PACKAGE.association")
    private val healthConnect = Layer("Health Connect", "$ROOT_PACKAGE.health.connect")
    private val statisticsSettings =
        Layer("Statistics settings", "$ROOT_PACKAGE.statistics.settings")
    private val statistics = Layer("Statistics", "$ROOT_PACKAGE.statistics")
    private val panel = Layer("Panel", "$ROOT_PACKAGE.panel")
    private val history = Layer("History", "$ROOT_PACKAGE.history")

    /** The generated database, its rows and the types its columns are made of. */
    private val historyDatabase = Layer("History database", "$ROOT_PACKAGE.history.database..")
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
                treadmillScreens,
                settingsScreens,
                statisticsScreens,
                ui,
                uiText,
                treadmill,
            )
            treadmillScreens.dependsOn(
                ui,
                uiText,
                uiPreview,
                history,
                treadmill,
                treadmillExtensions,
                units,
                generic,
            )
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
                historyDatabase,
                panel,
                units,
                extensions,
                generic,
            )
            ui.dependsOn(uiText, uiMaterial3, uiPreview, treadmill, units)
            uiText.dependsOn(treadmill, units)
            uiPreview.dependsOnNothing()
            association.dependsOn(ui, uiPreview, treadmill)
            healthConnect.dependsOn(ui, uiPreview, history, historyDatabase, extensions)
            statisticsSettings.dependsOn(statistics, generic)
            statistics.dependsOn(history, historyDatabase, units, generic)
            history.dependsOn(historyDatabase, treadmill, treadmillExtensions, units, generic)
            historyDatabase.dependsOn(units)
            panel.dependsOn(treadmill, units, generic)
            treadmill.dependsOn(treadmillExtensions, units, generic)
            treadmillExtensions.dependsOnNothing()
            units.dependsOn(extensions)
            extensions.dependsOnNothing()
            generic.dependsOnNothing()
        }
    }

    /**
     * Inside the statistics screens: the screen over its tabs, the settings screen over the
     * pieces it draws as examples, the workout screen, then what they share: the bests, the
     * metrics, the charts, the text, the utilities.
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
            val bests = Layer("Bests", "$STATISTICS_SCREENS_PACKAGE.bests")
            val metrics = Layer("Metrics", "$STATISTICS_SCREENS_PACKAGE.metrics")
            val charts = Layer("Charts", "$STATISTICS_SCREENS_PACKAGE.charts")
            val text = Layer("Text", "$STATISTICS_SCREENS_PACKAGE.text")
            val utilities = Layer("Utilities", "$STATISTICS_SCREENS_PACKAGE.utilities")

            statisticsScreen.dependsOn(summaryTab, workoutsTab)
            statisticsSettingsScreen.dependsOn(
                summaryTab,
                workoutsTab,
                bests,
                charts,
                text,
                utilities,
            )
            workoutScreen.dependsOn(bests, metrics, charts, text, utilities)
            summaryTab.dependsOn(bests, metrics, charts, text, utilities)
            bests.dependsOn(workoutsTab, text)
            metrics.dependsOn(text)
            workoutsTab.dependsOn(charts, text, utilities)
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

    /**
     * The generated code is in [belowRoot]: its hand-written column types would keep the history
     * database's layer from being empty without it, so the layer check can't tell.
     */
    @Test
    fun `the scope holds the history's generated database`() {
        assertTrue(belowRoot.files.any { file -> file.hasName("HistoryQueries") })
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
private const val GENERATED_HISTORY_DATABASE_DIRECTORY =
    "app/build/generated/sqldelight/code/HistoryDatabase/debug"
