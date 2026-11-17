@file:OptIn(TestOnly::class)

package dev.bashforgo.walkingpad.lib

import dev.bashforgo.walkingpad.lib.frames.PROPERTY_VALUES_COMMAND_BYTE
import dev.bashforgo.walkingpad.lib.frames.Request
import dev.bashforgo.walkingpad.lib.testing.TestOnly
import dev.bashforgo.walkingpad.lib.testing.propertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.rawPropertyValuesOf
import dev.bashforgo.walkingpad.lib.testing.value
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
private val NOTIFICATION_DELAY = 200.milliseconds

/** Virtual time can only be read through experimental test APIs. */
@OptIn(ExperimentalCoroutinesApi::class)
class PropertiesReadTest {
    private val handrail = Property.HANDRAIL to value(0x00)
    private val maximumSpeed = Property.MAXIMUM_SPEED to value(0x78)
    private val initial = Property.INITIAL to value(0x04)
    private val mode = Property.MODE to value(0x01)
    private val wanted: Set<Property<*>> =
        setOf(Property.HANDRAIL, Property.MAXIMUM_SPEED, Property.INITIAL)

    private val frames = MutableSharedFlow<IndexedValue<ByteArray>>()
    private var numberOfFrames = 0

    /** Property values for some earlier request, received just before the first write. */
    private var earlier: RawPropertyValues? = null
    private val requests = mutableListOf<Set<Property<*>>>()

    @Test
    fun `ends as soon as all are in`() = runTest {
        assertEquals(
            NOTIFICATION_DELAY,
            testTimeSource.measureTime {
                val all = rawPropertyValuesOf(handrail, maximumSpeed, initial)
                assertEquals(
                    Reply.Received(PropertyValues.fromRawPropertyValues(all)),
                    read(backgroundScope, wanted) { listOf(all) },
                )
            },
        )
        assertEquals(listOf(wanted), requests)
    }

    @Test
    fun `merges property values split over frames and drops others`() = runTest {
        assertEquals(
            Reply.Received(propertyValuesOf(handrail, maximumSpeed, initial)),
            read(backgroundScope, wanted) {
                listOf(
                    rawPropertyValuesOf(handrail, mode),
                    rawPropertyValuesOf(maximumSpeed),
                    rawPropertyValuesOf(initial),
                )
            },
        )
    }

    @Test
    fun `asks again for the missing ones`() = runTest {
        assertEquals(
            Reply.Received(propertyValuesOf(handrail, maximumSpeed, initial)),
            read(backgroundScope, wanted) {
                val isFirstRequest = requests.size == 1
                listOf(
                    if (isFirstRequest) {
                        rawPropertyValuesOf(
                            handrail,
                            maximumSpeed,
                        )
                    } else {
                        rawPropertyValuesOf(initial)
                    },
                )
            },
        )
        assertEquals(listOf(wanted, setOf<Property<*>>(Property.INITIAL)), requests)
    }

    @Test
    fun `gives up after the retries`() = runTest {
        assertEquals(
            3 * REPLY_TIMEOUT,
            testTimeSource.measureTime {
                assertEquals(
                    Reply.Received(propertyValuesOf(handrail, maximumSpeed)),
                    read(backgroundScope, wanted, numberOfRetries = 2) {
                        listOf(rawPropertyValuesOf(handrail, maximumSpeed))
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
    fun `splits into requests that fit`() = runTest {
        val all = Property.entries.toSet()
        val values = read(backgroundScope, all) { asked -> listOf(zeros(asked)) }
        assertEquals(all, assertIs<Reply.Received<PropertyValues>>(values).value.properties)
        assertEquals(listOf(15, 15), requests.map { request -> request.size })
    }

    @Test
    fun `ignores a frame from before its request`() = runTest {
        val all = rawPropertyValuesOf(handrail, maximumSpeed, initial)
        earlier = zeros(wanted)

        assertEquals(
            Reply.Received(PropertyValues.fromRawPropertyValues(all)),
            read(backgroundScope, wanted) { listOf(all) },
        )
    }

    @Test
    fun `is NoReply when nothing replies`() = runTest {
        assertEquals(Reply.NoReply, read(backgroundScope, wanted) { emptyList() })
    }

    @Test
    fun `stops at once when the connection ends`() = runTest {
        val all = Property.entries.toSet()

        assertEquals(
            Reply.Disconnected,
            read(backgroundScope, all, written = Reply.Disconnected) { emptyList() },
        )
        assertEquals(1, requests.size)
    }

    /**
     * A fake treadmill: sends a frame per [rawPropertyValuesFor] entry for each request,
     * NOTIFICATION_DELAY later. Each request is [written]; the first comes after the [earlier]
     * values.
     */
    private suspend fun read(
        scope: CoroutineScope,
        properties: Set<Property<*>>,
        numberOfRetries: Int = 3,
        written: Reply<Unit> = Reply.Received(Unit),
        rawPropertyValuesFor: (Set<Property<*>>) -> List<RawPropertyValues>,
    ): Reply<PropertyValues> = readProperties(
        frames,
        { request ->
            earlier?.takeIf { requests.isEmpty() }?.let { values -> emit(values) }
            val asked = requested(request)
            requests += asked
            val rawPropertyValues = rawPropertyValuesFor(asked)
            scope.launch {
                delay(NOTIFICATION_DELAY)
                rawPropertyValues.forEach { values -> emit(values) }
            }
            written.map { numberOfFrames }
        },
        properties,
        numberOfRetries,
        REPLY_TIMEOUT,
    )

    private suspend fun emit(values: RawPropertyValues) {
        frames.emit(IndexedValue(numberOfFrames++, frame(values)))
    }

    /** `F7 B1 N ID1 … IDN CHK FD` */
    private fun requested(request: Request) = request.frame.drop(3).take(request.frame[2].toInt())
        .mapNotNull(Property.Companion::fromId)
        .toSet()

    /** `F8 B2 N ID1 V1… CHK FD`; parsing doesn't check the checksum. */
    private fun frame(values: RawPropertyValues): ByteArray {
        val payload = values.flatMap { (property, value) -> listOf(property.id) + value }
        return byteArrayOf(0xF8.toByte(), PROPERTY_VALUES_COMMAND_BYTE, payload.size.toByte()) +
            payload + byteArrayOf(0, 0xFD.toByte())
    }

    private fun zeros(properties: Set<Property<*>>) =
        properties.associateWith { property -> List(property.length) { 0.toByte() } }

    private fun value(byte: Int) = listOf(byte.toByte())
}
