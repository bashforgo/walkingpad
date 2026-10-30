package dev.bashforgo.walkingpad.treadmill

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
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
                assertEquals(
                    PropertyValues(rawValues(handrail, maxSpeed, initial)),
                    read(backgroundScope, wanted) { listOf(rawValues(handrail, maxSpeed, initial)) }
                )
            }
        )
        assertEquals(listOf(wanted), requests)
    }

    @Test
    fun mergesAReplySplitOverFramesAndDropsOthers() = runTest {
        assertEquals(
            PropertyValues(rawValues(handrail, maxSpeed, initial)),
            read(backgroundScope, wanted) {
                listOf(rawValues(handrail, mode), rawValues(maxSpeed), rawValues(initial))
            }
        )
    }

    @Test
    fun asksAgainForTheMissingOnes() = runTest {
        assertEquals(
            PropertyValues(rawValues(handrail, maxSpeed, initial)),
            read(backgroundScope, wanted) {
                if (requests.size ==
                    1
                ) {
                    listOf(rawValues(handrail, maxSpeed))
                } else {
                    listOf(rawValues(initial))
                }
            }
        )
        assertEquals(listOf(wanted, setOf<Property<*>>(Property.INITIAL)), requests)
    }

    @Test
    fun givesUpAfterTheRetries() = runTest {
        assertEquals(
            3 * REPLY_TIMEOUT,
            testTimeSource.measureTime {
                assertEquals(
                    PropertyValues(rawValues(handrail, maxSpeed)),
                    read(backgroundScope, wanted, retries = 2) {
                        listOf(rawValues(handrail, maxSpeed))
                    }
                )
            }
        )
        assertEquals(
            listOf(
                wanted,
                setOf<Property<*>>(Property.INITIAL),
                setOf<Property<*>>(Property.INITIAL)
            ),
            requests
        )
    }

    @Test
    fun splitsIntoRequestsThatFit() = runTest {
        val all = Property.entries.toSet()
        assertEquals(all, read(backgroundScope, all) { listOf(zeros(it)) }.properties)
        assertEquals(listOf(15, 15), requests.map { it.size })
    }

    @Test
    fun failsWhenNothingReplies() = runTest {
        assertFailsWith<IllegalStateException> { read(backgroundScope, wanted) { emptyList() } }
    }

    // A fake treadmill: answers each request with the frames [answer] gives, REPLY_DELAY later.
    private suspend fun read(
        scope: CoroutineScope,
        properties: Set<Property<*>>,
        retries: Int = 3,
        answer: (Set<Property<*>>) -> List<RawPropertyValues>
    ): PropertyValues = readProperties(
        replies,
        { request ->
            val asked = requested(request)
            requests += asked
            val frames = answer(asked)
            scope.launch {
                delay(REPLY_DELAY)
                frames.forEach { replies.emit(frame(it)) }
            }
        },
        properties,
        retries,
        REPLY_TIMEOUT
    )

    // `F7 B1 N ID1 … IDN CHK FD`
    private fun requested(request: ByteArray) = request.drop(3).take(request[2].toInt())
        .mapNotNull { Property.fromId(UInt.fromByte(it)) }
        .toSet()

    // `F8 B2 N ID1 V1… CHK FD`; parsing doesn't check the checksum.
    private fun frame(values: RawPropertyValues): ByteArray {
        val payload = values.flatMap { (property, value) -> listOf(property.id.toByte()) + value }
        return byteArrayOf(0xF8.toByte(), 0xB2.toByte(), payload.size.toByte()) +
            payload + byteArrayOf(0, 0xFD.toByte())
    }

    private fun zeros(properties: Set<Property<*>>) =
        properties.associateWith { property -> List(property.length) { 0.toByte() } }

    private fun value(byte: Int) = listOf(byte.toByte())

    private fun rawValues(vararg values: Pair<Property<*>, List<Byte>>) = mapOf(*values)
}
