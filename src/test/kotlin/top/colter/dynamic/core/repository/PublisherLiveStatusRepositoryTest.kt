package top.colter.dynamic.core.repository

import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.LiveStatus
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherLiveStatus
import top.colter.dynamic.core.data.PublisherType

class PublisherLiveStatusRepositoryTest {
    @Test
    fun shouldPersistAndUpdateLiveStatusByPublisher() {
        val tempDir = createTempDirectory("dynamic-bot-core-live-status-db").toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)
        PublisherRepository.create(
            Publisher(
                id = 1,
                platformId = "bilibili",
                type = PublisherType.USER,
                externalId = "123",
                name = "demo",
                face = LazyImage("https://example.com/face.png"),
                createTime = 1,
                createUser = 1,
            )
        )

        PublisherLiveStatusRepository.upsert(
            PublisherLiveStatus(
                publisherId = 1,
                roomId = "456",
                status = LiveStatus.CLOSE,
                title = "room",
                cover = LazyImage("https://example.com/cover.png"),
                area = "games",
                startedAtEpochSeconds = null,
                lastObservedAtEpochSeconds = 100,
            )
        )
        PublisherLiveStatusRepository.upsert(
            PublisherLiveStatus(
                publisherId = 1,
                roomId = "456",
                status = LiveStatus.OPEN,
                title = "now live",
                cover = LazyImage("https://example.com/live.png"),
                area = "chat",
                startedAtEpochSeconds = 120,
                lastObservedAtEpochSeconds = 121,
            )
        )

        val status = PublisherLiveStatusRepository.findByPublisherId(1)
        requireNotNull(status)
        assertEquals(LiveStatus.OPEN, status.status)
        assertEquals("now live", status.title)
        assertEquals("https://example.com/live.png", status.cover?.uri)
        assertEquals(120, status.startedAtEpochSeconds)
        assertEquals(1, PublisherLiveStatusRepository.findAll().size)
    }
}
