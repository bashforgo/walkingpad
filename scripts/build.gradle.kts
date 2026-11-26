import dev.detekt.gradle.Detekt

// A JVM-only KMP module, as :cli is: the Kotlin LSP can't resolve a plain-JVM module's
// dependency on the KMP :lib module.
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

    jvm()

    sourceSets {
        jvmTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

/** Every script's classes and their dependencies. */
val jvmMain = kotlin.jvm().compilations.getByName("main")

tasks.register<JavaExec>("icons") {
    description = "Downloads the icons.files Material Symbols into icons.resourceDirectory."
    classpath = files(jvmMain.output.allOutputs, jvmMain.runtimeDependencyFiles)
    mainClass = "dev.bashforgo.walkingpad.scripts.IconsKt"
    workingDir = rootDir
    args(
        providers.gradleProperty("icons.resourceDirectory").get(),
        providers.gradleProperty("icons.files").get(),
    )
}

tasks.register<JavaExec>("fonts") {
    description = "Downloads the fonts.files Google Fonts files into fonts.resourceDirectory."
    classpath = files(jvmMain.output.allOutputs, jvmMain.runtimeDependencyFiles)
    mainClass = "dev.bashforgo.walkingpad.scripts.FontsKt"
    workingDir = rootDir
    args(
        providers.gradleProperty("fonts.resourceDirectory").get(),
        providers.gradleProperty("fonts.files").get(),
    )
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
