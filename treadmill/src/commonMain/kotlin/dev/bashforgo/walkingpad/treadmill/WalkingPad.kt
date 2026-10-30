package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.Advertisement
import com.juul.kable.Bluetooth
import com.juul.kable.Characteristic
import com.juul.kable.Peripheral
import com.juul.kable.Scanner
import com.juul.kable.State
import com.juul.kable.WriteType
import com.juul.kable.characteristicOf
import com.juul.kable.logs.Logging
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val WALKINGPAD_SERVICE = Bluetooth.BaseUuid + 0xfe00
private val NOTIFY_CHARACTERISTIC =
    characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe01)
private val WRITE_CHARACTERISTIC = characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe02)

private val REPLY_TIMEOUT = 3.seconds

// Reply frames come within ~300 ms of the request.
private val PROPERTIES_QUIET_TIME = 1.seconds
private const val CONNECT_ATTEMPTS = 3
private val RECONNECT_PAUSE = 1.seconds

private val logger = KotlinLogging.logger {}

/**
 * A KingSmith WalkingPad treadmill reachable over BLE.
 *
 * Logs through kotlin-logging (SLF4J on the JVM): every packet sent and received at debug level,
 * raw and before parsing, with its bytes in the `hex` key-value; Kable's events under its own tags.
 */
public class WalkingPad(candidate: Candidate) : AutoCloseable {
    private val peripheral = Peripheral(candidate.advertisement) {
        logging {
            engine = KableLogEngine
            // Data would repeat every packet as hex; the packet logs already carry the bytes.
            level = Logging.Level.Events
            format = Logging.Format.Compact
        }
    }

    public val name: String? = candidate.name

    public val connectionState: StateFlow<State> = peripheral.state

    // Every reply frame while connected, from one notification subscription. Kable runs an
    // observation's onSubscription action only for its first subscriber, so each request
    // subscribes here instead and writes from this flow's onSubscription.
    private val replies = MutableSharedFlow<ByteArray>()

    /**
     * Connects and starts listening for notifications, suspending until both are done. Returns at
     * once if already connected. Fails if the WalkingPad characteristics are still missing after a
     * few connections.
     */
    public suspend fun connect() {
        if (connectionState.value is State.Connected) return
        listen(connectWithRetries())
    }

    // Starts only after the characteristic check: an observation that exists during connect()
    // makes Kable fail the connection when discovery comes back empty, defeating the retries.
    private suspend fun listen(connection: CoroutineScope) {
        val listening = CompletableDeferred<Unit>()
        connection.launch {
            peripheral.observe(NOTIFY_CHARACTERISTIC) { listening.complete(Unit) }
                .onEach { notification -> logPacket("Received", notification) }
                .frames()
                .collect { replies.emit(it) }
        }.invokeOnCompletion { cause ->
            listening.completeExceptionally(cause ?: IllegalStateException("Stopped listening"))
        }
        listening.await()
    }

    private suspend fun connectWithRetries(): CoroutineScope {
        repeat(CONNECT_ATTEMPTS - 1) { attempt ->
            val connection = peripheral.connect()
            val missing = missingCharacteristics()
            if (missing.isEmpty()) return connection
            logger.warn {
                "Connection ${attempt + 1}: service discovery missed " +
                    "${missing.map { it.characteristicUuid }}; reconnecting"
            }
            peripheral.disconnect()
            // Kable's JVM backend cancels the current connection when BlueZ reports a disconnect.
            // That report can arrive after disconnect() returns and would cancel the next one.
            delay(RECONNECT_PAUSE)
        }
        val connection = peripheral.connect()
        val missing = missingCharacteristics()
        check(missing.isEmpty()) {
            "Service discovery missed ${missing.map { it.characteristicUuid }} " +
                "after $CONNECT_ATTEMPTS connections"
        }
        return connection
    }

    // On the CLI host, BlueZ often finishes service discovery with no services at all. Kable
    // discovers once per connection, so reconnect.
    private fun missingCharacteristics(): List<Characteristic> {
        val discovered = peripheral.services.value.orEmpty().flatMap { it.characteristics }
        return listOf(NOTIFY_CHARACTERISTIC, WRITE_CHARACTERISTIC).filter { wanted ->
            discovered.none {
                it.serviceUuid == wanted.serviceUuid &&
                    it.characteristicUuid == wanted.characteristicUuid
            }
        }
    }

    /** Disconnects, or cancels a connection attempt, suspending until disconnected. */
    public suspend fun disconnect() {
        peripheral.disconnect()
    }

