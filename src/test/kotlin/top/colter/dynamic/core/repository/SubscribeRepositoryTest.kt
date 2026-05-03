package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.table.SubscriberTable
import top.colter.dynamic.core.table.SubscribeTable
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SubscribeRepositoryTest {

    @Test
    fun shouldFindSubscriberIdsAndFilterByPlatform() {
        val tempDir = createTempDirectory("dynamic-bot-core-subscribe-db").toFile()
        val dbPath = tempDir.resolve("test.db").path
        PersistenceManager.init(dbPath)

        PublisherRepository.create(
            Publisher(
                id = 1,
                platform = "bilibili",
                userId = "10001",
                name = "bili-up",
                state = 1,
                subscribeNum = 2,
                face = LazyImage("https://example.com/u1.png"),
                createTime = 1L,
                createUser = 1,
            )
        )
        PublisherRepository.create(
            Publisher(
                id = 2,
                platform = "x",
                userId = "20001",
                name = "x-user",
                state = 1,
                subscribeNum = 1,
                face = LazyImage("https://example.com/u2.png"),
                createTime = 1L,
                createUser = 1,
            )
        )
        transaction {
            SubscriberTable.insert {
                it[id] = 11
                it[platform] = "onebot"
                it[userId] = "group-1"
                it[name] = "group-1"
                it[state] = 1
                it[createUser] = 1
            }
            SubscriberTable.insert {
                it[id] = 12
                it[platform] = "discord"
                it[userId] = "channel-1"
                it[name] = "channel-1"
                it[state] = 1
                it[createUser] = 1
            }
            SubscribeTable.insert {
                it[sid] = "11"
                it[pid] = "1"
            }
            SubscribeTable.insert {
                it[sid] = "12"
                it[pid] = "1"
            }
        }

        val subscriberIds = SubscribeRepository.findSubscriberIdsByPublisherId("1")
        val subscribers = SubscribeRepository.findSubscribersByPublisherId("1")
        val bilibiliPublishers = SubscribeRepository.findActivePublishersByPlatform("bilibili")
        val xPublishers = SubscribeRepository.findActivePublishersByPlatform("x")

        assertEquals(listOf(11, 12), subscriberIds.sorted())
        assertEquals(2, subscribers.size)
        assertEquals("bilibili", bilibiliPublishers.single().platform)
        assertEquals(1, xPublishers.size)
    }

    @Test
    fun shouldReturnEmptyWhenNoSubscribe() {
        val tempDir = createTempDirectory("dynamic-bot-core-subscribe-empty-db").toFile()
        val dbPath = tempDir.resolve("test.db").path
        PersistenceManager.init(dbPath)

        val ids = SubscribeRepository.findSubscriberIdsByPublisherId("999")
        val subscribers = SubscribeRepository.findSubscribersByPublisherId("999")

        assertTrue(ids.isEmpty())
        assertTrue(subscribers.isEmpty())
    }
}
