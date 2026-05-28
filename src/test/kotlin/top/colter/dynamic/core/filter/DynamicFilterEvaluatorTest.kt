package top.colter.dynamic.core.filter

import top.colter.dynamic.core.data.Dynamic
import top.colter.dynamic.core.data.DynamicContent
import top.colter.dynamic.core.data.DynamicContentNodeText
import top.colter.dynamic.core.data.DynamicElementType
import top.colter.dynamic.core.data.DynamicFilterMatcher
import top.colter.dynamic.core.data.DynamicFilterRule
import top.colter.dynamic.core.data.DynamicFilterRuleType
import top.colter.dynamic.core.data.DynamicCardAttachment
import top.colter.dynamic.core.data.DynamicImageAttachment
import top.colter.dynamic.core.data.DynamicImageItem
import top.colter.dynamic.core.data.DynamicLabel
import top.colter.dynamic.core.data.DynamicMetric
import top.colter.dynamic.core.data.DynamicReference
import top.colter.dynamic.core.data.DynamicReferenceKind
import top.colter.dynamic.core.data.DynamicVideoAttachment
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.PlatformDescriptor
import top.colter.dynamic.core.data.PlatformKind
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherType
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DynamicFilterEvaluatorTest {
    @Test
    fun shouldMatchElementRulesAcrossCurrentAndOriginDynamics() {
        val dynamic = demoDynamic()
        val mediaOnlyDynamic = dynamic.copy(
            title = null,
            labels = emptyList(),
            content = null,
            references = emptyList(),
        )

        assertTrue(DynamicFilterEvaluator.matches(dynamic, elementRule(DynamicElementType.TEXT)))
        assertTrue(DynamicFilterEvaluator.matches(dynamic, elementRule(DynamicElementType.IMAGE)))
        assertTrue(DynamicFilterEvaluator.matches(dynamic, elementRule(DynamicElementType.VIDEO)))
        assertTrue(DynamicFilterEvaluator.matches(dynamic, elementRule(DynamicElementType.CARD)))
        assertTrue(DynamicFilterEvaluator.matches(dynamic, elementRule(DynamicElementType.ORIGIN)))
        assertFalse(DynamicFilterEvaluator.matches(mediaOnlyDynamic, elementRule(DynamicElementType.TEXT)))
        assertTrue(DynamicFilterEvaluator.matches(mediaOnlyDynamic, elementRule(DynamicElementType.VIDEO)))
    }

    @Test
    fun shouldMatchKeywordAndRegexContentRulesAcrossCurrentAndOriginDynamics() {
        val dynamic = demoDynamic()

        assertTrue(DynamicFilterEvaluator.matches(dynamic, contentRule(DynamicFilterMatcher.KEYWORD, "hello world")))
        assertTrue(DynamicFilterEvaluator.matches(dynamic, contentRule(DynamicFilterMatcher.KEYWORD, "origin secret")))
        assertTrue(DynamicFilterEvaluator.matches(dynamic, contentRule(DynamicFilterMatcher.REGEX, "Video\\s+Secret")))
        assertTrue(DynamicFilterEvaluator.matches(dynamic, contentRule(DynamicFilterMatcher.KEYWORD, "card secret")))
        assertFalse(DynamicFilterEvaluator.matches(dynamic, contentRule(DynamicFilterMatcher.KEYWORD, "Publisher Name")))
        assertFalse(DynamicFilterEvaluator.matches(dynamic, contentRule(DynamicFilterMatcher.KEYWORD, "dynamic-link")))
        assertFalse(DynamicFilterEvaluator.matches(dynamic, contentRule(DynamicFilterMatcher.REGEX, "[")))
    }

    @Test
    fun isBlockedShouldReturnTrueWhenAnyEnabledRuleMatches() {
        val dynamic = demoDynamic()
        val disabledMatch = contentRule(DynamicFilterMatcher.KEYWORD, "hello world").copy(enabled = false)
        val enabledMiss = contentRule(DynamicFilterMatcher.KEYWORD, "missing")
        val enabledMatch = elementRule(DynamicElementType.VIDEO)

        assertTrue(DynamicFilterEvaluator.isBlocked(dynamic, listOf(disabledMatch, enabledMiss, enabledMatch)))
        assertFalse(DynamicFilterEvaluator.isBlocked(dynamic, listOf(disabledMatch, enabledMiss)))
    }

    private fun elementRule(element: DynamicElementType): DynamicFilterRule {
        return DynamicFilterRule(
            id = element.ordinal + 1,
            subscriptionId = 1,
            ruleType = DynamicFilterRuleType.ELEMENT,
            matcher = DynamicFilterMatcher.HAS_ELEMENT,
            value = element.name,
            enabled = true,
            createdAtEpochSeconds = 1L,
        )
    }

    private fun contentRule(matcher: DynamicFilterMatcher, value: String): DynamicFilterRule {
        return DynamicFilterRule(
            id = value.hashCode(),
            subscriptionId = 1,
            ruleType = DynamicFilterRuleType.CONTENT,
            matcher = matcher,
            value = value,
            enabled = true,
            createdAtEpochSeconds = 1L,
        )
    }

    private fun demoDynamic(): Dynamic {
        return Dynamic(
            platform = platform,
            dynamicId = "dynamic-1",
            publisher = publisher.toSnapshot(),
            time = 1L,
            link = "https://example.com/dynamic-link",
            title = "Current Title",
            labels = listOf(DynamicLabel("Current Notice")),
            content = DynamicContent("Hello World", listOf(DynamicContentNodeText("Hello World"))),
            attachments = listOf(
                DynamicVideoAttachment(
                    id = "BV1",
                    title = "Video Secret",
                    description = "Video Description",
                    cover = LazyImage("https://example.com/cover.png"),
                    duration = "01:00",
                    badge = "video",
                    metrics = listOf(
                        DynamicMetric(key = "play", display = "1"),
                        DynamicMetric(key = "danmaku", display = "2"),
                        DynamicMetric(key = "like", display = "3"),
                    ),
                    link = "https://example.com/video",
                ),
                DynamicCardAttachment(
                    id = "card-1",
                    cardType = "card",
                    title = "Card Title",
                    description = "Card Secret",
                    badge = "Card Badge",
                    cover = LazyImage("https://example.com/card.png"),
                    info = "Card Info",
                    link = "https://example.com/card",
                ),
            ),
            references = listOf(
                DynamicReference(
                    kind = DynamicReferenceKind.ORIGIN,
                    update = Dynamic(
                        platform = platform,
                        dynamicId = "origin-1",
                        publisher = publisher.toSnapshot(),
                        time = 1L,
                        link = "https://example.com/origin",
                        content = DynamicContent("Origin Secret", listOf(DynamicContentNodeText("Origin Secret"))),
                        attachments = listOf(
                            DynamicImageAttachment(
                                images = listOf(
                                    DynamicImageItem(
                                        image = LazyImage("https://example.com/pic.png"),
                                        width = 100,
                                        height = 100,
                                    )
                                )
                            )
                        ),
                    ),
                )
            ),
        )
    }

    private val platform: PlatformDescriptor = PlatformDescriptor(
        id = "bilibili",
        name = "Bilibili",
        homepage = "https://www.bilibili.com",
        iconUri = "",
        kind = PlatformKind.PUBLISHER,
    )

    private val publisher: Publisher = Publisher(
        id = 1,
        platformId = "bilibili",
        type = PublisherType.USER,
        externalId = "123",
        name = "Publisher Name",
        official = null,
        state = EntityState.ACTIVE,
        face = LazyImage("https://example.com/face.png"),
        createTime = 1L,
        createUser = 1,
    )
}
