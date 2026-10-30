package dev.bashforgo.walkingpad.treadmill

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest

private const val STATUS_BELT_STATE = 2
private const val STATUS_MODE = 4
private const val STATUS_REMOTE_KEY = 16

class FramesTest {
    // Captured from the treadmill: its reply to the info request, followed by a B2 frame.
    private val infoReply = bytes("F8 A5 4D 52 49 15 08 78 05 00 00 00 00 1C 9D 09 1E 7D 84 FD")
    private val recordId = bytes("F8 B2 05 19 6A E3 C5 BC 9E FD")
    private val time = bytes("F8 B2 03 0D 02 48 0C FD")

    // Captured from the treadmill: one property reply, which left out INITIAL.
    private val connectReadReply = bytes("F8 B2 0B 15 00 07 3C 18 78 16 00 09 1E 01 E3 FD")

    // Captured from the treadmill: one notification answering a 15-ID read, in three frames.
    private val splitReply = listOf(
        bytes("F8 B2 0F 01 02 09 00 0C 00 0D 00 00 15 00 07 3C 11 28 77 FD"),
        bytes("F8 B2 0E 02 00 00 0B 00 00 00 03 07 05 00 00 44 FD 1D FD"),
        bytes("F8 B2 0D 06 00 04 00 00 16 00 09 19 6A E4 8C 29 04 FD")
    )

    // Captured from the treadmill: walking at 4.0 km/h in manual mode, 35 s in.
    private val walkingReply = listOf(
        bytes("F8 B2 0F 01 01 09 01 0C 28 0D 00 23 07 3C 11 28 03 07 B7 FD"),
        bytes("F8 B2 0E 02 00 03 0B 00 00 CA 05 00 00 44 FD 06 00 E6 FD"),
        bytes("F8 B2 08 04 00 00 19 6A E4 A1 A8 6E FD")
    )

    // Captured from the treadmill, running in manual mode.
    private val statusReply = bytes("F8 A2 01 28 01 00 07 6C 00 00 D2 00 0B 30 00 00 00 00 4C FD")

    @Test
    fun deviceInfoRequestCarriesUtcSecondsAndChecksum() {
        assertContentEquals(
            bytes("F7 A5 6A E3 C8 03 00 00 BD FD"),
            deviceInfoRequest(Instant.fromEpochSeconds(0x6AE3C803))
        )
    }

    @Test
    fun parsesInfoReply() {
        assertEquals(
            DeviceInfo(
                model = "RI",
                sportSpeed = Speed(12.0),
                minimumSpeed = Speed(0.5),
                firmwareVersion = 9u,
                protocolVersion = 30u
            ),
            parseDeviceInfo(infoReply)
        )
    }

    @Test
    fun ignoresOtherFramesForInfo() {
        assertNull(parseDeviceInfo(recordId))
    }

    @Test
    fun statusRequestIsTheReadOnlyPoll() {
        assertContentEquals(bytes("F7 A2 00 00 A2 FD"), statusRequest)
    }

    @Test
    fun parsesStatusReply() {
        assertEquals(
            Status(
                beltState = BeltState.RUNNING,
                speed = Speed(4.0),
                mode = Mode.MANUAL,
                time = 1900.seconds,
                distance = Distance(2100u),
                steps = 2864u,
                errorCode = 0u,
                remoteKey = RemoteKey.NONE
            ),
            parseStatus(statusReply)
        )
    }

    @Test
    fun readsBeltStateFFAsLockOff() {
        assertEquals(BeltState.LOCK_OFF, statusWith(STATUS_BELT_STATE, 0xFF).beltState)
    }

    @Test
    fun readsCountdownStep() {
        assertEquals(BeltState.COUNTDOWN_2, statusWith(STATUS_BELT_STATE, 8).beltState)
    }

    @Test
    fun readsUnknownBeltState() {
        assertEquals(BeltState.UNKNOWN, statusWith(STATUS_BELT_STATE, 12).beltState)
    }

    @Test
    fun readsUnknownMode() {
        assertEquals(Mode.UNKNOWN, statusWith(STATUS_MODE, 4).mode)
    }

