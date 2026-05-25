package top.colter.dynamic.core.table

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.datetime.xTimestamp
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.PublisherType


public object PublisherTable: IntIdTable("publisher") {

    public val platformId: Column<String> = varchar("platform_id", 50)
    public val type: Column<PublisherType> = enumerationByName<PublisherType>("type", 20).default(PublisherType.USER)
    public val externalId: Column<String> = varchar(name = "external_id", length = 100)
    public val name: Column<String> = varchar(name = "name", length = 255)
    public val official: Column<String?> = varchar(name = "official", length = 255).nullable()
    public val state: Column<EntityState> = enumerationByName<EntityState>("state", 20).default(EntityState.ACTIVE)

    public val face: Column<LazyImage> = registerColumn("face", LazyImageColumnType())
    public val header: Column<LazyImage?> = registerColumn("header", LazyImageColumnType()).nullable()
    public val pendant: Column<LazyImage?> = registerColumn("pendant", LazyImageColumnType()).nullable()

    public val createTime: Column<Instant> = xTimestamp(name = "create_time").clientDefault { Clock.System.now() }
    public val createUser: Column<Int> = integer(name = "create_user")

    init {
        uniqueIndex(platformId, externalId)
    }
}

