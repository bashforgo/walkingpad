package dev.bashforgo.walkingpad.cli

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import dev.bashforgo.walkingpad.lib.Connection
import dev.bashforgo.walkingpad.lib.Property
import dev.bashforgo.walkingpad.lib.Reply
import dev.bashforgo.walkingpad.lib.WritableProperty
import dev.bashforgo.walkingpad.lib.unchecked.setProperty
import dev.bashforgo.walkingpad.lib.unchecked.unchecked

internal class SetPropertyCommand : ConnectedCommand("set-property") {
    override fun help(context: Context) =
        "Connect to a WalkingPad, set the given properties one by one, read each back and " +
            "disconnect. Unchecked speeds: only the frame limits them (0 to 25.5 km/h)."

    private val maxSpeed by maxSpeed()
    private val maxWalkingSpeed by maxWalkingSpeed()
    private val startupSpeed by startupSpeed()
    private val startupType by startupType()
    private val sensitivity by sensitivity()
    private val panel by panel()
    private val unitSystem by unitSystem()
    private val childLock by childLock()
    private val noLoadStop by noLoadStop()

    override suspend fun run(connection: Connection) {
        suspend fun <T> set(property: WritableProperty<T>, value: T?) {
            if (value == null) return
            val reported = try {
                connection.unchecked.setProperty(property, value)
            } catch (cause: IllegalArgumentException) {
                throw CliktError(cause.message, cause)
            }
            val text = if (reported == Reply.NoReply) "not reported" else reported.orFail()
            echo("$property = $text")
        }
        set(Property.MAX_SPEED, maxSpeed)
        set(Property.MAX_WALKING_SPEED, maxWalkingSpeed)
        set(Property.STARTUP_SPEED, startupSpeed)
        set(Property.STARTUP_TYPE, startupType)
        set(Property.SENSITIVITY, sensitivity)
        set(Property.PANEL, panel?.toSet())
        set(Property.UNIT_SYSTEM, unitSystem)
        set(Property.CHILD_LOCK, childLock)
        set(Property.NO_LOAD_STOP, noLoadStop)
    }
}
