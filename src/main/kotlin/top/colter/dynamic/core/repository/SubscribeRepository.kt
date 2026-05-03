package top.colter.dynamic.core.repository

import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.insertIgnore
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import top.colter.dynamic.core.data.Publisher
import top.colter.dynamic.core.data.Subscriber
import top.colter.dynamic.core.table.PublisherTable
import top.colter.dynamic.core.table.SubscribeTable

public object SubscribeRepository {

    public fun findSubscriberIdsByPublisherId(publisherId: String): List<Int> {
        return transaction {
            SubscribeTable
                .selectAll()
                .where { SubscribeTable.pid eq publisherId }
                .mapNotNull { it[SubscribeTable.sid].toIntOrNull() }
                .distinct()
        }
    }

    public fun findActivePublishersByPlatform(platform: String): List<Publisher> {
        return transaction {
            PublisherTable
                .selectAll()
                .where {
                    (PublisherTable.platform eq platform) and
                        (PublisherTable.state eq 1)
                }
                .map { it.toPublisher() }
        }
    }

    public fun findSubscribersByPublisherId(publisherId: String): List<Subscriber> {
        val ids = findSubscriberIdsByPublisherId(publisherId)
        if (ids.isEmpty()) return emptyList()
        return SubscriberRepository.findByIds(ids)
    }

    public fun subscribe(subscriberId: String, publisherId: String): Boolean {
        return transaction {
            SubscribeTable.insertIgnore {
                it[sid] = subscriberId
                it[pid] = publisherId
            }.insertedCount > 0
        }
    }

    public fun unsubscribe(subscriberId: String, publisherId: String): Boolean {
        return transaction {
            SubscribeTable.deleteWhere {
                (SubscribeTable.sid eq subscriberId) and (SubscribeTable.pid eq publisherId)
            } > 0
        }
    }

    public fun findPublisherIdsBySubscriberId(subscriberId: String): List<String> {
        return transaction {
            SubscribeTable
                .selectAll()
                .where { SubscribeTable.sid eq subscriberId }
                .map { it[SubscribeTable.pid] }
                .distinct()
        }
    }
}
