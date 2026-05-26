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
import top.colter.dynamic.core.table.PublisherTable
import top.colter.dynamic.core.table.SubscriberTable
import top.colter.dynamic.core.table.SubscriptionTable
import top.colter.dynamic.core.tools.nowInstant

public data class SubscriptionSubscriber(
    val subscription: Subscription,
    val subscriber: Subscriber,
)

public object SubscriptionRepository {
    public fun findById(id: Int): Subscription? {
        return transaction {
            SubscriptionTable
                .selectAll()
                .where { SubscriptionTable.id eq id }
                .firstOrNull()
                ?.toSubscription()
        }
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
        }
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

    public fun subscribe(subscriberId: Int, publisherId: Int): Boolean {
        require(SubscriberRepository.findById(subscriberId) != null) { "subscriberId does not exist: $subscriberId" }
        require(PublisherRepository.findById(publisherId) != null) { "publisherId does not exist: $publisherId" }

        return transaction {
            SubscriptionTable.insertIgnore {
                it[SubscriptionTable.subscriberId] = EntityID(subscriberId, SubscriberTable)
                it[SubscriptionTable.publisherId] = EntityID(publisherId, PublisherTable)
                it[createdAt] = nowInstant()
            }.insertedCount > 0
        }
    }

    public fun findBySubscriberAndPublisher(subscriberId: Int, publisherId: Int): Subscription? {
        return transaction {
            SubscriptionTable
                .selectAll()
                .where {
                    (SubscriptionTable.subscriberId eq EntityID(subscriberId, SubscriberTable)) and
                        (SubscriptionTable.publisherId eq EntityID(publisherId, PublisherTable))
                }
                .firstOrNull()
                ?.toSubscription()
        }
    }

    public fun unsubscribe(subscriberId: Int, publisherId: Int): Boolean {
        val subscription = findBySubscriberAndPublisher(subscriberId, publisherId) ?: return false
        DynamicFilterRuleRepository.clearBySubscriptionId(subscription.id)
        return transaction {
            SubscriptionTable.deleteWhere {
                SubscriptionTable.id eq subscription.id
            } > 0
        }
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

    public fun findAll(): List<Subscription> {
        return transaction {
            SubscriptionTable.selectAll().map { it.toSubscription() }
        }
    }
}

public fun ResultRow.toSubscription(): Subscription = Subscription(
    id = this[SubscriptionTable.id].value,
    subscriberId = this[SubscriptionTable.subscriberId].value,
    publisherId = this[SubscriptionTable.publisherId].value,
    createdAtEpochSeconds = this[SubscriptionTable.createdAt].epochSeconds,
)
