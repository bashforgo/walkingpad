package dev.bashforgo.walkingpad.app.history

import android.os.Looper
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import io.github.oshai.kotlinlogging.KotlinLogging
import io.github.oshai.kotlinlogging.Level
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlin.time.measureTimedValue

private val logger = KotlinLogging.logger {}

/**
 * A [SqlDriver] that wraps [driver], refuses every statement and transaction on the main thread
 * and logs each one's elapsed time at trace, or as a warning past [SLOW_THRESHOLD]
 * ([logByElapsed]). A query's elapsed time includes mapping its rows, and the first statement's or
 * transaction's opening and migrating the database. A transaction's elapsed time runs from its
 * start to its commit (a nested one's, to the outermost commit), so it holds its statements, the
 * work between them and the commit; a rolled-back one isn't logged. Synchronous, as the Android
 * driver's results are, so every elapsed time measured here is the statement's or transaction's
 * own.
 */
class TimedBackgroundSqlDriver(
    private val driver: SqlDriver,
    private val isOnMainThread: () -> Boolean = { Looper.getMainLooper().isCurrentThread },
) : SqlDriver by driver {
    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> {
        checkNotOnMainThread { "Statement on the main thread: ${oneLine(sql)}" }
        val (result, elapsed) = measureTimedValue {
            driver.executeQuery(identifier, sql, mapper, parameters, binders)
        }
        logByElapsed(elapsed) { "Statement, $elapsed: ${oneLine(sql)}" }
        return result
    }

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> {
        checkNotOnMainThread { "Statement on the main thread: ${oneLine(sql)}" }
        val (result, elapsed) = measureTimedValue {
            driver.execute(identifier, sql, parameters, binders)
        }
        logByElapsed(elapsed) { "Statement, $elapsed: ${oneLine(sql)}" }
        return result
    }

    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        checkNotOnMainThread { "Transaction on the main thread" }
        val start = TimeSource.Monotonic.markNow()
        val transaction = driver.newTransaction()
        transaction.value.afterCommit {
            val elapsed = start.elapsedNow()
            logByElapsed(elapsed) { "Transaction, $elapsed" }
        }
        return transaction
    }

    /**
     * Throws with [lazyMessage] on the main thread. Every statement and transaction checks before
     * it reaches the driver, which opens and migrates the database at the first one, so the
     * migrations never run on the main thread either.
     */
    private fun checkNotOnMainThread(lazyMessage: () -> String) {
        if (isOnMainThread()) error(lazyMessage())
    }
}

/** Logs [lazyMessage] at the level [logLevelOf] gives [elapsed]. */
private fun logByElapsed(elapsed: Duration, lazyMessage: () -> String) =
    logger.at(logLevelOf(elapsed)) { message = lazyMessage() }

/** Returns trace, or warning when [elapsed] is past [SLOW_THRESHOLD]. */
fun logLevelOf(elapsed: Duration): Level = if (elapsed > SLOW_THRESHOLD) Level.WARN else Level.TRACE

/**
 * The elapsed time past which a statement or transaction is logged as a warning: above that of
 * the full read of every workout. The Health Connect write's read of a long open workout's
 * snapshots passes it.
 */
val SLOW_THRESHOLD: Duration = 100.milliseconds

/** [sql] on one line, its indents and line breaks as single spaces. */
private fun oneLine(sql: String): String = sql.trim().replace(WHITESPACE, " ")

private val WHITESPACE = Regex("\\s+")
