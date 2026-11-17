package dev.bashforgo.walkingpad.lib

/**
 * A connection's traffic so far: the [numberOfFrames] received, and whether a request was written
 * since the last of them came ([isRequestInFlight]). One value, so a write is counted against the
 * frames as they stood when it was marked, and a frame clears the mark as it's counted.
 */
internal data class Traffic(val numberOfFrames: Int, val isRequestInFlight: Boolean) {
    companion object {
        /** A new connection's: nothing received, nothing written. */
        val NONE = Traffic(numberOfFrames = 0, isRequestInFlight = false)
    }
}
