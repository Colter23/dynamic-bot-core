package top.colter.dynamic.core.table

import org.jetbrains.exposed.dao.id.EntityID
import org.jetbrains.exposed.dao.id.IdTable
import org.jetbrains.exposed.sql.Column

public object PublisherPlatformTable: IdTable<String>("publisher_platform") {
    override val id: Column<EntityID<String>> = varchar("id", length = 50).entityId()

    public val name: Column<String> = varchar(name = "name", length = 50)
    public val link: Column<String> = varchar(name = "link", length = 255)
    public val icon: Column<String> = varchar(name = "icon", length = 255)
}
