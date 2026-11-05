package dev.bashforgo.walkingpad.lib.testing

/**
 * Marks API for tests and previews only: what it builds never came from a treadmill. Using it
 * needs an explicit opt-in, e.g. `@file:OptIn(TestOnly::class)` in a test file.
 */
@RequiresOptIn(
    "For tests and previews only: what it builds never came from a treadmill.",
    RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
public annotation class TestOnly
