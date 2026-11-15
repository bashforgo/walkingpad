package dev.bashforgo.walkingpad.app

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.Test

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
            val statisticsScreen = Layer("Statistics screen", "$ROOT_PACKAGE.ui.statistics")
            val ui = Layer("UI", "$ROOT_PACKAGE.ui")
            val association = Layer("Association", "$ROOT_PACKAGE.association")
            val healthConnect = Layer("Health Connect", "$ROOT_PACKAGE.health.connect")
            val statisticsSettings =
                Layer("Statistics settings", "$ROOT_PACKAGE.statistics.settings")
            val statistics = Layer("Statistics", "$ROOT_PACKAGE.statistics")
            val panel = Layer("Panel", "$ROOT_PACKAGE.panel")
            val history = Layer("History", "$ROOT_PACKAGE.history")
            val treadmill = Layer("Treadmill", "$ROOT_PACKAGE.treadmill")
            val units = Layer("Units", "$ROOT_PACKAGE.units")
            val extensions = Layer("Extensions", "$ROOT_PACKAGE.extensions")

            navigation.dependsOn(treadmillScreen, settingsScreen, statisticsScreen, ui, treadmill)
            treadmillScreen.dependsOn(ui, treadmill, units)
            settingsScreen.dependsOn(ui, association, treadmill, units)
            statisticsScreen.dependsOn(
                ui,
                statisticsSettings,
                statistics,
                history,
                panel,
                units,
                extensions,
            )
            ui.dependsOn(treadmill, units)
            association.dependsOn(ui, treadmill)
            healthConnect.dependsOn(ui, history, extensions)
            statisticsSettings.dependsOn(statistics)
            statistics.dependsOn(history, units)
            history.dependsOn(treadmill, units)
            panel.dependsOn(treadmill, units)
            treadmill.dependsOn(units)
            units.dependsOn(extensions)
            extensions.dependsOnNothing()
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
