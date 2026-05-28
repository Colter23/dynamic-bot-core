package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.data.Subscription
import top.colter.dynamic.core.data.SubscriptionAtAllType
import top.colter.dynamic.core.event.SubscriptionChangedEvent
import top.colter.dynamic.core.event.SubscriptionChangeType
import top.colter.dynamic.core.event.broadcast
import top.colter.dynamic.core.table.PublisherTable
import top.colter.dynamic.core.table.SubscriberTable
import top.colter.dynamic.core.table.SubscriptionAtAllTypeTable
import top.colter.dynamic.core.table.SubscriptionTable
import top.colter.dynamic.core.tools.nowInstant

public data class SubscriptionSubscriber(
    val subscription: Subscription,
    val subscriber: Subscriber,
)

public data class PublisherSubscribers(
    val publisher: Publisher,
    val subscribers: List<Subscriber>,
)

public object SubscriptionRepository {
    public fun findById(id: Int): Subscription? {
        val subscription = transaction {
            SubscriptionTable
                .selectAll()
                .where { SubscriptionTable.id eq id }
                .firstOrNull()
                ?.toSubscription()
        }
        return subscription?.withAtAllTypes()
    }

    public fun findSubscriberIdsByPublisherId(publisherId: Int): List<Int> {
        return transaction {
            SubscriptionTable
                .selectAll()
                .where { SubscriptionTable.publisherId eq EntityID(publisherId, PublisherTable) }
                .map { it[SubscriptionTable.subscriberId].value }
                .distinct()
        }
    }

    public fun findSubscribersByPublisherId(publisherId: Int): List<Subscriber> {
        val ids = findSubscriberIdsByPublisherId(publisherId)
        if (ids.isEmpty()) return emptyList()
        return SubscriberRepository.findByIds(ids)
    }

    public fun findSubscriptionsWithSubscribersByPublisherId(publisherId: Int): List<SubscriptionSubscriber> {
        val subscriptions = transaction {
            SubscriptionTable
                .selectAll()
                .where { SubscriptionTable.publisherId eq EntityID(publisherId, PublisherTable) }
                .map { it.toSubscription() }
        }.withAtAllTypes()
        if (subscriptions.isEmpty()) return emptyList()

        val subscribersById = SubscriberRepository
            .findByIds(subscriptions.map { it.subscriberId }.distinct())
            .associateBy { it.id }
        return subscriptions.mapNotNull { subscription ->
            subscribersById[subscription.subscriberId]?.let { subscriber ->
                SubscriptionSubscriber(subscription, subscriber)
            }
        }
    }

    public fun findPublisherIdsBySubscriberId(subscriberId: Int): List<Int> {
        return transaction {
            SubscriptionTable
                .selectAll()
                .where { SubscriptionTable.subscriberId eq EntityID(subscriberId, SubscriberTable) }
                .map { it[SubscriptionTable.publisherId].value }
                .distinct()
        }
    }

    public fun subscribe(
        subscriberId: Int,
        publisherId: Int,
        atAllTypes: Set<SubscriptionAtAllType> = emptySet(),
    ): Boolean {
        val subscriber = SubscriberRepository.findById(subscriberId)
        require(subscriber != null) { "subscriberId does not exist: $subscriberId" }
        val publisher = PublisherRepository.findById(publisherId)
        require(publisher != null) { "publisherId does not exist: $publisherId" }

        val inserted = transaction {
            SubscriptionTable.insertIgnore {
                it[SubscriptionTable.subscriberId] = EntityID(subscriberId, SubscriberTable)
                it[SubscriptionTable.publisherId] = EntityID(publisherId, PublisherTable)
                it[createdAt] = nowInstant()
            }.insertedCount > 0
        }
        if (inserted) {
            val subscription = findBySubscriberAndPublisher(subscriberId, publisherId)
                ?: error("subscription was inserted but cannot be found: subscriberId=$subscriberId publisherId=$publisherId")
            if (atAllTypes.isNotEmpty()) {
                updateAtAllTypes(subscription.id, atAllTypes)
            }
            val savedSubscription = findById(subscription.id) ?: subscription
            SubscriptionChangedEvent(
                changeType = SubscriptionChangeType.SUBSCRIBED,
                subscription = savedSubscription,
                publisher = publisher,
                subscriber = subscriber,
                changedAtEpochSeconds = savedSubscription.createdAtEpochSeconds,
            ).broadcast()
        }
        return inserted
    }

