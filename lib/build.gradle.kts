import dev.detekt.gradle.Detekt
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.detekt)
}

kotlin {
    jvmToolchain(
        libs.versions.jvm.toolchain
            .get()
            .toInt()
    )
    explicitApi()

    compilerOptions {
        allWarningsAsErrors = true
    }

    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    android {
        namespace = "dev.bashforgo.walkingpad.lib"
        compileSdk =
            libs.versions.android.compileSdk
                .get()
                .toInt()
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        withHostTest {}
    }
    jvm()

    sourceSets {
        commonMain.dependencies {
            api(libs.kable.core)
            api(libs.kotlinx.coroutines.core)
            // Its Schedule is part of the public API (WalkingPad.link).
            api(libs.arrow.resilience)
            implementation(libs.arrow.core)
            implementation(libs.arrow.fx.coroutines)
            implementation(libs.kotlin.logging)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        // kotlin-logging needs an SLF4J backend at runtime; the library leaves it to the host.
        listOf(jvmTest, named("androidHostTest")).forEach { sourceSet ->
            sourceSet.dependencies { runtimeOnly(libs.logback.classic) }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

// The plain `detekt` task has no sources in a KMP module;
// run the per-compilation tasks (with type resolution) instead.
tasks.named("check") {
    dependsOn(
        tasks.withType<Detekt>().matching { task ->
            task.name != "detekt" &&
                !task.name.endsWith("SourceSet")
        }
    )
}
