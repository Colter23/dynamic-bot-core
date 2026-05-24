package top.colter.dynamic.core.repository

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

        assertFalse(PublisherCursorRepository.hasSeen(1, "d1"))
        PublisherCursorRepository.markSeen(1, "d1", 1L)
        PublisherCursorRepository.markSeen(1, "d2", 2L)
        PublisherCursorRepository.markSeen(1, "d1", 3L)

        assertTrue(PublisherCursorRepository.hasSeen(1, "d1"))
        assertTrue(PublisherCursorRepository.hasSeen(1, "d2"))

        val state = PublisherCursorRepository.findByPublisherId(1)
        assertNotNull(state)
        assertEquals("d1", state.lastSeenDynamicId)
        assertEquals(listOf("d1", "d2"), state.recentDynamicIds)
    }
}
