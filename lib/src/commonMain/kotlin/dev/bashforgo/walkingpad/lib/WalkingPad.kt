package dev.bashforgo.walkingpad.lib

import com.juul.kable.Peripheral
import com.juul.kable.State
import com.juul.kable.logs.Logging
import dev.bashforgo.walkingpad.lib.kable.KableLogEngine
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Duration
import kotlinx.coroutines.channels.SendChannel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A KingSmith WalkingPad treadmill reachable over BLE.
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

    // Every reply frame while connected, from one notification subscription. Kable runs an
    // observation's onSubscription action only for its first subscriber, so each request
    // subscribes here instead, before it writes.
    internal val replies = MutableSharedFlow<ByteArray>()

    // The connection's send queue while connected, else null.
    internal val inbox = MutableStateFlow<SendChannel<Submission>?>(null)

    override fun close() {
        peripheral.close()
    }

    /** Extended with [scan], [find] and the defaults of the capabilities. */
    public companion object
}
