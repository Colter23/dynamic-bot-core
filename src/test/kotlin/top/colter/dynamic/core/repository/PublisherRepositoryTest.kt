package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherProfile
import top.colter.dynamic.core.data.PublisherType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PublisherRepositoryTest {
    @Test
    fun createAndFindAllShouldPersistCompletePublisher() {
        initDb("dynamic-bot-core-publisher-create-db")

        PublisherRepository.create(
            Publisher(
                id = 1,
                platformId = "bilibili",
                type = PublisherType.USER,
                externalId = "123456",
                name = "test-up",
                official = null,
                state = EntityState.ACTIVE,
                face = LazyImage("https://example.com/face.png"),
                header = null,
                pendant = null,
                createTime = 1L,
                createUser = 10001,
            )
        )

        val all = PublisherRepository.findAll()

        assertEquals(1, all.size)
        assertEquals("123456", all.first().externalId)
        assertEquals(PublisherType.USER, all.first().type)
    }

    @Test
    fun upsertProfileShouldPersistTypeAndClearNullableProfileFields() {
        initDb("dynamic-bot-core-publisher-upsert-db")

        val created = PublisherRepository.upsertProfile(
            PublisherProfile(
                platformId = "bilibili",
                externalId = "123456",
                type = PublisherType.USER,
                name = "test-up",
                official = "official.png",
                state = EntityState.ACTIVE,
                face = LazyImage("https://example.com/face.png"),
                header = LazyImage("https://example.com/header.png"),
                pendant = LazyImage("https://example.com/pendant.png"),
            )
        )
        val updated = PublisherRepository.upsertProfile(
            PublisherProfile(
                platformId = "bilibili",
                externalId = "123456",
                type = PublisherType.USER,
                name = "test-up-updated",
                official = null,
                state = EntityState.ACTIVE,
                face = LazyImage("https://example.com/face2.png"),
                header = null,
                pendant = null,
            )
        )
        val secondPlatform = PublisherRepository.upsertProfile(
            PublisherProfile(
                platformId = "x",
                externalId = "123456",
                type = PublisherType.USER,
                name = "x-up",
                state = EntityState.ACTIVE,
                face = LazyImage("https://example.com/x.png"),
            )
        )

        assertTrue(created.created)
        assertTrue(updated.updated)
        assertTrue(secondPlatform.created)
        assertEquals(created.value.id, updated.value.id)

        val found = PublisherRepository.findByPlatformAndExternalId("bilibili", "123456")
        assertNotNull(found)
        assertEquals("test-up-updated", found.name)
        assertEquals(PublisherType.USER, found.type)
        assertNull(found.official)
        assertNull(found.header)
        assertNull(found.pendant)
        assertNotNull(PublisherRepository.findByPlatformAndExternalId("x", "123456"))
    }

    private fun initDb(prefix: String) {
        val tempDir = createTempDirectory(prefix).toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)
    }
}
