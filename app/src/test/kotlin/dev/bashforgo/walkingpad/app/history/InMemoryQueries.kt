package dev.bashforgo.walkingpad.app.history

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import dev.bashforgo.walkingpad.app.history.HistoryDatabase
import dev.bashforgo.walkingpad.app.history.HistoryQueries
import java.util.Properties

/** A new, empty database, with foreign keys on as on the phone. */
internal fun inMemoryQueries(): HistoryQueries {
    val properties = Properties().apply { setProperty("foreign_keys", "true") }
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, properties)
    HistoryDatabase.Schema.create(driver)
    return historyDatabase(driver).historyQueries
}
