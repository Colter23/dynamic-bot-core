package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class PublisherCursorRepositoryTest {

    @Test
    fun shouldPersistAndDeduplicate() {
        val tempDir = createTempDirectory("publisher-cursor-test").toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)
        seedPublisher(1)

        assertFalse(PublisherCursorRepository.hasSeen(1, "d,1"))
        PublisherCursorRepository.markSeen(1, "d,1", 1L)
        PublisherCursorRepository.markSeen(1, "d2", 2L)
        PublisherCursorRepository.markSeen(1, "d,1", 3L)

        assertTrue(PublisherCursorRepository.hasSeen(1, "d,1"))
        assertTrue(PublisherCursorRepository.hasSeen(1, "d2"))

        val state = PublisherCursorRepository.findByPublisherId(1)
        assertNotNull(state)
        assertEquals("d,1", state.lastSeenDynamicId)
        assertEquals(listOf("d,1", "d2"), state.recentDynamicIds)
    }

    @Test
    fun shouldCreateBaselineOnlyWhenCursorIsMissing() {
        val tempDir = createTempDirectory("publisher-cursor-baseline-test").toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)
        seedPublisher(1)

        val baseline = PublisherCursorRepository.ensureBaseline(1, 100L)
        assertEquals(100L, baseline.lastSeenAt)
        assertTrue(PublisherCursorRepository.hasSeen(1, "__baseline__100"))

        val existing = PublisherCursorRepository.ensureBaseline(1, 200L)
        assertEquals(baseline, existing)
        assertEquals(100L, PublisherCursorRepository.findByPublisherId(1)?.lastSeenAt)
    }

    private fun seedPublisher(id: Int) {
        PublisherRepository.create(
            Publisher(
                id = id,
                platformId = "bilibili",
                type = PublisherType.USER,
                externalId = "123",
                name = "demo",
                state = EntityState.ACTIVE,
                face = LazyImage("https://example.com/face.png"),
                createTime = 1L,
                createUser = 1,
            )
        )
    }
}
