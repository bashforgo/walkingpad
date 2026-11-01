package dev.bashforgo.walkingpad.cli

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.filter.ThresholdFilter
import org.slf4j.LoggerFactory

/** Logs to stderr from [level] up, in place of the level `logback.xml` set. */
internal fun logToStderrFrom(level: Level) {
    val root = LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME) as Logger
    root.getAppender("STDERR")
        .copyOfAttachedFiltersList
        .filterIsInstance<ThresholdFilter>()
        .single()
        .setLevel(level.levelStr)
}
