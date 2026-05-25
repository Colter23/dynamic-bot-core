package top.colter.dynamic.core.table

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable
import top.colter.dynamic.core.data.PlatformKind

public object PlatformDescriptorTable : IdTable<String>("platform_descriptor") {
    override val id: Column<EntityID<String>> = varchar("id", length = 50).entityId()

    public val name: Column<String> = varchar(name = "name", length = 50)
    public val homepage: Column<String> = varchar(name = "homepage", length = 255)
    public val iconUri: Column<String> = varchar(name = "icon_uri", length = 255)
    public val kind: Column<PlatformKind> = enumerationByName<PlatformKind>("kind", 20)
}