    public fun findBySubscriberAndPublisher(subscriberId: Int, publisherId: Int): Subscription? {
        val subscription = transaction {
            SubscriptionTable
                .selectAll()
                .where {
                    (SubscriptionTable.subscriberId eq EntityID(subscriberId, SubscriberTable)) and
                        (SubscriptionTable.publisherId eq EntityID(publisherId, PublisherTable))
                }
                .firstOrNull()
                ?.toSubscription()
        }
        return subscription?.withAtAllTypes()
    }

    public fun updateAtAllTypes(subscriptionId: Int, atAllTypes: Set<SubscriptionAtAllType>): Subscription {
        require(findById(subscriptionId) != null) { "subscriptionId does not exist: $subscriptionId" }
        transaction {
            replaceAtAllTypesInCurrentTransaction(subscriptionId, atAllTypes)
        }
        return findById(subscriptionId) ?: error("subscription disappeared after update: $subscriptionId")
    }

    public fun unsubscribe(subscriberId: Int, publisherId: Int): Boolean {
        val subscription = findBySubscriberAndPublisher(subscriberId, publisherId) ?: return false
        val subscriber = SubscriberRepository.findById(subscription.subscriberId)
        val publisher = PublisherRepository.findById(subscription.publisherId)
        DynamicFilterRuleRepository.clearBySubscriptionId(subscription.id)
        val removed = transaction {
            SubscriptionAtAllTypeTable.deleteWhere {
                SubscriptionAtAllTypeTable.subscriptionId eq EntityID(subscription.id, SubscriptionTable)
            }
            SubscriptionTable.deleteWhere {
                SubscriptionTable.id eq subscription.id
            } > 0
        }
        if (removed && subscriber != null && publisher != null) {
            SubscriptionChangedEvent(
                changeType = SubscriptionChangeType.UNSUBSCRIBED,
                subscription = subscription,
                publisher = publisher,
                subscriber = subscriber,
                changedAtEpochSeconds = nowInstant().epochSeconds,
            ).broadcast()
        }
        return removed
    }

    public fun countByPublisherId(publisherId: Int): Long {
        return transaction {
            SubscriptionTable
                .selectAll()
                .where { SubscriptionTable.publisherId eq EntityID(publisherId, PublisherTable) }
                .count()
        }
    }

    public fun countAll(): Long {
        return transaction { SubscriptionTable.selectAll().count() }
    }

    public fun findActivePublishersBySourcePlatform(platformId: String): List<Publisher> {
        return findActivePublishersWithSubscribersBySourcePlatform(platformId).keys.toList()
    }