    @Test
    fun readsLongPressModeKey() {
        assertEquals(RemoteKey.LONG_PRESS_MODE, statusWith(STATUS_REMOTE_KEY, 0x81).remoteKey)
    }

    @Test
    fun readsUnknownRemoteKey() {
        assertEquals(RemoteKey.UNKNOWN, statusWith(STATUS_REMOTE_KEY, 5).remoteKey)
    }

    @Test
    fun ignoresOtherFramesForStatus() {
        assertNull(parseStatus(infoReply))
    }

    @Test
    fun propertiesRequestListsTheIds() {
        assertContentEquals(
            bytes("F7 B1 06 07 15 16 08 18 1E 27 FD"),
            propertiesRequest(
                linkedSetOf(
                    Property.MAX_WALKING_SPEED,
                    Property.HANDRAIL,
                    Property.MCU_VERSION,
                    Property.INITIAL,
                    Property.MAX_SPEED,
                    Property.NO_LOAD_STOP
                )
            )
        )
    }

    @Test
    fun propertiesRequestFitsOneWrite() {
        assertEquals(
            20,
            propertiesRequest(Property.entries.take(MAX_PROPERTIES_PER_REQUEST).toSet()).size
        )
    }

    @Test
    fun propertiesRequestRefusesMoreThanFitsOneWrite() {
        assertFailsWith<IllegalArgumentException> {
            propertiesRequest(Property.entries.take(MAX_PROPERTIES_PER_REQUEST + 1).toSet())
        }
    }

    @Test
    fun parsesPropertyValues() {
        assertEquals(
            rawValues(Property.RECORD_ID to value("6A E3 C5 BC")),
            parseProperties(recordId)
        )
    }

    @Test
    fun parsesTheReplyToTheConnectRead() {
        assertEquals(
            rawValues(
                Property.HANDRAIL to value("00"),
                Property.MAX_WALKING_SPEED to value("3C"),
                Property.MAX_SPEED to value("78"),
                Property.MCU_VERSION to value("00 09"),
                Property.NO_LOAD_STOP to value("01")
            ),
            parseProperties(connectReadReply)
        )
    }

    @Test
    fun parsesAValueHoldingTheEndByte() {
        assertEquals(
            rawValues(
                Property.DISTANCE to value("00 00"),
                Property.CALORIES to value("00 00 00"),
                Property.PANEL to value("07"),
                Property.TARGET to value("00 00 44 FD")
            ),
            parseProperties(splitReply[1])
        )
    }

    @Test
    fun decodesPanelReadouts() {
        assertEquals(
            setOf(PanelReadout.TIME, PanelReadout.SPEED, PanelReadout.DISTANCE),
            PanelReadout.fromBitmask(0b00111u)
        )
    }

    @Test
    fun decodesAllPanelReadouts() {
        assertEquals(PanelReadout.entries.toSet(), PanelReadout.fromBitmask(0b11111u))
    }

    @Test
    fun parsesSeveralPropertyValues() {
        assertEquals(
            rawValues(Property.MODE to value("02"), Property.TIME to value("02 48")),
            parseProperties(bytes("F8 B2 05 01 02 0D 02 48 11 FD"))
        )
    }

    @Test
    fun stopsPropertyValuesAtAnUnknownId() {
        assertEquals(
            rawValues(Property.TIME to value("02 48")),
            parseProperties(bytes("F8 B2 06 0D 02 48 20 01 02 32 FD"))
        )
    }

    @Test
    fun stopsPropertyValuesAtATruncatedValue() {
        assertEquals(rawValues(), parseProperties(bytes("F8 B2 02 0D 02 C3 FD")))
    }

    @Test
    fun decodesTheConnectRead() {
        val values = decoded(connectReadReply)
        assertEquals(Speed(6.0), values[Property.MAX_WALKING_SPEED])
        assertEquals(Speed(12.0), values[Property.MAX_SPEED])
        assertEquals(Handrail.DOWN, values[Property.HANDRAIL])
        assertEquals(9u, values[Property.MCU_VERSION])
        assertEquals(true, values[Property.NO_LOAD_STOP])
        assertNull(values[Property.INITIAL])
    }

