package top.colter.dynamic.core.table

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.dao.id.IdTable
import org.jetbrains.exposed.sql.Column
import org.jetbrains.exposed.sql.kotlin.datetime.timestamp


public object SubscriberTable: IdTable<Int>("subscriber") {
    override val id: Column<EntityID<Int>> = integer("id").entityId().autoIncrement()
//    public val platform: Column<SubscriberPlatform> = enumerationByName<SubscriberPlatform>("platform", 20)
//    public val type: Column<SubscriberType> = enumerationByName<SubscriberType>("type", 10)
    public val platform: Column<String> = varchar("platform", 50)
    public val userId: Column<String> = varchar(name = "user_id", length = 100)
    public val name: Column<String> = varchar(name = "name", length = 255)
    public val state: Column<Int> = integer(name = "state").default(1)

    public val createTime: Column<Instant> = timestamp(name = "create_time").default(Clock.System.now())
    public val createUser: Column<Int> = integer(name = "create_user")
}

