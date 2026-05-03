package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.migration.jdbc.MigrationUtils
import top.colter.dynamic.core.table.PublisherPlatformTable
import top.colter.dynamic.core.table.PublisherTable
import top.colter.dynamic.core.table.SubscriberTable
import top.colter.dynamic.core.table.SubscribeTable
import java.io.File

public object PersistenceManager {
    private const val DEFAULT_DB_PATH: String = "data/dynamic.db"

    @Volatile
    private var initialized: Boolean = false

    @Volatile
    private var currentPath: String? = null

    public fun init(dbPath: String = DEFAULT_DB_PATH) {
        if (initialized && currentPath == dbPath) return

        synchronized(this) {
            if (initialized && currentPath == dbPath) return

            val databaseFile = File(dbPath)
            databaseFile.parentFile?.mkdirs()

            val jdbcUrl = "jdbc:sqlite:${databaseFile.path}"
            Database.connect(url = jdbcUrl, driver = "org.sqlite.JDBC")
            transaction {
                val statements = MigrationUtils.statementsRequiredForDatabaseMigration(
                    PublisherTable,
                    SubscriberTable,
                    SubscribeTable,
                    PublisherPlatformTable,
                )
                statements.forEach { statement -> exec(statement) }
            }

            initialized = true
            currentPath = dbPath
        }
    }
}
