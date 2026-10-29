package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.Advertisement
import com.juul.kable.Peripheral
import com.juul.kable.Scanner
import com.juul.kable.State
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapNotNull

/**
 * A KingSmith WalkingPad treadmill reachable over BLE.
 *
 * Wraps a Kable [Peripheral]; protocol commands and status parsing are added on top of this.
 */
public class WalkingPad(candidate: Candidate) : AutoCloseable {
    private val peripheral = Peripheral(candidate.advertisement)

    public val name: String? = candidate.name

    public val connectionState: StateFlow<State> = peripheral.state

    override fun close() {
        peripheral.close()
    }

    public companion object {
        /**
         * Nearby BLE devices that look like WalkingPads, as [Candidate]s rated by
         * [AdvertisementMatch].
         */
        public fun scan(): Flow<Candidate> = Scanner().advertisements.mapNotNull { advertisement ->
            matchAdvertisement(advertisement.name, advertisement.uuids)
                ?.let { Candidate(advertisement, it) }
        }
    }

    /** A scanned device and how well its advertisement fits a WalkingPad. */
    public class Candidate internal constructor(
        internal val advertisement: Advertisement,
        public val match: AdvertisementMatch
    ) {
        public val name: String? get() = advertisement.name
        public val identifier: String get() = "${advertisement.identifier}"
        public val rssi: Int get() = advertisement.rssi
    }
}
