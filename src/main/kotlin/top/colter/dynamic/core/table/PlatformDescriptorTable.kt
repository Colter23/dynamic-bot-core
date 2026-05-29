package top.colter.dynamic.core.table

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IdTable

public object PlatformDescriptorTable : IdTable<String>("platform_descriptor") {
    override val id: Column<EntityID<String>> = varchar("id", length = 50).entityId()

    public val displayName: Column<String> = varchar(name = "display_name", length = 80)
    public val homepageUri: Column<String?> = varchar(name = "homepage_uri", length = 255).nullable()
    public val icon: Column<String?> = text(name = "icon_json").nullable()
    public val capabilities: Column<String> = text(name = "capabilities_json").default("[]")
    public val metadata: Column<String> = text(name = "metadata_json").default("{}")
}
