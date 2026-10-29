package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.Advertisement
import com.juul.kable.Bluetooth
import com.juul.kable.Peripheral
import com.juul.kable.Scanner
import com.juul.kable.State
import com.juul.kable.WriteType
import com.juul.kable.characteristicOf
import kotlin.time.Clock
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeoutOrNull

private val WALKINGPAD_SERVICE = Bluetooth.BaseUuid + 0xfe00
private val NOTIFY_CHARACTERISTIC =
    characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe01)
private val WRITE_CHARACTERISTIC = characteristicOf(WALKINGPAD_SERVICE, Bluetooth.BaseUuid + 0xfe02)

private val REPLY_TIMEOUT = 3.seconds

/** A KingSmith WalkingPad treadmill reachable over BLE. */
public class WalkingPad(candidate: Candidate) : AutoCloseable {
    private val peripheral = Peripheral(candidate.advertisement)

    public val name: String? = candidate.name

    public val connectionState: StateFlow<State> = peripheral.state

    /** Connects, suspending until connected. Returns at once if already connected. */
    public suspend fun connect() {
        peripheral.connect()
    }

    /** Disconnects, or cancels a connection attempt, suspending until disconnected. */
    public suspend fun disconnect() {
        peripheral.disconnect()
    }

    /** Asks the connected treadmill for its [DeviceInfo]. This also sets its clock to UTC. */
    public suspend fun deviceInfo(): DeviceInfo = withTimeoutOrNull(REPLY_TIMEOUT) {
        peripheral
            .observe(NOTIFY_CHARACTERISTIC) {
                // FE02 only supports write without response.
                peripheral.write(
                    WRITE_CHARACTERISTIC,
                    deviceInfoRequest(Clock.System.now()),
                    WriteType.WithoutResponse
                )
            }.frames()
            .mapNotNull(::parseDeviceInfo)
            .first()
    } ?: error("No device info reply within $REPLY_TIMEOUT")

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
