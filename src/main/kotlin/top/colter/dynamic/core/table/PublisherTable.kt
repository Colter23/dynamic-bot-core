package top.colter.dynamic.core.table

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.dao.id.IdTable
import org.jetbrains.exposed.sql.Column
import org.jetbrains.exposed.sql.kotlin.datetime.timestamp
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.PublisherPlatform
import top.colter.dynamic.core.table.LazyImageColumnType


public object PublisherTable: IdTable<Int>("publisher") {
    override val id: Column<EntityID<Int>> = integer("id").entityId().autoIncrement()

    public val platform: Column<String> = varchar("platform", 50)
    public val userId: Column<String> = varchar(name = "user_id", length = 100)
    public val name: Column<String> = varchar(name = "name", length = 255)
    public val official: Column<String?> = varchar(name = "official", length = 255).nullable()
    public val state: Column<Int> = integer(name = "state").default(1)
    public val subscribeNum: Column<Int> = integer("subscribe_num").default(0)

    public val face: Column<LazyImage> = registerColumn("face", LazyImageColumnType())
    public val header: Column<LazyImage?> = registerColumn("header", LazyImageColumnType()).nullable()
    public val pendant: Column<LazyImage?> = registerColumn("pendant", LazyImageColumnType()).nullable()

    public val createTime: Column<Instant> = timestamp(name = "create_time").default(Clock.System.now())
    public val createUser: Column<Int> = integer(name = "create_user")
}

