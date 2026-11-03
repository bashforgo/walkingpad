import dev.detekt.gradle.Detekt
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi

// A JVM-only KMP module rather than plain kotlin("jvm"): the Kotlin LSP can't resolve a
// plain-JVM module's dependency on the KMP :lib module.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.detekt)
}

kotlin {
    jvmToolchain(
        libs.versions.jvm.toolchain
            .get()
            .toInt(),
    )

    compilerOptions {
        allWarningsAsErrors = true
    }

    jvm {
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        binaries {
            executable {
                applicationName = "walkingpad"
                mainClass = "dev.bashforgo.walkingpad.cli.MainKt"
                // Kable's btleplug backend loads its native library through JNA.
                applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
            }
        }
    }

    sourceSets {
        jvmMain.dependencies {
            implementation(project(":lib"))
            implementation(libs.clikt)
            implementation(libs.logback.classic)
            runtimeOnly(libs.logstash.logback.encoder)
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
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
        },
    )
}