    /**
     * Asks the connected treadmill for its [DeviceInfo]. This also sets its clock to UTC, which
     * ends the workout if the belt is stopped: time, distance and steps go to 0. A running
     * workout is kept. So ask once, before the workout, and keep the result.
     */
    public suspend fun deviceInfo(): DeviceInfo = withTimeoutOrNull(REPLY_TIMEOUT) {
        replies.onSubscription { write(deviceInfoRequest(Clock.System.now())) }
            .mapNotNull(::parseDeviceInfo)
            .first()
    } ?: error("No device info reply within $REPLY_TIMEOUT")

    /**
     * Reads these [properties] from the connected treadmill. Read-only. The treadmill often
     * leaves some out of a reply, so those still missing are asked for again, up to [retries]
     * times; any still missing then are missing from the values. Each round asks for all missing
     * properties at once, in as few requests as fit. A reply can come in several frames; it ends
     * when all are in or no more come for a moment. Fails only if no request gets a reply.
     */
    public suspend fun properties(
        properties: Set<Property<*>>,
        retries: Int = DEFAULT_PROPERTY_RETRIES
    ): PropertyValues {
        require(properties.isNotEmpty()) { "No properties to read" }
        require(retries >= 0) { "Retries must not be negative: $retries" }
        suspend fun read(wanted: Set<Property<*>>) = wanted.chunked(MAX_PROPERTIES_PER_REQUEST)
            .map { chunk ->
                val request = propertiesRequest(chunk.toSet())
                replies.onSubscription { write(request) }
                    .mapNotNull(::parseProperties)
                    .propertiesReply(chunk.toSet(), REPLY_TIMEOUT, PROPERTIES_QUIET_TIME)
            }

        // A request sometimes gets no reply at all, even when others do, so that alone isn't
        // a failure.
        tailrec suspend fun readMissing(
            values: Map<Property<*>, List<Byte>>,
            replied: Boolean,
            retriesLeft: Int
        ): PropertyValues {
            val missing = properties - values.keys
            if (missing.isEmpty() || retriesLeft < 0) {
                check(replied) { "No reply to reading $properties" }
                return PropertyValues(values)
            }
            val read = read(missing)
            return readMissing(
                values + read.filterNotNull().fold(emptyMap()) { merged, reply -> merged + reply },
                replied || read.any { it != null },
                retriesLeft - 1
            )
        }

        return readMissing(emptyMap(), replied = false, retriesLeft = retries)
    }

    /**
     * The connected treadmill's [Status], polled every [pollInterval] while collected. Polling only
     * reads; it never changes the belt.
     */
    public fun status(pollInterval: Duration = DEFAULT_STATUS_POLL_INTERVAL): Flow<Status> {
        require(pollInterval.isPositive()) { "Poll interval must be positive: $pollInterval" }
        return channelFlow {
            replies.onSubscription { launch { pollStatus(pollInterval) } }
                .mapNotNull(::parseStatus)
                .collect { send(it) }
        }
    }

    private suspend fun pollStatus(pollInterval: Duration): Nothing {
        while (true) {
            write(statusRequest)
            delay(pollInterval)
        }
    }

    private suspend fun write(frame: ByteArray) {
        logPacket("Sent", frame)
        // FE02 only supports write without response.
        peripheral.write(WRITE_CHARACTERISTIC, frame, WriteType.WithoutResponse)
    }

    override fun close() {
        peripheral.close()
    }

    public companion object {
        /**
         * How often [status] polls unless told otherwise.
         */
        public val DEFAULT_STATUS_POLL_INTERVAL: Duration = 1.seconds

        /** How often [properties] asks again for properties left out of a reply. */
        public const val DEFAULT_PROPERTY_RETRIES: Int = 3

        /** Nearby BLE devices advertising the WalkingPad service, as [Candidate]s. */
        public fun scan(): Flow<Candidate> =
            Scanner { filters { match { services = listOf(WALKINGPAD_SERVICE) } } }
                .advertisements
                .map(::Candidate)

        /** Scans until the WalkingPad with this [macAddress] shows up. */
        public suspend fun find(macAddress: String): Candidate =
            scan().first { it.macAddress.equals(macAddress, ignoreCase = true) }
    }

    /** A scanned device that advertises the WalkingPad service. */
    public class Candidate internal constructor(internal val advertisement: Advertisement) {
        public val name: String? get() = advertisement.name
        public val identifier: String get() = "${advertisement.identifier}"

        /** MAC address as `AA:BB:CC:DD:EE:FF`, if the advertisement carries it. */
        public val macAddress: String? get() = advertisement.manufacturerData?.let(::macAddress)
        public val rssi: Int get() = advertisement.rssi
    }
}

// A notification can hold several frames or part of one, so packets are logged unparsed.
private fun logPacket(direction: String, bytes: ByteArray) = logger.atDebug {
    message = direction
    payload = mapOf("hex" to bytes.joinToString(" ") { it.toUByte().toHexString().uppercase() })
}
