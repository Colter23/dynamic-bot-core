package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.SubscriberType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SubscriberRepositoryTest {

    @Test
    fun upsertShouldBeScopedByPlatformAndUserId() {
        val tempDir = createTempDirectory("dynamic-bot-core-subscriber-db").toFile()
        val dbPath = tempDir.resolve("test.db").path
        PersistenceManager.init(dbPath)

        val created = SubscriberRepository.upsert(
            platform = "onebot",
            userId = "10001",
            name = "group-a",
            type = SubscriberType.GROUP,
        )
        val updated = SubscriberRepository.upsert(
            platform = "onebot",
            userId = "10001",
            name = "group-a-renamed",
            type = SubscriberType.GROUP,
        )
        val secondPlatform = SubscriberRepository.upsert(
            platform = "discord",
            userId = "10001",
            name = "channel-a",
            type = SubscriberType.CHANNEL,
        )

        assertTrue(created.created)
        assertTrue(updated.updated)
        assertTrue(secondPlatform.created)
        assertEquals(created.value.id, updated.value.id)
        assertEquals("group-a-renamed", SubscriberRepository.findById(created.value.id)?.name)
        assertNotNull(SubscriberRepository.findByPlatformAndUserId("discord", "10001"))
    }
}
