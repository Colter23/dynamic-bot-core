package top.colter.dynamic.core.repository

import java.io.File
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.migration.jdbc.MigrationUtils
import top.colter.dynamic.core.table.PublisherCursorTable
import top.colter.dynamic.core.table.PublisherPlatformTable
import top.colter.dynamic.core.table.PublisherTable
import top.colter.dynamic.core.table.PublisherTemplateTable
import top.colter.dynamic.core.table.SubscriberTable
import top.colter.dynamic.core.table.SubscribeTable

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
                deduplicatePlatformScopedData()
                val statements = MigrationUtils.statementsRequiredForDatabaseMigration(
                    PublisherTable,
                    SubscriberTable,
                    SubscribeTable,
                    PublisherCursorTable,
                    PublisherPlatformTable,
                    PublisherTemplateTable,
                )
                statements.forEach { statement -> exec(statement) }
            }

            initialized = true
            currentPath = dbPath
        }
    }

    private fun JdbcTransaction.deduplicatePlatformScopedData() {
        deduplicateEntityReferences(
            tableName = "publisher",
            referenceColumn = "pid",
        )
        deduplicateEntityReferences(
            tableName = "subscriber",
            referenceColumn = "sid",
        )
        deduplicateSubscribeRows()
        deduplicatePublisherTemplateRows()
    }

    private fun JdbcTransaction.deduplicateEntityReferences(tableName: String, referenceColumn: String) {
        if (!tableExists(tableName)) return
        val hasSubscribeTable = tableExists("subscribe")

        val duplicateGroups = exec(
            """
            SELECT MIN(id) AS keep_id, GROUP_CONCAT(id) AS ids
            FROM $tableName
            GROUP BY platform, user_id
            HAVING COUNT(*) > 1
            """.trimIndent()
        ) { resultSet ->
            buildList<Pair<Int, List<Int>>> {
                while (resultSet.next()) {
                    val keepId = resultSet.getInt("keep_id")
                    val ids = resultSet.getString("ids")
                        ?.split(",")
                        ?.mapNotNull { it.toIntOrNull() }
                        ?.distinct()
                        .orEmpty()
                    add(Pair(keepId, ids))
                }
            }
        }.orEmpty()

        duplicateGroups.forEach { (keepId, ids) ->
            val duplicateIds = ids.filter { it != keepId }
            if (duplicateIds.isEmpty()) return@forEach

            if (hasSubscribeTable) {
                exec(
                    """
                    UPDATE subscribe
                    SET $referenceColumn = '$keepId'
                    WHERE $referenceColumn IN (${duplicateIds.joinToString(",") { "'$it'" }})
                    """.trimIndent()
                )
            }
            if (tableName == "publisher" && tableExists("publisher_template")) {
                exec(
                    """
                    UPDATE publisher_template
                    SET pid = '$keepId'
                    WHERE pid IN (${duplicateIds.joinToString(",") { "'$it'" }})
                    """.trimIndent()
                )
            }
            exec("DELETE FROM $tableName WHERE id IN (${duplicateIds.joinToString(",")})")
        }
    }

    private fun JdbcTransaction.deduplicateSubscribeRows() {
        if (!tableExists("subscribe")) return
        exec(
            """
            DELETE FROM subscribe
            WHERE id NOT IN (
                SELECT MIN(id)
                FROM subscribe
                GROUP BY sid, pid
            )
            """.trimIndent()
        )
    }

    private fun JdbcTransaction.deduplicatePublisherTemplateRows() {
        if (!tableExists("publisher_template")) return
        exec(
            """
            DELETE FROM publisher_template
            WHERE id NOT IN (
                SELECT MIN(id)
                FROM publisher_template
                GROUP BY pid
            )
            """.trimIndent()
        )
    }

    private fun JdbcTransaction.tableExists(tableName: String): Boolean {
        return exec(
            """
            SELECT 1
            FROM sqlite_master
            WHERE type = 'table' AND name = '$tableName'
            LIMIT 1
            """.trimIndent()
        ) { resultSet ->
            resultSet.next()
        } == true
    }
}
