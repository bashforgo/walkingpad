package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.extensions.fromByte
import dev.bashforgo.walkingpad.lib.frames.PROPERTY_VALUES_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.Request
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime
import kotlin.time.times
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource

private val REPLY_TIMEOUT = 1.seconds
private val REPLY_DELAY = 200.milliseconds

// Virtual time can only be read through experimental test APIs.
@OptIn(ExperimentalCoroutinesApi::class)
class PropertiesReadTest {
    private val handrail = Property.HANDRAIL to value(0x00)
    private val maxSpeed = Property.MAX_SPEED to value(0x78)
    private val initial = Property.INITIAL to value(0x04)
    private val mode = Property.MODE to value(0x01)
    private val wanted: Set<Property<*>> =
        setOf(Property.HANDRAIL, Property.MAX_SPEED, Property.INITIAL)

    private val replies = MutableSharedFlow<ByteArray>()
    private val requests = mutableListOf<Set<Property<*>>>()

    @Test
    fun endsAsSoonAsAllAreIn() = runTest {
        assertEquals(
            REPLY_DELAY,
            testTimeSource.measureTime {
                val all = rawValues(handrail, maxSpeed, initial)
                assertEquals(
                    Reply.Received(PropertyValues(all)),
                    read(backgroundScope, wanted) { listOf(all) },
                )
            },
        )
        assertEquals(listOf(wanted), requests)
    }

    @Test
    fun mergesAReplySplitOverFramesAndDropsOthers() = runTest {
        assertEquals(
            Reply.Received(PropertyValues(rawValues(handrail, maxSpeed, initial))),
            read(backgroundScope, wanted) {
                listOf(rawValues(handrail, mode), rawValues(maxSpeed), rawValues(initial))
            },
        )
    }

    @Test
    fun asksAgainForTheMissingOnes() = runTest {
        assertEquals(
            Reply.Received(PropertyValues(rawValues(handrail, maxSpeed, initial))),
            read(backgroundScope, wanted) {
                val isFirstRequest = requests.size == 1
                listOf(if (isFirstRequest) rawValues(handrail, maxSpeed) else rawValues(initial))
            },
        )
        assertEquals(listOf(wanted, setOf<Property<*>>(Property.INITIAL)), requests)
    }

    @Test
    fun givesUpAfterTheRetries() = runTest {
        assertEquals(
            3 * REPLY_TIMEOUT,
            testTimeSource.measureTime {
                assertEquals(
                    Reply.Received(PropertyValues(rawValues(handrail, maxSpeed))),
                    read(backgroundScope, wanted, numberOfRetries = 2) {
                        listOf(rawValues(handrail, maxSpeed))
                    },
                )
            },
        )
        assertEquals(
            listOf(
                wanted,
                setOf<Property<*>>(Property.INITIAL),
                setOf<Property<*>>(Property.INITIAL),
            ),
            requests,
        )
    }

    @Test
    fun splitsIntoRequestsThatFit() = runTest {
        val all = Property.entries.toSet()
        val values = read(backgroundScope, all) { asked -> listOf(zeros(asked)) }
        assertEquals(all, assertIs<Reply.Received<PropertyValues>>(values).value.properties)
        assertEquals(listOf(15, 15), requests.map { request -> request.size })
    }

    @Test
    fun isNoReplyWhenNothingReplies() = runTest {
        assertEquals(Reply.NoReply, read(backgroundScope, wanted) { emptyList() })
    }

    @Test
    fun stopsAtOnceWhenTheConnectionEnds() = runTest {
        val all = Property.entries.toSet()

        assertEquals(
            Reply.Disconnected,
            read(backgroundScope, all, written = Reply.Disconnected) { emptyList() },
        )
        assertEquals(1, requests.size)
    }

    // A fake treadmill: replies to each request with the frames [reply] gives, REPLY_DELAY later.
    // Each request is [written].
    private suspend fun read(
        scope: CoroutineScope,
        properties: Set<Property<*>>,
        numberOfRetries: Int = 3,
        written: Reply<Unit> = Reply.Received(Unit),
        reply: (Set<Property<*>>) -> List<RawPropertyValues>,
    ): Reply<PropertyValues> = readProperties(
        replies,
        { request ->
            val asked = requested(request)
            requests += asked
            val frames = reply(asked)
            scope.launch {
                delay(REPLY_DELAY)
                frames.forEach { values -> replies.emit(frame(values)) }
            }
            written
        },
        properties,
        numberOfRetries,
        REPLY_TIMEOUT,
    )

    // `F7 B1 N ID1 … IDN CHK FD`
    private fun requested(request: Request) = request.frame.drop(3).take(request.frame[2].toInt())
        .mapNotNull(Property.Companion::fromId)
        .toSet()

    // `F8 B2 N ID1 V1… CHK FD`; parsing doesn't check the checksum.
    private fun frame(values: RawPropertyValues): ByteArray {
        val payload = values.flatMap { (property, value) -> listOf(property.id) + value }
        return byteArrayOf(0xF8.toByte(), PROPERTY_VALUES_COMMAND_BYTE, payload.size.toByte()) +
            payload + byteArrayOf(0, 0xFD.toByte())
    }

    private fun zeros(properties: Set<Property<*>>) =
        properties.associateWith { property -> List(property.length) { 0.toByte() } }

    private fun value(byte: Int) = listOf(byte.toByte())
}
