package top.colter.dynamic.core.plugin

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import top.colter.dynamic.core.data.coreJson
import top.colter.dynamic.core.data.DynamicPayload
import top.colter.dynamic.core.data.MediaKind
import top.colter.dynamic.core.data.MediaRef
import top.colter.dynamic.core.data.PlatformId
import top.colter.dynamic.core.data.PublisherInfo
import top.colter.dynamic.core.data.PublisherKey
import top.colter.dynamic.core.data.SourcePayload
import top.colter.dynamic.core.data.SourceUpdate
import top.colter.dynamic.core.data.UpdateKey
import top.colter.dynamic.core.link.LinkPreview
import top.colter.dynamic.core.link.LinkResolution
import top.colter.dynamic.core.link.LinkVideoResource
import top.colter.dynamic.core.link.ParsedLink

class MessageTemplateProviderTest {
    @Test
    fun `validates purpose type and extra field descriptors`() {
        assertTrue(TemplatePurposes.isValidId("link_parsing"))
        assertTrue(TemplatePurposes.isBuiltin(TemplatePurposes.SUBSCRIPTION))
        assertTrue(!TemplatePurposes.isValidId("discount_alert"))
        assertTrue(TemplateTypes.isValidId("game"))
        assertTrue(!TemplateTypes.isValidId("Bad Type"))
        assertTrue(!TemplatePurposes.isValidId("UPPER"))

        assertFailsWith<IllegalArgumentException> {
            MessageTemplateFieldDescriptor(key = "draw", label = "重复内置字段")
        }
        val slot = MessageTemplateSlotDescriptor(
            purpose = TemplatePurposes.SUBSCRIPTION,
            type = "discount_alert",
            label = "折扣提醒",
            allowMentionAll = false,
            defaultTemplate = "{draw}",
            fields = listOf("draw", "title", "link"),
            extraFields = listOf(
                MessageTemplateFieldDescriptor(
                    key = "score",
                    label = "评分",
                    group = MessageTemplateFieldGroup.STATS,
                    sampleValue = "9.6分",
                ),
            ),
        )
        assertEquals("折扣提醒", slot.label)
        assertEquals(false, slot.allowMentionAll)

        assertFailsWith<IllegalArgumentException> {
            MessageTemplateSlotDescriptor(
                purpose = "custom_purpose",
                type = "game",
                label = "游戏",
                defaultTemplate = "{draw}",
            )
        }
        assertFailsWith<IllegalArgumentException> {
            MessageTemplateSlotDescriptor(
                purpose = TemplatePurposes.LINK_PARSING,
                type = "Bad Type",
                label = "游戏",
                defaultTemplate = "{draw}",
            )
        }
        assertFailsWith<IllegalArgumentException> {
            MessageTemplateSlotDescriptor(
                purpose = TemplatePurposes.LINK_PARSING,
                type = "game",
                label = "游戏",
                defaultTemplate = "{draw}",
                extraFields = listOf(
                    MessageTemplateFieldDescriptor(key = "score", label = "评分"),
                    MessageTemplateFieldDescriptor(key = "score", label = "重复评分"),
                ),
            )
        }
        assertFailsWith<IllegalArgumentException> {
            MessageTemplateFieldDescriptor(key = "1bad", label = "非法字段")
        }
    }

    @Test
    fun `keeps LinkResolution and SourceUpdate template extensions backward compatible`() {
        val platform = PlatformId.of("heibox")
        val publisher = PublisherInfo(
            key = PublisherKey.of(platform.value, externalId = "42"),
            name = "深岩银河",
            avatar = MediaRef("https://example.com/avatar.png", MediaKind.AVATAR),
        )
        val update = SourceUpdate(
            key = UpdateKey.of(publisher.key, top.colter.dynamic.core.data.SourceEventType.DYNAMIC_CREATED, "42"),
            publisher = publisher,
            occurredAtEpochSeconds = 1_700_000_000L,
            payload = DynamicPayload(),
        )
        assertEquals(null, update.templateType)
        assertTrue(update.templateFields.isEmpty())

        val jsonWithDefaults = coreJson.encodeToString(update)
        val decodedLegacy = coreJson.decodeFromString<SourceUpdate>(jsonWithDefaults)
        assertEquals(null, decodedLegacy.templateType)
        assertTrue(decodedLegacy.templateFields.isEmpty())

        val gameUpdate = update.withTemplate(templateType = "game", templateFields = mapOf("score" to "9.6"))
        val copiedGameUpdate = gameUpdate.copy(link = "https://www.xiaoheihe.cn/app/topic/game/pc/42")
        assertEquals("game", copiedGameUpdate.templateType)
        assertEquals(mapOf("score" to "9.6"), copiedGameUpdate.templateFields)

        val decodedGame = coreJson.decodeFromString<SourceUpdate>(coreJson.encodeToString(copiedGameUpdate))
        assertEquals("game", decodedGame.templateType)
        assertEquals(mapOf("score" to "9.6"), decodedGame.templateFields)

        val parsed = ParsedLink(platform, "game", "pc:42", "https://www.xiaoheihe.cn/app/topic/game/pc/42")
        val dynamicResolution = LinkResolution.Dynamic(parsed, gameUpdate)
        assertEquals(null, dynamicResolution.templateType)
        assertTrue(dynamicResolution.templateFields.isEmpty())
        val tagged = dynamicResolution.withTemplate(templateType = "game", templateFields = mapOf("score" to "9.6"))
        assertEquals(null, dynamicResolution.templateType)
        assertEquals("game", tagged.copy().templateType)
        assertEquals(mapOf("score" to "9.6"), tagged.copy().templateFields)

        val previewResolution = LinkResolution.Preview(
            parsed,
            LinkPreview(platform, "game", "42", parsed.normalizedUrl, "深岩银河"),
        ).withTemplate(templateType = "game", templateFields = mapOf("price" to "￥32.4"))
        assertEquals("game", previewResolution.templateType)
        assertEquals(mapOf("price" to "￥32.4"), previewResolution.copy().templateFields)
    }

    @Test
    fun `preserves legacy JVM constructor signatures for old plugins`() {
        assertNotNull(
            LinkResolution.Preview::class.java.getConstructor(
                ParsedLink::class.java,
                LinkPreview::class.java,
                LinkVideoResource::class.java,
            ),
        )
        assertNotNull(
            LinkResolution.Dynamic::class.java.getConstructor(
                ParsedLink::class.java,
                SourceUpdate::class.java,
                LinkVideoResource::class.java,
            ),
        )
        assertNotNull(
            SourceUpdate::class.java.getConstructor(
                UpdateKey::class.java,
                PublisherInfo::class.java,
                Long::class.javaPrimitiveType,
                Long::class.javaObjectType,
                String::class.java,
                SourcePayload::class.java,
                JsonObject::class.java,
            ),
        )
    }
}
