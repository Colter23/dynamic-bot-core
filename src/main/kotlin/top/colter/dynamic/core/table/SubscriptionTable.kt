package top.colter.dynamic.core.table

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.datetime.xTimestamp

public object SubscriptionTable : IntIdTable("subscription") {
    public val subscriberId: Column<EntityID<Int>> = reference("subscriber_id", SubscriberTable)
    public val publisherId: Column<EntityID<Int>> = reference("publisher_id", PublisherTable)
    public val createdAt: Column<Instant> = xTimestamp(name = "created_at").clientDefault { Clock.System.now() }

    init {
        uniqueIndex(subscriberId, publisherId)
        index(isUnique = false, publisherId)
        index(isUnique = false, subscriberId)
    }
}