    public fun findActivePublishersWithSubscribersBySourcePlatform(platformId: String): Map<Publisher, List<Subscriber>> {
        return transaction {
            val publishers = PublisherTable
                .selectAll()
                .where {
                    (PublisherTable.platformId eq platformId) and
                        (PublisherTable.state eq EntityState.ACTIVE)
                }
                .map { it.toPublisher() }

            if (publishers.isEmpty()) return@transaction emptyMap()

            val publisherIds = publishers.map { EntityID(it.id, PublisherTable) }
            val subscriptionRows = SubscriptionTable
                .selectAll()
                .where { SubscriptionTable.publisherId inList publisherIds }
                .toList()

            if (subscriptionRows.isEmpty()) return@transaction emptyMap()

            val subscriberIds = subscriptionRows
                .map { row -> row[SubscriptionTable.subscriberId].value }
                .distinct()

            if (subscriberIds.isEmpty()) return@transaction emptyMap()

            val subscribersById = SubscriberTable
                .selectAll()
                .where { SubscriberTable.id inList subscriberIds }
                .map { it.toSubscriber() }
                .filter { it.state == EntityState.ACTIVE }
                .associateBy { it.id }

            val subscribersByPublisherId = subscriptionRows
                .groupBy(
                    keySelector = { row -> row[SubscriptionTable.publisherId].value },
                    valueTransform = { row -> row[SubscriptionTable.subscriberId].value },
                )

            publishers.associateWith { publisher ->
                subscribersByPublisherId[publisher.id]
                    .orEmpty()
                    .mapNotNull(subscribersById::get)
            }.filterValues { it.isNotEmpty() }
        }
    }

    public fun findActivePublisherWithSubscribersById(publisherId: Int): PublisherSubscribers? {
        val publisher = PublisherRepository.findById(publisherId) ?: return null
        if (publisher.state != EntityState.ACTIVE) return null

        val subscribers = findSubscribersByPublisherId(publisherId)
            .filter { it.state == EntityState.ACTIVE }
        if (subscribers.isEmpty()) return null

        return PublisherSubscribers(publisher, subscribers)
    }

    public fun findAll(): List<Subscription> {
        return transaction {
            SubscriptionTable.selectAll().map { it.toSubscription() }
        }.withAtAllTypes()
    }

    public fun findAtAllTypesBySubscriptionIds(
        subscriptionIds: Iterable<Int>,
    ): Map<Int, Set<SubscriptionAtAllType>> {
        val ids = subscriptionIds.distinct()
        if (ids.isEmpty()) return emptyMap()

        return transaction {
            SubscriptionAtAllTypeTable
                .selectAll()
                .where {
                    SubscriptionAtAllTypeTable.subscriptionId inList ids.map { EntityID(it, SubscriptionTable) }
                }
                .groupBy(
                    keySelector = { row -> row[SubscriptionAtAllTypeTable.subscriptionId].value },
                    valueTransform = { row -> row[SubscriptionAtAllTypeTable.atAllType] },
                )
                .mapValues { (_, values) -> values.toSet() }
        }
    }

    private fun Subscription.withAtAllTypes(): Subscription {
        return copy(atAllTypes = findAtAllTypesBySubscriptionIds(listOf(id))[id].orEmpty())
    }

    private fun List<Subscription>.withAtAllTypes(): List<Subscription> {
        if (isEmpty()) return this
        val typesBySubscriptionId = findAtAllTypesBySubscriptionIds(map { it.id })
        return map { subscription ->
            subscription.copy(atAllTypes = typesBySubscriptionId[subscription.id].orEmpty())
        }
    }

    private fun replaceAtAllTypesInCurrentTransaction(
        subscriptionId: Int,
        atAllTypes: Set<SubscriptionAtAllType>,
    ) {
        SubscriptionAtAllTypeTable.deleteWhere {
            SubscriptionAtAllTypeTable.subscriptionId eq EntityID(subscriptionId, SubscriptionTable)
        }
        atAllTypes.sortedBy { it.name }.forEach { atAllType ->
            SubscriptionAtAllTypeTable.insertIgnore {
                it[SubscriptionAtAllTypeTable.subscriptionId] = EntityID(subscriptionId, SubscriptionTable)
                it[SubscriptionAtAllTypeTable.atAllType] = atAllType
            }
        }
    }
}

public fun ResultRow.toSubscription(): Subscription = Subscription(
    id = this[SubscriptionTable.id].value,
    subscriberId = this[SubscriptionTable.subscriberId].value,
    publisherId = this[SubscriptionTable.publisherId].value,
    createdAtEpochSeconds = this[SubscriptionTable.createdAt].epochSeconds,
)
