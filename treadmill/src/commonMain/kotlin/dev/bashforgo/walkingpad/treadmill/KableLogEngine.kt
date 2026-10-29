package dev.bashforgo.walkingpad.treadmill

import com.juul.kable.logs.LogEngine
import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.oshai.kotlinlogging.Level

/** Sends Kable's log messages to kotlin-logging, one logger per Kable tag. */
internal object KableLogEngine : LogEngine {
    override fun verbose(throwable: Throwable?, tag: String, message: String) =
        log(Level.TRACE, throwable, tag, message)

    override fun debug(throwable: Throwable?, tag: String, message: String) =
        log(Level.DEBUG, throwable, tag, message)

    override fun info(throwable: Throwable?, tag: String, message: String) =
        log(Level.INFO, throwable, tag, message)

    override fun warn(throwable: Throwable?, tag: String, message: String) =
        log(Level.WARN, throwable, tag, message)

    override fun error(throwable: Throwable?, tag: String, message: String) =
        log(Level.ERROR, throwable, tag, message)

    override fun assert(throwable: Throwable?, tag: String, message: String) =
        log(Level.ERROR, throwable, tag, message)

    private fun log(level: Level, throwable: Throwable?, tag: String, message: String) =
        KotlinLogging.logger(tag).at(level) {
            this.message = message
            cause = throwable
        }
}
