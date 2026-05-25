package top.colter.dynamic.core.table

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.datetime.xTimestamp
import top.colter.dynamic.core.data.DeliveryStatus
import top.colter.dynamic.core.data.SubscriberType

public object MessageDeliveryTable : IntIdTable("message_delivery") {
    public val messageId: Column<Long> = long(name = "message_id")
    public val platformId: Column<String> = varchar(name = "platform_id", length = 50)
    public val targetType: Column<SubscriberType> = enumerationByName<SubscriberType>("target_type", 20)
    public val targetId: Column<String> = varchar(name = "target_id", length = 100)
    public val status: Column<DeliveryStatus> = enumerationByName<DeliveryStatus>("status", 20).default(DeliveryStatus.PENDING)
    public val attempts: Column<Int> = integer(name = "attempts").default(0)
    public val lastError: Column<String?> = varchar(name = "last_error", length = 500).nullable()
    public val createdAt: Column<Instant> = xTimestamp(name = "created_at").clientDefault { Clock.System.now() }
    public val updatedAt: Column<Instant> = xTimestamp(name = "updated_at").clientDefault { Clock.System.now() }

    init {
        uniqueIndex(messageId, platformId, targetType, targetId)
        index(isUnique = false, status)
    }
}
