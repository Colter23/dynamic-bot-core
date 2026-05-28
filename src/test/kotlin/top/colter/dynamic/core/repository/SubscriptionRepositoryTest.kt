package top.colter.dynamic.core.repository

import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.PublisherType
import top.colter.dynamic.core.data.SubscriberType
import top.colter.dynamic.core.data.SubscriptionAtAllType
import top.colter.dynamic.core.event.EventManger
import top.colter.dynamic.core.event.Listener
import top.colter.dynamic.core.event.SubscriptionChangedEvent
import top.colter.dynamic.core.event.SubscriptionChangeType
import top.colter.dynamic.core.event.register
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SubscriptionRepositoryTest {

    @AfterTest
    fun cleanup() {
        EventManger.shutdown()
    }

    @Test
    fun shouldCreateUniqueSubscriptionsAndFindActivePublishersWithSubscribers() {
        initDb("dynamic-bot-core-subscription-db")
        seedPublisher(id = 1, platformId = "bilibili", externalId = "10001")
        seedPublisher(id = 2, platformId = "x", externalId = "20001")
        val onebotGroup = SubscriberRepository.upsert(
            platformId = "onebot",
            targetId = "group-1",
            name = "group-1",
            type = SubscriberType.GROUP,
        ).value
        val discordChannel = SubscriberRepository.upsert(
            platformId = "discord",
            targetId = "channel-1",
            name = "channel-1",
            type = SubscriberType.CHANNEL,
        ).value

        assertTrue(SubscriptionRepository.subscribe(onebotGroup.id, 1))
        assertFalse(SubscriptionRepository.subscribe(onebotGroup.id, 1))
        assertTrue(SubscriptionRepository.subscribe(discordChannel.id, 1))

        val subscriberIds = SubscriptionRepository.findSubscriberIdsByPublisherId(1)
        val subscribers = SubscriptionRepository.findSubscribersByPublisherId(1)
        val bilibiliPublishers = SubscriptionRepository.findActivePublishersWithSubscribersBySourcePlatform("bilibili")
        val xPublishers = SubscriptionRepository.findActivePublishersWithSubscribersBySourcePlatform("x")

        assertEquals(listOf(onebotGroup.id, discordChannel.id).sorted(), subscriberIds.sorted())
        assertEquals(2, subscribers.size)
        assertEquals("bilibili", bilibiliPublishers.keys.single().platformId)
        assertTrue(xPublishers.isEmpty())
    }

    @Test
    fun shouldRejectUnknownPublisherOrSubscriber() {
        initDb("dynamic-bot-core-subscription-invalid-db")

        assertFailsWith<IllegalArgumentException> {
            SubscriptionRepository.subscribe(subscriberId = 404, publisherId = 1)
        }
    }

    @Test
    fun shouldStoreAndClearSubscriptionAtAllTypes() {
        initDb("dynamic-bot-core-subscription-at-all-db")
        seedPublisher(id = 1, platformId = "bilibili", externalId = "10001")
        val subscriber = SubscriberRepository.upsert(
            platformId = "onebot",
            targetId = "group-1",
            name = "group-1",
            type = SubscriberType.GROUP,
        ).value

        assertTrue(
            SubscriptionRepository.subscribe(
                subscriberId = subscriber.id,
                publisherId = 1,
                atAllTypes = setOf(SubscriptionAtAllType.DYNAMIC),
            )
        )
        val created = SubscriptionRepository.findBySubscriberAndPublisher(subscriber.id, 1)!!
        assertEquals(setOf(SubscriptionAtAllType.DYNAMIC), created.atAllTypes)

        val updated = SubscriptionRepository.updateAtAllTypes(
            created.id,
            setOf(SubscriptionAtAllType.LIVE, SubscriptionAtAllType.VIDEO),
        )
        assertEquals(setOf(SubscriptionAtAllType.LIVE, SubscriptionAtAllType.VIDEO), updated.atAllTypes)
        assertEquals(
            setOf(SubscriptionAtAllType.LIVE, SubscriptionAtAllType.VIDEO),
            SubscriptionRepository.findAll().single().atAllTypes,
        )

        val cleared = SubscriptionRepository.updateAtAllTypes(created.id, emptySet())
        assertTrue(cleared.atAllTypes.isEmpty())
    }

    @Test
    fun shouldBroadcastSubscriptionChangesOnlyWhenStateChanges() = runBlocking {
        initDb("dynamic-bot-core-subscription-event-db")
        seedPublisher(id = 1, platformId = "bilibili", externalId = "10001")
        val subscriber = SubscriberRepository.upsert(
            platformId = "onebot",
            targetId = "group-1",
            name = "group-1",
            type = SubscriberType.GROUP,
        ).value
        val events = Channel<SubscriptionChangedEvent>(Channel.UNLIMITED)
        object : Listener<SubscriptionChangedEvent> {
            override suspend fun onMessage(event: SubscriptionChangedEvent) {
                events.send(event)
            }
        }.register<SubscriptionChangedEvent>()

        assertTrue(SubscriptionRepository.subscribe(subscriber.id, 1))
        val subscribed = withTimeout(3_000) { events.receive() }
        assertEquals(SubscriptionChangeType.SUBSCRIBED, subscribed.changeType)
        assertEquals(1, subscribed.publisher.id)
        assertEquals(subscriber.id, subscribed.subscriber.id)

        assertFalse(SubscriptionRepository.subscribe(subscriber.id, 1))
        assertEquals(null, withTimeoutOrNull(300) { events.receive() })

        assertTrue(SubscriptionRepository.unsubscribe(subscriber.id, 1))
        val unsubscribed = withTimeout(3_000) { events.receive() }
        assertEquals(SubscriptionChangeType.UNSUBSCRIBED, unsubscribed.changeType)
        assertEquals(subscribed.subscription.id, unsubscribed.subscription.id)

        assertFalse(SubscriptionRepository.unsubscribe(subscriber.id, 1))
        assertEquals(null, withTimeoutOrNull(300) { events.receive() })
    }

    private fun seedPublisher(id: Int, platformId: String, externalId: String) {
        PublisherRepository.create(
            Publisher(
                id = id,
                platformId = platformId,
                type = PublisherType.USER,
                externalId = externalId,
                name = "$platformId-$externalId",
                state = EntityState.ACTIVE,
                face = LazyImage("https://example.com/$externalId.png"),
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
