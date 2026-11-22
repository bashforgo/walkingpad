package dev.bashforgo.walkingpad.app.history

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.bashforgo.walkingpad.app.history.database.HistoryDatabase
import dev.bashforgo.walkingpad.app.history.database.HistoryQueries
import java.util.Properties

/**
 * Creates a new, empty database, with foreign keys on as on the phone, behind the phone's driver
 * wrapper, whose statements and transactions run on the main thread when [isOnMainThread].
 */
fun inMemoryQueries(isOnMainThread: Boolean = false): HistoryQueries {
    val properties = Properties().apply { setProperty("foreign_keys", "true") }
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, properties)
    HistoryDatabase.Schema.create(driver)
    return historyDatabase(TimedBackgroundSqlDriver(driver) { isOnMainThread }).historyQueries
}
