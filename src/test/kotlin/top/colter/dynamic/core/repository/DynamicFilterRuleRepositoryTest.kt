package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.DynamicElementType
import top.colter.dynamic.core.data.DynamicFilterMatcher
import top.colter.dynamic.core.data.DynamicFilterRuleType
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherType
import top.colter.dynamic.core.data.SubscriberType
import kotlin.io.path.createTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DynamicFilterRuleRepositoryTest {
    @Test
    fun shouldAddFindRemoveAndClearSubscriptionFilterRules() {
        initDb("dynamic-bot-core-filter-db")
        val subscriptionId = seedSubscription()

        val imageRule = DynamicFilterRuleRepository.addElementRule(subscriptionId, DynamicElementType.IMAGE)
        val duplicateImageRule = DynamicFilterRuleRepository.addElementRule(subscriptionId, DynamicElementType.IMAGE)
        val keywordRule = DynamicFilterRuleRepository.addContentRule(
            subscriptionId,
            DynamicFilterMatcher.KEYWORD,
            "spoiler",
        )
        val regexRule = DynamicFilterRuleRepository.addContentRule(
            subscriptionId,
            DynamicFilterMatcher.REGEX,
            "foo\\s+bar",
        )

        assertTrue(imageRule.created)
        assertFalse(duplicateImageRule.created)
        assertEquals(imageRule.value.id, duplicateImageRule.value.id)
        assertEquals(DynamicFilterRuleType.CONTENT, keywordRule.value.ruleType)
        assertEquals(DynamicFilterMatcher.REGEX, regexRule.value.matcher)
        assertEquals(3, DynamicFilterRuleRepository.findBySubscriptionId(subscriptionId).size)
        assertEquals(
            listOf(imageRule.value.id, keywordRule.value.id, regexRule.value.id).sorted(),
            DynamicFilterRuleRepository.findBySubscriptionIds(listOf(subscriptionId))[subscriptionId]
                .orEmpty()
                .map { it.id }
                .sorted(),
        )

        assertTrue(DynamicFilterRuleRepository.removeById(keywordRule.value.id))
        assertEquals(2, DynamicFilterRuleRepository.findBySubscriptionId(subscriptionId).size)
        assertEquals(2, DynamicFilterRuleRepository.clearBySubscriptionId(subscriptionId))
        assertTrue(DynamicFilterRuleRepository.findBySubscriptionId(subscriptionId).isEmpty())
    }

    @Test
    fun shouldRejectUnknownSubscriptionAndInvalidRegex() {
        initDb("dynamic-bot-core-filter-invalid-db")
        val subscriptionId = seedSubscription()

        assertFailsWith<IllegalArgumentException> {
            DynamicFilterRuleRepository.addElementRule(404, DynamicElementType.TEXT)
        }
        assertFailsWith<IllegalArgumentException> {
            DynamicFilterRuleRepository.addContentRule(subscriptionId, DynamicFilterMatcher.REGEX, "[")
        }
        assertFailsWith<IllegalArgumentException> {
            DynamicFilterRuleRepository.addContentRule(subscriptionId, DynamicFilterMatcher.HAS_ELEMENT, "text")
        }
    }

    @Test
    fun unsubscribeShouldClearFilterRules() {
        initDb("dynamic-bot-core-filter-unsubscribe-db")
        val subscriptionId = seedSubscription()
        val subscription = SubscriptionRepository.findById(subscriptionId)!!
        DynamicFilterRuleRepository.addElementRule(subscriptionId, DynamicElementType.TEXT)

        assertTrue(SubscriptionRepository.unsubscribe(subscription.subscriberId, subscription.publisherId))
        assertTrue(DynamicFilterRuleRepository.findBySubscriptionId(subscriptionId).isEmpty())
    }

    private fun seedSubscription(): Int {
        PublisherRepository.create(
            Publisher(
                id = 1,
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
        val subscriber = SubscriberRepository.upsert(
            platformId = "onebot",
            targetId = "100",
            name = "group",
            type = SubscriberType.GROUP,
        ).value
        assertTrue(SubscriptionRepository.subscribe(subscriber.id, 1))
        return SubscriptionRepository.findBySubscriberAndPublisher(subscriber.id, 1)!!.id
    }

    private fun initDb(prefix: String) {
        val tempDir = createTempDirectory(prefix).toFile()
        PersistenceManager.init(tempDir.resolve("test.db").path)
    }
}
