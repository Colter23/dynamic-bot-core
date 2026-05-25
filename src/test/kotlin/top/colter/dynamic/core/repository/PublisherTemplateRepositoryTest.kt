package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PublisherTemplateRepositoryTest {

    @Test
    fun shouldSetResolveAndRemovePublisherTemplateRule() {
        initDb("dynamic-bot-core-template-db")
        seedPublisher(1)

        assertTrue(PublisherTemplateRepository.setPublisherTemplate(1, "default"))
        assertEquals("default", PublisherTemplateRepository.findTemplateName(1, "bilibili", "video"))
        assertFalse(PublisherTemplateRepository.setPublisherTemplate(1, "default"))

        assertTrue(PublisherTemplateRepository.setPublisherTemplate(1, "bili-video"))
        assertEquals("bili-video", PublisherTemplateRepository.findTemplateName(1, "bilibili", "video"))
        assertEquals(listOf(PublisherTemplateBinding(1, "bili-video")), PublisherTemplateRepository.findPublisherBindings())

        assertTrue(PublisherTemplateRepository.removePublisherTemplate(1))
        assertNull(PublisherTemplateRepository.findTemplateName(1, "bilibili", "video"))
        assertFalse(PublisherTemplateRepository.removePublisherTemplate(1))
    }

    @Test
    fun platformRuleShouldFallbackWhenPublisherRuleIsMissing() {
        initDb("dynamic-bot-core-template-platform-db")
        seedPublisher(1)

        PublisherTemplateRepository.setPlatformTemplate("bilibili", "video", "video-template")

        assertEquals("video-template", PublisherTemplateRepository.findTemplateName(1, "bilibili", "video"))
        assertNull(PublisherTemplateRepository.findTemplateName(1, "bilibili", "image"))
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

    private fun initDb(prefix: String) {
        val tempDir = createTempDirectory(prefix).toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)
    }
}
