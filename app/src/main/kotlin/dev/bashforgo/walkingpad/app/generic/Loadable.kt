package dev.bashforgo.walkingpad.app.generic

/** A value read in the background: the [value] to show, and whether it's the latest read. */
sealed interface Loadable<out T> {
    val value: T

    /** [value] is the latest read. */
    data class Loaded<out T>(override val value: T) : Loadable<T>

    /** [value] stands in, the last one read or a placeholder, until the read ends. */
    data class Loading<out T>(override val value: T) : Loadable<T>
}
