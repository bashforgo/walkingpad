package dev.bashforgo.walkingpad.lib

import com.juul.kable.Peripheral
import com.juul.kable.State
import com.juul.kable.logs.Logging
import dev.bashforgo.walkingpad.lib.kable.KableLogEngine
import dev.bashforgo.walkingpad.lib.utilities.hex
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * A KingSmith WalkingPad treadmill reachable over BLE.
 *
 * Logs through kotlin-logging (SLF4J on the JVM): every packet sent and received at debug level,
 * raw and before parsing, with its bytes in the `hex` key-value; Kable's events under its own tags.
 */
public class WalkingPad internal constructor(internal val peripheral: Peripheral) : AutoCloseable {
    public constructor(candidate: Candidate) : this(
        Peripheral(candidate.advertisement) {
            logging {
                engine = KableLogEngine
                // Data would repeat every packet as hex; the packet logs already carry the bytes.
                level = Logging.Level.Events
                format = Logging.Format.Compact
            }
        }
    )

    internal val logger = KotlinLogging.logger {}

    public val connectionState: StateFlow<State> = peripheral.state

    // Every reply frame while connected, from one notification subscription. Kable runs an
    // observation's onSubscription action only for its first subscriber, so each request
    // subscribes here instead and writes from this flow's onSubscription.
    internal val replies = MutableSharedFlow<ByteArray>()

    override fun close() {
        peripheral.close()
    }

    /** Extended with [scan], [find] and the defaults of the capabilities. */
    public companion object
}
