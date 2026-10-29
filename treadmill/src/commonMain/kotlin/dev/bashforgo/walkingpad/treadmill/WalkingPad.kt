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
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withTimeoutOrNull

private val WALKINGPAD_SERVICE = Bluetooth.BaseUuid + 0xfe00
private val NOTIFY_CHARACTERISTIC =
    characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe01)
private val WRITE_CHARACTERISTIC = characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe02)

private val REPLY_TIMEOUT = 3.seconds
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

    /**
     * Connects, suspending until connected. Returns at once if already connected. Fails if the
     * WalkingPad characteristics are still missing after a few connections.
     */
    public suspend fun connect() {
        repeat(CONNECT_ATTEMPTS - 1) { attempt ->
            peripheral.connect()
            val missing = missingCharacteristics()
            if (missing.isEmpty()) return
            logger.warn {
                "Connection ${attempt + 1}: service discovery missed " +
                    "${missing.map { it.characteristicUuid }}; reconnecting"
            }
            peripheral.disconnect()
            // Kable's JVM backend cancels the current connection when BlueZ reports a disconnect.
            // That report can arrive after disconnect() returns and would cancel the next one.
            delay(RECONNECT_PAUSE)
        }
        peripheral.connect()
        val missing = missingCharacteristics()
        check(missing.isEmpty()) {
            "Service discovery missed ${missing.map { it.characteristicUuid }} " +
                "after $CONNECT_ATTEMPTS connections"
        }
    }

    // On the CLI host, BlueZ often finishes service discovery with no services at all, and Kable
    // then only logs the failed subscription. Kable discovers once per connection, so reconnect.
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

    /** Asks the connected treadmill for its [DeviceInfo]. This also sets its clock to UTC. */
    public suspend fun deviceInfo(): DeviceInfo = withTimeoutOrNull(REPLY_TIMEOUT) {
        notifications { send(deviceInfoRequest(Clock.System.now())) }
            .frames()
            .mapNotNull(::parseDeviceInfo)
            .first()
    } ?: error("No device info reply within $REPLY_TIMEOUT")

    private fun notifications(onSubscription: suspend () -> Unit): Flow<ByteArray> = peripheral
        .observe(NOTIFY_CHARACTERISTIC, onSubscription)
        .onEach { notification -> logPacket("Received", notification) }

    private suspend fun send(frame: ByteArray) {
        logPacket("Sent", frame)
        // FE02 only supports write without response.
        peripheral.write(WRITE_CHARACTERISTIC, frame, WriteType.WithoutResponse)
    }

    override fun close() {
        peripheral.close()
    }

    public companion object {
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
