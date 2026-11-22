import dev.detekt.gradle.Detekt

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Navigation 3 saves the back stack's keys, and typed DataStore its files, with
    // kotlinx.serialization.
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.detekt)
    alias(libs.plugins.sqldelight)
}

android {
    namespace = "dev.bashforgo.walkingpad.app"
    compileSdk =
        libs.versions.android.compileSdk
            .get()
            .toInt()

    defaultConfig {
        applicationId = "dev.bashforgo.walkingpad"
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.android.targetSdk
                .get()
                .toInt()
        versionCode = 1
        versionName = "0.1"
    }

    // AGP registers a Compose Preview task (Layoutlib runfiles) for every Compose variant; it fails
    // to configure, and breaks `./gradlew tasks`, unless the variant has unit tests that include
    // Android resources. Release unit tests: gradle.properties.
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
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
}

dependencies {
    implementation(project(":lib"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.service)
    implementation(libs.lifecycle.process)
    implementation(libs.lifecycle.viewmodel.navigation3)
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)
    implementation(libs.startup.runtime)
    implementation(libs.core)
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.datastore)
    implementation(libs.kotlin.logging)
    // The SLF4J backend for the library's kotlin-logging: logcat, with key-values. Neither
    // kotlin-logging nor logback-android brings the SLF4J API at runtime.
    runtimeOnly(libs.slf4j.api)
    runtimeOnly(libs.logback.android)
    implementation(libs.sqldelight.android.driver)
    implementation(libs.sqldelight.coroutines.extensions)
    implementation(libs.health.connect.client)
    implementation(libs.vico.compose)
    implementation(libs.vico.compose.m3)
    // Android unit tests run on JUnit 4; without the KMP plugin, kotlin-test needs it named.
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.sqldelight.sqlite.driver)
    testImplementation(libs.health.connect.testing)
    testImplementation(libs.konsist)
}

sqldelight {
    databases {
        create("HistoryDatabase") {
            packageName = "dev.bashforgo.walkingpad.app.history.database"
            dialect(libs.sqldelight.sqlite.dialect)
            // Every released schema, as <version>.db, so `check` verifies each .sqm migration.
            schemaOutputDirectory = file("src/main/sqldelight/databases")
            verifyMigrations = true
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

tasks.named("check") {
    dependsOn(tasks.withType<Detekt>().matching { task -> task.name != "detekt" })
}

// SQLDelight's generated queries aren't ours to lint. shortcut: detekt then can't resolve their
// types ("compiler errors found during analysis") until it puts a variant's compiled classes on
// its classpath under AGP's built-in Kotlin (detekt PR #9403); adding them here would replace the
// classpath it sets as a convention.
tasks.withType<Detekt>().configureEach {
    exclude { element -> element.file.invariantSeparatorsPath.contains("/build/generated/") }
}

// Release unit tests exist only for the Compose Preview task (gradle.properties); debug runs them.
tasks.matching { task -> task.name == "testReleaseUnitTest" }.configureEach { enabled = false }
