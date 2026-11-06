package dev.bashforgo.walkingpad.lib

/**
 * The outcome of a request on a [Connection]: [Received], or why not. Requests never throw for
 * these; they throw only for invalid arguments.
 */
public sealed interface Reply<out T> {
    /** The treadmill answered with [value]; for a request it doesn't answer, it was written. */
    public data class Received<out T>(val value: T) : Reply<T>

    /** Nothing was sent: the treadmill's status doesn't allow the request, as [message] says. */
    public data class NotSent(val message: String) : Reply<Nothing>

    /**
     * No answer came in time, the write failed or the answer lacked what was asked for. The
     * connection goes on; asking again may work.
     */
    public data object NoReply : Reply<Nothing>

    /** The connection ended before the request was written. Ask again on the next one. */
    public data object Disconnected : Reply<Nothing>
}

/**
 * [Reply.Received] with [transform] applied to its value; any other reply as it is. Like the other
 * [Reply] operations, an extension, not a member: only these can be inline, so their lambdas may
 * suspend where the caller can, as with the standard library's Result.
 */
public inline fun <T, R> Reply<T>.map(transform: (T) -> R): Reply<R> = then { value ->
    Reply.Received(transform(value))
}

/** [map], but [Reply.NoReply] where [transform] returns null. */
public inline fun <T, R : Any> Reply<T>.mapNotNull(transform: (T) -> R?): Reply<R> = then { value ->
    transform(value)?.let { transformed -> Reply.Received(transformed) } ?: Reply.NoReply
}

/** What [next] replies for the [Reply.Received] value; any other reply as it is, without [next]. */
public inline fun <T, R> Reply<T>.then(next: (T) -> Reply<R>): Reply<R> = when (this) {
    is Reply.Received -> next(value)
    is Reply.NotSent -> this
    Reply.NoReply -> Reply.NoReply
    Reply.Disconnected -> Reply.Disconnected
}
