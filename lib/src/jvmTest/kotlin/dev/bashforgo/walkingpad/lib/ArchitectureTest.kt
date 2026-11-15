package dev.bashforgo.walkingpad.lib

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.architecture.KoArchitectureCreator.assertArchitecture
import com.lemonappdev.konsist.api.architecture.Layer
import com.lemonappdev.konsist.api.ext.list.withName
import com.lemonappdev.konsist.api.verify.assertFalse
import kotlin.test.Test

class ArchitectureTest {
    /**
     * The wire format sits under the public API, and the unchecked requests over it. Two edges go
     * back up, as decided: `frames` knows `Property` and the legacy types, and the checked
     * requests call their unchecked twins. Konsist rejects a cycle of `dependsOn`, so `frames` and
     * `unchecked` name what they may not import instead.
     */
    @Test
    fun `packages depend downward only`() {
        Konsist.scopeFromProduction(moduleName = ":lib").assertArchitecture {
            val api = Layer("API", "dev.bashforgo.walkingpad.lib")
            val unchecked = Layer("Unchecked", "dev.bashforgo.walkingpad.lib.unchecked")
            val legacy = Layer("Legacy", "dev.bashforgo.walkingpad.lib.legacy")
            val testing = Layer("Testing", "dev.bashforgo.walkingpad.lib.testing")
            val frames = Layer("Frames", "dev.bashforgo.walkingpad.lib.frames")
            val model = Layer("Model", "dev.bashforgo.walkingpad.lib.model")
            val kable = Layer("Kable", "dev.bashforgo.walkingpad.lib.kable")
            val extensions = Layer("Extensions", "dev.bashforgo.walkingpad.lib.extensions")
            val utilities = Layer("Utilities", "dev.bashforgo.walkingpad.lib.utilities")

            api.dependsOn(unchecked, frames, model, kable, extensions, utilities)
            unchecked.doesNotDependOn(legacy, testing, kable)
            legacy.dependsOn(api, unchecked, frames, model, extensions, utilities)
            testing.dependsOn(api, unchecked, legacy, frames, model, extensions, utilities)
            frames.doesNotDependOn(unchecked, testing, kable)
            model.dependsOn(extensions, utilities)
            kable.dependsOnNothing()
            extensions.dependsOnNothing()
            utilities.dependsOnNothing()
        }
    }

    /** They hold what the treadmill sends and takes: any other unit is the host's to convert to. */
    @Test
    fun `speeds and distances know no unit system`() {
        Konsist.scopeFromProduction(moduleName = ":lib")
            .files
            .withName("Speed", "Distance")
            .assertFalse { file -> "UnitSystem" in file.text }
    }
}