    @Test
    fun decodesAWalkingReply() {
        val values = decoded(*walkingReply.toTypedArray())
        assertEquals(Mode.MANUAL, values[Property.MODE])
        assertEquals(BeltState.RUNNING, values[Property.BELT_STATE])
        assertEquals(Speed(4.0), values[Property.SPEED])
        assertEquals(35.seconds, values[Property.TIME])
        assertEquals(Distance(30u), values[Property.DISTANCE])
        assertEquals(2.02, values[Property.CALORIES])
        assertEquals(Speed(4.0), values[Property.STARTUP_SPEED])
        assertEquals(RemoteKey.NONE, values[Property.REMOTE_KEY])
        assertEquals(Instant.fromEpochSeconds(1793368488), values[Property.RECORD_ID])
        assertEquals(
            setOf(PanelReadout.TIME, PanelReadout.SPEED, PanelReadout.DISTANCE),
            values[Property.PANEL]
        )
    }

    @Test
    fun decodesTheLargestTime() {
        assertEquals(65_535.seconds, decodedValue(Property.TIME, "FF FF"))
    }

    @Test
    fun decodesTheLargestRecordId() {
        assertEquals(
            Instant.fromEpochSeconds(4_294_967_295),
            decodedValue(Property.RECORD_ID, "FF FF FF FF")
        )
    }

    @Test
    fun decodesSettings() {
        val values = decoded(
            bytes("F8 B2 0F 15 00 18 78 11 28 12 02 13 00 16 00 09 17 00 FC FD")
        )
        assertEquals(Sensitivity.MEDIUM, values[Property.SENSITIVITY])
        assertEquals(StartupType.REMOTE_CONTROL, values[Property.STARTUP_TYPE])
        assertEquals(UnitSystem.METRIC, values[Property.UNIT_SYSTEM])
    }

    @Test
    fun decodesUnknownCodes() {
        val values = decoded(bytes("F8 B2 04 12 07 15 05 E9 FD"))
        assertEquals(Sensitivity.UNKNOWN, values[Property.SENSITIVITY])
        assertEquals(Handrail.UNKNOWN, values[Property.HANDRAIL])
    }

    @Test
    fun ignoresOtherFramesForProperties() {
        assertNull(parseProperties(statusReply))
    }

    @Test
    fun splitsFramesSharingANotification() = runTest {
        assertFrames(listOf(infoReply, recordId, time), infoReply + recordId, time)
    }

    @Test
    fun splitsAReplyWithAnEndByteInsideAValue() = runTest {
        assertFrames(splitReply, splitReply.reduce(ByteArray::plus))
    }

    @Test
    fun joinsAFrameSplitAcrossNotifications() = runTest {
        assertFrames(listOf(infoReply), infoReply.copyOfRange(0, 7), infoReply.copyOfRange(7, 20))
    }

    @Test
    fun skipsAFrameWithBadChecksum() = runTest {
        val corrupt = infoReply.copyOf().also { it[18] = (it[18] + 1).toByte() }
        assertFrames(listOf(time), corrupt, time)
    }

    @Test
    fun skipsBytesBeforeAFrame() = runTest {
        assertFrames(listOf(time), bytes("00 FD 12") + time)
    }

    private suspend fun assertFrames(expected: List<ByteArray>, vararg notifications: ByteArray) {
        assertEquals(
            expected.map { it.toList() },
            flowOf(*notifications).frames().toList().map { it.toList() }
        )
    }

    private fun statusWith(index: Int, value: Int): Status {
        val frame = statusReply.copyOf().also { it[index] = value.toByte() }
        return assertNotNull(parseStatus(frame))
    }

    private fun value(hex: String) = bytes(hex).asList()

    private fun <T> decodedValue(property: Property<T>, hex: String): T? =
        PropertyValues(rawValues(property to value(hex)))[property]

    private fun rawValues(vararg values: Pair<Property<*>, List<Byte>>) = mapOf(*values)

    private fun decoded(vararg frames: ByteArray) =
        PropertyValues(frames.map { assertNotNull(parseProperties(it)) }.reduce { a, b -> a + b })

    private fun bytes(hex: String): ByteArray =
        hex.split(" ").map { it.toInt(16).toByte() }.toByteArray()
}
