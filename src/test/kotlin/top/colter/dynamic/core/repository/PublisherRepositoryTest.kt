package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
