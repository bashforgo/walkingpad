package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.Advertisement
import com.juul.kable.Bluetooth
import com.juul.kable.Peripheral
import com.juul.kable.Scanner
import com.juul.kable.State
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map

private val SERVICE = Bluetooth.BaseUuid + 0xfe00

/** A KingSmith WalkingPad treadmill reachable over BLE. */
public class WalkingPad(candidate: Candidate) : AutoCloseable {
    private val peripheral = Peripheral(candidate.advertisement)

    public val name: String? = candidate.name

    public val connectionState: StateFlow<State> = peripheral.state

    override fun close() {
        peripheral.close()
    }

    public companion object {
        /** Nearby BLE devices advertising the WalkingPad service, as [Candidate]s. */
        public fun scan(): Flow<Candidate> =
            Scanner { filters { match { services = listOf(SERVICE) } } }
                .advertisements
                .map(::Candidate)
    }

    /** A scanned device that advertises the WalkingPad service. */
    public class Candidate internal constructor(internal val advertisement: Advertisement) {
        public val name: String? get() = advertisement.name
        public val identifier: String get() = "${advertisement.identifier}"
        public val rssi: Int get() = advertisement.rssi
    }
}
