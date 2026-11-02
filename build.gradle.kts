plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.android.lint) apply false
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.spotless)
}

// Targets are rooted at the sources, never `**/…` from the root: walking the whole tree reads
// build/ while compile tasks in the same run rewrite it, which fails the build at random.
spotless {
    val ktlintVersion = libs.versions.ktlint.get()
    kotlin {
        target(subprojects.map { project -> fileTree(project.file("src")) { include("**/*.kt") } })
        ktlint(ktlintVersion).editorConfigOverride(
            // Composables are named like classes.
            mapOf("ktlint_function_naming_ignore_when_annotated_with" to "Composable")
        )
    }
    kotlinGradle {
        target(allprojects.map { project -> project.buildFile } + file("settings.gradle.kts"))
        ktlint(ktlintVersion)
    }
    format("misc") {
        target(
            fileTree(".claude") { include("**/*.md") },
            fileTree(".") { include("*.md") },
            fileTree("gradle") { include("*.toml") },
            ".gitignore",
            ".editorconfig"
        )
        trimTrailingWhitespace()
        endWithNewline()
    }
}
