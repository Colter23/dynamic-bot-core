package top.colter.dynamic.core.table

import kotlin.time.Instant
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.datetime.timestamp
import top.colter.dynamic.core.data.EntityState
import top.colter.dynamic.core.data.LazyImage
import top.colter.dynamic.core.data.PublisherType
import top.colter.dynamic.core.tools.nowInstant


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

    public val createTime: Column<Instant> = timestamp(name = "create_time").clientDefault { nowInstant() }
    public val createUser: Column<Int> = integer(name = "create_user")

    init {
        uniqueIndex(platformId, externalId)
    }
}

