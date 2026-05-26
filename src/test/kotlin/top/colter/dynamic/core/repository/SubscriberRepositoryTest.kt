package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.SubscriberType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SubscriberRepositoryTest {

    @Test
    fun upsertShouldBeScopedByPlatformTypeAndTargetId() {
        initDb("dynamic-bot-core-subscriber-db")

        val created = SubscriberRepository.upsert(
            platformId = "onebot",
            targetId = "10001",
            name = "group-a",
            type = SubscriberType.GROUP,
        )
        val updated = SubscriberRepository.upsert(
            platformId = "onebot",
            targetId = "10001",
            name = "group-a-renamed",
            type = SubscriberType.GROUP,
        )
        val privateTargetWithSameId = SubscriberRepository.upsert(
            platformId = "onebot",
            targetId = "10001",
            name = "private-a",
            type = SubscriberType.USER,
        )

        assertTrue(created.created)
        assertTrue(updated.updated)
        assertTrue(privateTargetWithSameId.created)
        assertEquals(created.value.id, updated.value.id)
        assertEquals("group-a-renamed", SubscriberRepository.findById(created.value.id)?.name)
        assertNotNull(SubscriberRepository.findByPlatformAndTarget("onebot", SubscriberType.USER, "10001"))
    }

    @Test
    fun findAllShouldReturnPersistedSubscribers() {
        initDb("dynamic-bot-core-subscriber-find-all-db")

        SubscriberRepository.upsert(
            platformId = "onebot",
            targetId = "10001",
            name = "group-a",
            type = SubscriberType.GROUP,
        )
        SubscriberRepository.upsert(
            platformId = "discord",
            targetId = "20001",
            name = "channel-a",
            type = SubscriberType.CHANNEL,
        )

        val subscribers = SubscriberRepository.findAll()

        assertEquals(listOf("discord", "onebot"), subscribers.map { it.platformId }.sorted())
    }

    private fun initDb(prefix: String) {
        val tempDir = createTempDirectory(prefix).toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)
    }
}
