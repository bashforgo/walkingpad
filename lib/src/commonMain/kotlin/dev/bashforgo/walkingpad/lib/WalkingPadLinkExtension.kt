package dev.bashforgo.walkingpad.lib

import arrow.core.Either
import arrow.fx.coroutines.raceN
import arrow.resilience.Schedule
import arrow.resilience.ScheduleStep
import io.github.oshai.kotlinlogging.KotlinLogging
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.job
import kotlinx.coroutines.withContext

/**
 * The default silence timeout of [WalkingPad.link].
 */
public val WalkingPad.Companion.DEFAULT_SILENCE_TIMEOUT: Duration get() = 6.seconds

/** The default first delay of [WalkingPad.reconnectSchedule]. */
public val WalkingPad.Companion.DEFAULT_INITIAL_RECONNECT_DELAY: Duration get() = 1.seconds

/** The default longest delay of [WalkingPad.reconnectSchedule]. */
public val WalkingPad.Companion.DEFAULT_MAX_RECONNECT_DELAY: Duration get() = 30.seconds

/** The default time [WalkingPad.reconnectSchedule] keeps trying before it gives up. */
public val WalkingPad.Companion.DEFAULT_GIVE_UP_AFTER: Duration get() = 2.minutes

/**
 * A reconnect schedule for [WalkingPad.link]: exponential backoff from [initialDelay], doubling
 * with each failure in a row, at most [maxDelay]. It is done when the next attempt would start
 * more than [giveUpAfter] after the first failure.
 */
public fun WalkingPad.Companion.reconnectSchedule(
    initialDelay: Duration = DEFAULT_INITIAL_RECONNECT_DELAY,
    maxDelay: Duration = DEFAULT_MAX_RECONNECT_DELAY,
    giveUpAfter: Duration = DEFAULT_GIVE_UP_AFTER
): Schedule<Throwable, Duration> =
    reconnectSchedule(initialDelay, maxDelay, giveUpAfter, TimeSource.Monotonic)

/** [WalkingPad.reconnectSchedule] on the clock of [timeSource]. */
internal fun reconnectSchedule(
    initialDelay: Duration,
    maxDelay: Duration,
    giveUpAfter: Duration,
    timeSource: TimeSource
): Schedule<Throwable, Duration> {
    require(initialDelay.isPositive()) { "Initial delay must be positive: $initialDelay" }
    require(maxDelay >= initialDelay) { "Max delay $maxDelay is below the initial $initialDelay" }
    return Schedule.exponential<Throwable>(initialDelay)
        .mapDecision { decision ->
            // Schedule.delayed would cap only the first delay; mapDecision applies to every step.
            decision.delayed { _, delay -> minOf(delay, maxDelay) }
        }
        .giveUpAfter(giveUpAfter, timeSource)
}

// Done once the next delay would end more than [duration] after the first step.
private fun <Input, Output> Schedule<Input, Output>.giveUpAfter(
    duration: Duration,
    timeSource: TimeSource
): Schedule<Input, Output> = Schedule { input ->
    val since = timeSource.markNow()
    mapDecision { decision ->
        if (decision is Schedule.Decision.Continue &&
            since.elapsedNow() + decision.delay > duration
        ) {
            Schedule.Decision.Done(decision.output)
        } else {
            decision
        }
    }(input)
}

/**
 * Keeps this WalkingPad connected while collected, and emits the state of the link:
 * [Link.Connecting], then [Link.Up] with a new [Connection] each time it connects. When
 * connecting fails, the link drops, or requests get no reply for [silenceTimeout] (a link can
 * die silently: writes go out, nothing comes back), it disconnects, emits [Link.Down] and
 * connects again after the delay [reconnectSchedule] gives for the cause. The schedule starts
 * over after each [Link.Up]. When it is done, the flow fails with an [IllegalStateException]
 * whose cause is the last failure; the default gives up after [WalkingPad.DEFAULT_GIVE_UP_AFTER].
 * Silence shows only while requests go out, e.g. while [status] is collected.
 *
 * It sends nothing itself. In particular it never asks for [deviceInfo], which would end a
 * stopped workout, so a workout goes on across reconnects. Requests on an ended [Connection] fail
 * and are never sent again on the next one.
 *
 * Cancel the collection to disconnect. Collect it once, and don't use [withConnection] meanwhile.
 *
 * ```
 * walkingPad.link()
 *     .filterIsInstance<Link.Up>()
 *     .flatMapLatest { up -> up.connection.status() }
 * ```
 */
public fun WalkingPad.link(
    silenceTimeout: Duration = WalkingPad.DEFAULT_SILENCE_TIMEOUT,
    reconnectSchedule: Schedule<Throwable, *> = WalkingPad.reconnectSchedule()
): Flow<Link> {
    require(silenceTimeout.isPositive()) { "Silence timeout must be positive: $silenceTimeout" }
    return flow {
        try {
            keepUp(this@link, silenceTimeout, reconnectSchedule, reconnectSchedule.step, 0)
        } finally {
            withContext(NonCancellable) { disconnect() }
        }
    }
}

private val logger = KotlinLogging.logger {}

private tailrec suspend fun FlowCollector<Link>.keepUp(
    walkingPad: WalkingPad,
    silenceTimeout: Duration,
    reconnectSchedule: Schedule<Throwable, *>,
    reconnectStep: ScheduleStep<Throwable, *>,
    numberOfFailures: Int
): Nothing {
    emit(Link.Connecting)
    val connected = Either.catch { walkingPad.connect() }
    val cause = connected.fold(
        ifLeft = { cause -> cause },
        ifRight = { connection ->
            logger.info { "Link up" }
            emit(Link.Up(connection))
            connection.awaitEnd(silenceTimeout)
        }
    )
    walkingPad.disconnect()
    // After an Up, the schedule and the count start over.
    val step = connected.fold(ifLeft = { reconnectStep }, ifRight = { reconnectSchedule.step })
    when (val decision = step(cause)) {
        is Schedule.Decision.Done -> throw IllegalStateException("Gave up reconnecting", cause)

        is Schedule.Decision.Continue -> {
            val down = Link.Down(
                cause,
                connected.fold(ifLeft = { numberOfFailures + 1 }, ifRight = { 1 }),
                decision.delay
            )
            logger.warn {
                "Link down: ${cause.message}; reconnecting in ${down.retryIn} " +
                    "(${down.numberOfFailures} failures in a row)"
            }
            emit(down)
            delay(down.retryIn)
            keepUp(
                walkingPad,
                silenceTimeout,
                reconnectSchedule,
                decision.step,
                down.numberOfFailures
            )
        }
    }
}

// Returns why the connection ended: it dropped, or went silent.
// The empty context keeps the race on the caller's dispatcher; without one, raceN moves to
// Dispatchers.Default.
private suspend fun Connection.awaitEnd(silenceTimeout: Duration): Throwable = raceN(
    EmptyCoroutineContext,
    { scope.coroutineContext.job.join() },
    { silence(silenceTimeout).first() }
).fold(
    ifLeft = { IllegalStateException("Connection lost") },
    ifRight = { IllegalStateException("No reply for $silenceTimeout") }
)

// Emits once a request written since the last reply has had none for [timeout].
@OptIn(FlowPreview::class)
private fun Connection.silence(timeout: Duration): Flow<Unit> =
    merge(transmitter.writes.map { true }, listener.replies.map { false })
        .distinctUntilChanged()
        .debounce(timeout)
        .filter { awaitingReply -> awaitingReply }
        .map {}
