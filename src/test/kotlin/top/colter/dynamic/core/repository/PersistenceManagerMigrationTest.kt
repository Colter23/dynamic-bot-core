package top.colter.dynamic.core.repository

import java.sql.DriverManager
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import top.colter.dynamic.core.table.PublisherTemplateTable
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class PersistenceManagerMigrationTest {

    @Test
    fun initShouldDeduplicatePlatformScopedRecordsBeforeAddingUniqueIndexes() {
        val tempDir = createTempDirectory("dynamic-bot-core-migration-db").toFile()
        val dbPath = tempDir.resolve("legacy.db").path
        val jdbcUrl = "jdbc:sqlite:$dbPath"

        DriverManager.getConnection(jdbcUrl).use { connection ->
            connection.createStatement().use { statement ->
                statement.executeUpdate(
                    """
                    CREATE TABLE publisher (
                        id INTEGER PRIMARY KEY,
                        platform VARCHAR(50) NOT NULL,
                        user_id VARCHAR(100) NOT NULL,
                        name VARCHAR(255) NOT NULL,
                        official VARCHAR(255),
                        state INTEGER NOT NULL DEFAULT 1,
                        subscribe_num INTEGER NOT NULL DEFAULT 0,
                        face VARCHAR(255) NOT NULL,
                        header VARCHAR(255),
                        pendant VARCHAR(255),
                        create_time TEXT NOT NULL,
                        create_user INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                statement.executeUpdate(
                    """
                    CREATE TABLE subscriber (
                        id INTEGER PRIMARY KEY,
                        type VARCHAR(10) NOT NULL DEFAULT 'OTHER',
                        platform VARCHAR(50) NOT NULL,
                        user_id VARCHAR(100) NOT NULL,
                        name VARCHAR(255) NOT NULL,
                        state INTEGER NOT NULL DEFAULT 1,
                        create_time TEXT NOT NULL,
                        create_user INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                statement.executeUpdate(
                    """
                    CREATE TABLE subscribe (
                        id INTEGER PRIMARY KEY,
                        sid VARCHAR(50) NOT NULL,
                        pid VARCHAR(50) NOT NULL
                    )
                    """.trimIndent()
                )

                statement.executeUpdate(
                    "INSERT INTO publisher VALUES (1, 'bilibili', '123', 'up-a', NULL, 1, 0, 'https://example.com/a.png', NULL, NULL, '1970-01-01 00:00:00', 1)"
                )
                statement.executeUpdate(
                    "INSERT INTO publisher VALUES (2, 'bilibili', '123', 'up-a-duplicate', NULL, 1, 0, 'https://example.com/b.png', NULL, NULL, '1970-01-01 00:00:00', 1)"
                )
                statement.executeUpdate(
                    "INSERT INTO subscriber VALUES (10, 'GROUP', 'onebot', '999', 'group-a', 1, '1970-01-01 00:00:00', 1)"
                )
                statement.executeUpdate(
                    "INSERT INTO subscriber VALUES (11, 'GROUP', 'onebot', '999', 'group-a-duplicate', 1, '1970-01-01 00:00:00', 1)"
                )
                statement.executeUpdate("INSERT INTO subscribe VALUES (100, '10', '2')")
                statement.executeUpdate("INSERT INTO subscribe VALUES (101, '11', '1')")
            }
        }

        PersistenceManager.init(dbPath)

        val publisher = PublisherRepository.findByPlatformAndUserId("bilibili", "123")
        val subscriber = SubscriberRepository.findByPlatformAndUserId("onebot", "999")
        val subscribePairs = SubscribeRepository.findPublisherIdsBySubscriberId(subscriber!!.id.toString())

        assertNotNull(publisher)
        assertNotNull(subscriber)
        assertEquals(listOf(publisher.id.toString()), subscribePairs)
        assertEquals(1, PublisherRepository.findAll().count { it.platform == "bilibili" && it.userId == "123" })
        assertEquals(1, SubscriberRepository.findByIds(listOf(subscriber.id)).size)
    }

    @Test
    fun initShouldCreatePublisherTemplateTable() {
        val tempDir = createTempDirectory("dynamic-bot-core-publisher-template-migration-db").toFile()
        val dbPath = tempDir.resolve("test.db").path

        PersistenceManager.init(dbPath)

        val count = transaction { PublisherTemplateTable.selectAll().count() }
        assertEquals(0L, count)
    }
}
