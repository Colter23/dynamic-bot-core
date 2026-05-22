package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherProfile
import top.colter.dynamic.core.data.PublisherType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PublisherRepositoryTest {
    @Test
    fun findAllAndFindShouldRunInsideTransaction() {
        val tempDir = createTempDirectory("dynamic-bot-core-db").toFile()
        val dbPath = tempDir.resolve("test.db").path
        PersistenceManager.init(dbPath)

        PublisherRepository.create(
            Publisher(
                id = 1,
                platform = "bilibili",
                userId = "123456",
                name = "test-up",
                official = null,
                state = 1,
                face = LazyImage("https://example.com/face.png"),
                header = null,
                pendant = null,
                createTime = 1L,
                createUser = 10001,
            )
        )

        val all = PublisherRepository.findAll()
        val subscribed = PublisherRepository.find()

        assertEquals(1, all.size)
        assertEquals("123456", all.first().userId)
        assertTrue(subscribed.isEmpty())
    }

    @Test
    fun upsertShouldBeScopedByPlatformAndUserId() {
        val tempDir = createTempDirectory("dynamic-bot-core-publisher-upsert-db").toFile()
        val dbPath = tempDir.resolve("test.db").path
        PersistenceManager.init(dbPath)

        val created = PublisherRepository.upsert(
            PublisherProfile(
                platform = "bilibili",
                userId = "123456",
                type = PublisherType.USER,
                name = "test-up",
                state = 1,
                face = LazyImage("https://example.com/face.png"),
            )
        )
        val updated = PublisherRepository.upsert(
            PublisherProfile(
                platform = "bilibili",
                userId = "123456",
                type = PublisherType.USER,
                name = "test-up-updated",
                state = 1,
                face = LazyImage("https://example.com/face2.png"),
            )
        )
        val secondPlatform = PublisherRepository.upsert(
            PublisherProfile(
                platform = "x",
                userId = "123456",
                type = PublisherType.USER,
                name = "x-up",
                state = 1,
                face = LazyImage("https://example.com/x.png"),
            )
        )

        assertTrue(created.created)
        assertTrue(updated.updated)
        assertTrue(secondPlatform.created)
        assertEquals(created.value.id, updated.value.id)
        assertEquals("test-up-updated", PublisherRepository.findByPlatformAndUserId("bilibili", "123456")?.name)
        assertNotNull(PublisherRepository.findByPlatformAndUserId("x", "123456"))
    }
}
