package dev.bashforgo.walkingpad.lib

import com.juul.kable.Peripheral
import com.juul.kable.PeripheralBuilder
import com.juul.kable.State
import com.juul.kable.logs.Logging
import dev.bashforgo.walkingpad.lib.kable.KableLogEngine
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.StateFlow

/**
 * A KingSmith WalkingPad treadmill reachable over BLE. Talk to it through a [Connection]: one
 * from [withConnection] for one-off work, or the ones [link] keeps up.
 *
 * Sends at most one frame per [throttleInterval], through a queue: belt control first, then
 * settings, then reads.
 *
 * Logs through kotlin-logging (SLF4J on the JVM), one logger per area, named after its file
 * (`dev.bashforgo.walkingpad.lib.Transmitter`, `…Listener`, `…WalkingPadConnectExtension`, …), so
 * the host can set a level per area. Frames carry their bytes in the `hex` key-value.
 * - error: nothing; failures go to the caller.
 * - warn: connect retries, link drops, writes that fail, sending that falls behind, and every
 *   unknown the treadmill sends (an enum code, a property ID, a panel bit) each time it decodes.
 * - info: found, connecting, connected, disconnecting, link up.
 * - debug: every packet sent and received, raw and before parsing; each parsed reply with its
 *   request, requests that got no reply or weren't sent, listening started and stopped.
 * - trace: each request queued, each frame reassembled, each scanned advertisement.
 *
 * Kable's events go to loggers named after its tags.
 */
public class WalkingPad internal constructor(
    internal val peripheral: Peripheral,
    /** The least time between two frames sent. */
    public val throttleInterval: Duration = DEFAULT_THROTTLE_INTERVAL,
) : AutoCloseable {
    public constructor(
        candidate: Candidate,
        throttleInterval: Duration = DEFAULT_THROTTLE_INTERVAL,
    ) : this(Peripheral(candidate.advertisement, configurePeripheral), throttleInterval)

    init {
        require(throttleInterval.isPositive()) {
            "Throttle interval must be positive: $throttleInterval"
        }
    }

    public val connectionState: StateFlow<State> = peripheral.state

    override fun close() {
        peripheral.close()
    }

    /** Extended with [scan], [find] and the defaults of the capabilities. */
    public companion object {
        /**
         * The default [throttleInterval]. One frame per 1000 ms tick is known to
         * work; frames a few milliseconds apart can get lost.
         */
        public val DEFAULT_THROTTLE_INTERVAL: Duration = 200.milliseconds
    }
}

/**
 * Logs events only: data would repeat every packet as hex; the packet logs already carry the
 * bytes.
 */
internal val configurePeripheral: PeripheralBuilder.() -> Unit = {
    logging {
        engine = KableLogEngine
        level = Logging.Level.Events
        format = Logging.Format.Compact
    }
}
