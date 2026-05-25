package top.colter.dynamic.core.table

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.datetime.xTimestamp
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.SubscriberType


public object SubscriberTable: IntIdTable("subscriber") {
    public val type: Column<SubscriberType> = enumerationByName<SubscriberType>("type", 10).default(SubscriberType.OTHER)
    public val platformId: Column<String> = varchar("platform_id", 50)
    public val targetId: Column<String> = varchar(name = "target_id", length = 100)
    public val name: Column<String> = varchar(name = "name", length = 255)
    public val state: Column<EntityState> = enumerationByName<EntityState>("state", 20).default(EntityState.ACTIVE)

    public val createTime: Column<Instant> = xTimestamp(name = "create_time").clientDefault { Clock.System.now() }
    public val createUser: Column<Int> = integer(name = "create_user")

    init {
        uniqueIndex(platformId, type, targetId)
    }
}

