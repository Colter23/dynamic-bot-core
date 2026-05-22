package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import top.colter.dynamic.core.table.PublisherTemplateTable
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PublisherTemplateRepositoryTest {

    @Test
    fun shouldSetUpdateFindAndRemoveTemplateBinding() {
        initDb("publisher-template-crud")

        assertTrue(PublisherTemplateRepository.setTemplate("1", "default"))
        assertEquals("default", PublisherTemplateRepository.findTemplateNameByPublisherId("1"))
        assertFalse(PublisherTemplateRepository.setTemplate("1", "default"))

        assertTrue(PublisherTemplateRepository.setTemplate("1", "bili-video"))
        assertEquals("bili-video", PublisherTemplateRepository.findTemplateNameByPublisherId("1"))
        assertEquals(listOf(PublisherTemplateBinding("1", "bili-video")), PublisherTemplateRepository.findAll())

        assertTrue(PublisherTemplateRepository.removeTemplate("1"))
        assertNull(PublisherTemplateRepository.findTemplateNameByPublisherId("1"))
        assertFalse(PublisherTemplateRepository.removeTemplate("1"))
    }

    @Test
    fun shouldKeepSingleRowForRepeatedSet() {
        initDb("publisher-template-single-row")

        PublisherTemplateRepository.setTemplate("1", "default")
        PublisherTemplateRepository.setTemplate("1", "bili-video")

        val count = transaction { PublisherTemplateTable.selectAll().count() }
        assertEquals(1L, count)
    }

    private fun initDb(suffix: String) {
        val tempDir = createTempDirectory("dynamic-bot-core-$suffix").toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)
    }
}
