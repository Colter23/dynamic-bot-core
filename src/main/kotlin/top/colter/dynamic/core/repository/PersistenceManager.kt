package top.colter.dynamic.core.repository

import java.io.File
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import top.colter.dynamic.core.table.DynamicFilterRuleTable
import top.colter.dynamic.core.table.MessageDeliveryTable
import top.colter.dynamic.core.table.PlatformDescriptorTable
import top.colter.dynamic.core.table.PublisherCursorTable
import top.colter.dynamic.core.table.PublisherLiveStatusTable
import top.colter.dynamic.core.table.PublisherTable
import top.colter.dynamic.core.table.SubscriberTable
import top.colter.dynamic.core.table.SubscriptionAtAllTypeTable
import top.colter.dynamic.core.table.SubscriptionTable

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
                SchemaUtils.createMissingTablesAndColumns(
                    PublisherTable,
                    PublisherLiveStatusTable,
                    SubscriberTable,
                    SubscriptionTable,
                    SubscriptionAtAllTypeTable,
                    PublisherCursorTable,
                    PlatformDescriptorTable,
                    DynamicFilterRuleTable,
                    MessageDeliveryTable,
                )
            }

            initialized = true
            currentPath = dbPath
        }
    }
}
