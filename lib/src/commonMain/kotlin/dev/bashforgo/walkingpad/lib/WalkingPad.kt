package dev.bashforgo.walkingpad.lib

import com.juul.kable.Peripheral
import com.juul.kable.State
import com.juul.kable.logs.Logging
import dev.bashforgo.walkingpad.lib.kable.KableLogEngine
import io.github.oshai.kotlinlogging.KotlinLogging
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
 * Logs through kotlin-logging (SLF4J on the JVM): every packet sent and received at debug level,
 * raw and before parsing, with its bytes in the `hex` key-value; Kable's events under its own tags.
 */
public class WalkingPad internal constructor(
    internal val peripheral: Peripheral,
    /** The least time between two frames sent. */
    public val throttleInterval: Duration = DEFAULT_THROTTLE_INTERVAL
) : AutoCloseable {
    public constructor(
        candidate: Candidate,
        throttleInterval: Duration = DEFAULT_THROTTLE_INTERVAL
    ) : this(
        Peripheral(candidate.advertisement) {
            logging {
                engine = KableLogEngine
                // Data would repeat every packet as hex; the packet logs already carry the bytes.
                level = Logging.Level.Events
                format = Logging.Format.Compact
            }
        },
        throttleInterval
    )

    init {
        require(throttleInterval.isPositive()) {
            "Throttle interval must be positive: $throttleInterval"
        }
    }

    internal val logger = KotlinLogging.logger {}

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
